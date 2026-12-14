/**********************************************************************
 *
 * Copyright (c) 2004 Olaf Willuhn
 * All rights reserved.
 * 
 * This software is copyrighted work licensed under the terms of the
 * Jameica License.  Please consult the file "LICENSE" for details. 
 *
 **********************************************************************/
package de.willuhn.jameica.services;

import java.io.File;
import java.io.IOException;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.VelocityEngine;
import org.apache.velocity.runtime.RuntimeConstants;
import org.slf4j.Marker;
import org.slf4j.event.Level;
import org.slf4j.helpers.LegacyAbstractLogger;
import org.slf4j.helpers.MessageFormatter;

import de.willuhn.boot.BootLoader;
import de.willuhn.boot.Bootable;
import de.willuhn.boot.SkipServiceException;
import de.willuhn.jameica.plugin.Manifest;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;

/**
 * Resource-Loader von Velocity.
 */
public class VelocityService implements Bootable
{

  private VelocityLogger logger                = null;
  private Map<Manifest,VelocityEngine> engines = new HashMap<Manifest,VelocityEngine>();
  private VelocityEngine defaultEngine         = null;
  
  /**
   * @see de.willuhn.boot.Bootable#depends()
   */
  public Class[] depends()
  {
    return new Class[]{LogService.class};
  }

  /**
   * @see de.willuhn.boot.Bootable#init(de.willuhn.boot.BootLoader, de.willuhn.boot.Bootable)
   */
  public void init(BootLoader loader, Bootable caller) throws SkipServiceException
  {
    try
    {
      Application.getCallback().getStartupMonitor().setStatusText("init velocity template engine");
      this.logger = new VelocityLogger();

      // Unkonfigurierte Default-Engine
      this.defaultEngine = this.create();
      this.defaultEngine.init();
    }
    catch (Exception e)
    {
      throw new SkipServiceException(this,"unable to init velocity engine",e);
    }
  }
  
  /**
   * @see de.willuhn.boot.Bootable#shutdown()
   */
  public void shutdown()
  {
    this.engines.clear();
    this.logger        = null;
    this.defaultEngine = null;
  }

  /**
   * Erzeugt eine neue, noch nicht initialisierte Velocity-Engine mit unserem Logger.
   * Die Engine ist so konfiguriert, dass sich die Templates wie unter Velocity 1.7 verhalten.
   * @return die neue Engine.
   */
  private VelocityEngine create()
  {
    VelocityEngine e = new VelocityEngine();
    e.setProperty(RuntimeConstants.RUNTIME_LOG_INSTANCE,this.logger);

    // Kompatibilitaet zu Velocity 1.7, damit die Templates der Plugins unveraendert
    // dieselbe Ausgabe erzeugen:
    // - Leerzeichen und Zeilenumbrueche um Direktiven herum wie in 1.7 behandeln
    // - "#if($x)" ist wie in 1.7 nur bei null oder false falsch (auch bei leeren Strings/Listen wahr)
    e.setProperty(RuntimeConstants.SPACE_GOBBLING,"bc");
    e.setProperty(RuntimeConstants.CHECK_EMPTY_OBJECTS,false);

    // Keine Hinweise auf veraltete Template-Syntax bzw. Einstellungen ins Log schreiben.
    // Die Einstellungen oben sind bewusst gewaehlt, die Hinweise waeren fuer den
    // Benutzer nur verwirrend.
    e.setProperty(RuntimeConstants.RUNTIME_DEPRECATION_WARN,false);
    return e;
  }

  /**
   * Erstellt fuer das Plugin einen Velocity-Context - insofern es ein Verzeichnis lib/verlocity besitzt.
   * @param mf das Manifest des Plugins.
   * @return die erzeugte Engine.
   */
  private VelocityEngine get(Manifest mf)
  {
    // Kein Manifest angegeben.
    if (mf == null)
      return null;

    VelocityEngine e = null;
    
    e = this.engines.get(mf);
    if (e != null)
      return e;
    
    // Neu initialisieren
    File templates = new File(mf.getPluginDir() + File.separator + "lib","velocity");
    if (!templates.exists())
    {
      Logger.debug("plugin " + mf.getName() + " contains no lib/velocity dir");
      return null;
    }
    
    try
    {
      Logger.debug("init velocity engine for plugin " + mf.getName());

      e = this.create();
      e.setProperty(RuntimeConstants.FILE_RESOURCE_LOADER_PATH,templates.getAbsolutePath());
      e.init();

      // Wir merken uns die Engine
      this.engines.put(mf,e);
      
      return e;
    }
    catch (Exception ex)
    {
      Logger.error("unable to init velocity engine for plugin " + mf.getName(),ex);
      return null;
    }
  }
  
  /**
   * Liefert die Velocity-Engine fuer das angegebene Plugin.
   * @param plugin Name des Plugins oder Name der Plugin-Klasse.
   * @return die Velocity-Engine oder die Default-Velocity-Engine von Jameica selbst wenn keine Plugin-spezifische gefunden wurde.
   */
  public VelocityEngine getEngine(String plugin)
  {
    if (plugin == null || plugin.length() == 0)
      return this.defaultEngine;

    // Zugehoeriges Manifest suchen
    List<Manifest> list = Application.getPluginLoader().getInstalledManifests();
    for (Manifest mf:list)
    {
      String name = mf.getName();
      String clazz = mf.getPluginClass();
      if (name == null || clazz == null)
        continue;
      
      if (name.equals(plugin) || clazz.equals(plugin))
      {
        VelocityEngine e = this.get(mf);
        if (e != null)
          return e;
      }
    }
    return this.defaultEngine;
  }
  
  /**
   * Interpretiert das Velocity-Template im String "source" und nimmt
   * alle Ersetzungen gemaess dem Context.
   * Das ist eine bequeme "Convenience"-Funktion, um mal schnell was
   * in einem String zu ersetzen, ohne erst manuell eine ganze VelocityEngine
   * samt Readern und Writern programmieren zu muessen.
   * @param source Der Text mit den Velocity-Platzhaltern.
   * @param context Map mit den Velocity-Parametern.
   * @return der verarbeitete Text.
   * @throws IOException
   */
  public String merge(String source, Map<String,Object> context) throws IOException
  {
    // Wir nehmen hier immer die Default-Engine
    VelocityContext vc = new VelocityContext(context);
    StringWriter target = new StringWriter();
    this.defaultEngine.evaluate(vc,target,"merge",source);
    return target.toString();
  }


  /**
   * Leitet die Log-Ausgaben von Velocity (via SLF4J) in das Jameica-Log um.
   * INFO wird wie bisher als DEBUG geloggt.
   */
  static class VelocityLogger extends LegacyAbstractLogger
  {
    private static final long serialVersionUID = 1L;

    /**
     * ct.
     */
    VelocityLogger()
    {
      this.name = "velocity";
    }

    /**
     * @see org.slf4j.Logger#isTraceEnabled()
     */
    public boolean isTraceEnabled()
    {
      return Logger.isLogging(de.willuhn.logging.Level.TRACE);
    }

    /**
     * @see org.slf4j.Logger#isDebugEnabled()
     */
    public boolean isDebugEnabled()
    {
      return Logger.isLogging(de.willuhn.logging.Level.DEBUG);
    }

    /**
     * @see org.slf4j.Logger#isInfoEnabled()
     */
    public boolean isInfoEnabled()
    {
      return Logger.isLogging(de.willuhn.logging.Level.DEBUG);
    }

    /**
     * @see org.slf4j.Logger#isWarnEnabled()
     */
    public boolean isWarnEnabled()
    {
      return Logger.isLogging(de.willuhn.logging.Level.WARN);
    }

    /**
     * @see org.slf4j.Logger#isErrorEnabled()
     */
    public boolean isErrorEnabled()
    {
      return Logger.isLogging(de.willuhn.logging.Level.ERROR);
    }

    /**
     * @see org.slf4j.helpers.AbstractLogger#getFullyQualifiedCallerName()
     */
    protected String getFullyQualifiedCallerName()
    {
      return null;
    }

    /**
     * @see org.slf4j.helpers.AbstractLogger#handleNormalizedLoggingCall(org.slf4j.event.Level, org.slf4j.Marker, java.lang.String, java.lang.Object[], java.lang.Throwable)
     */
    protected void handleNormalizedLoggingCall(Level level, Marker marker, String pattern, Object[] args, Throwable t)
    {
      String msg = MessageFormatter.basicArrayFormat(pattern,args);
      switch (level)
      {
        case ERROR:
          Logger.error(msg,t);
          break;
        case WARN:
          Logger.warn(msg);
          break;
        case TRACE:
          Logger.trace(msg);
          break;
        default: // INFO und DEBUG
          Logger.debug(msg);
      }
    }
  }
}
