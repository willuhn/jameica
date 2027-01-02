/**********************************************************************
 *
 * Copyright (c) by Olaf Willuhn
 * All rights reserved
 *
 **********************************************************************/

package de.willuhn.jameica.system;

import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import de.willuhn.jameica.Main;
import de.willuhn.logging.Logger;

/**
 * Startet eine neue Instanz von Jameica mit den Parametern der aktuellen Instanz.
 * Darf erst aufgerufen werden, wenn die aktuelle Instanz komplett heruntergefahren
 * ist. Andernfalls waeren Lock-Datei und Datenbanken noch in Benutzung.
 */
class Relauncher
{
  /**
   * Die Bundle-ID aus der Info.plist.
   */
  private final static String MACOS_BUNDLE_ID = "de.willuhn.jameica";

  /**
   * Startet die neue Instanz.
   * @throws IOException wenn der Prozess nicht gestartet werden konnte.
   */
  static void launch() throws IOException
  {
    if (launchMacOSBundle())
      return;

    // Die Parameter loggen wir nicht mit. Da koennte das Master-Passwort enthalten sein.
    final List<String> command = getCommand();
    Logger.info("launching new instance via " + command.get(0));

    // Stdin bleibt eine Pipe. Mit dem Beenden der aktuellen Instanz ist sie geschlossen
    final ProcessBuilder pb = new ProcessBuilder(command);
    pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
    pb.redirectError(ProcessBuilder.Redirect.INHERIT);
    pb.start();
  }

  /**
   * Startet die neue Instanz unter MacOS ueber das App-Bundle, wenn auch die aktuelle darueber gestartet wurde.
   * Nur dann bleibt die Zuordnung zur App (Dock, Berechtigung fuer die Kamera) erhalten.
   * @return true, wenn die neue Instanz gestartet wurde.
   */
  private static boolean launchMacOSBundle()
  {
    if (Application.getPlatform().getOS() != Platform.OS_MAC || !MACOS_BUNDLE_ID.equals(System.getenv("__CFBundleIdentifier")))
      return false;

    try
    {
      // Das Start-Script wechselt in das Bundle
      final File bundle = new File(".").getCanonicalFile();
      if (!bundle.getName().endsWith(".app"))
        return false;

      final List<String> command = new ArrayList<>(Arrays.asList("/usr/bin/open","-n",bundle.getPath(),"--args"));
      for (String s:Application.getStartupParams().getParams())
      {
        if (!s.equals("-o")) // Fuegt das Start-Script selbst hinzu
          command.add(s);
      }
      command.addAll(getWorkdirParams());

      Logger.info("launching new instance via " + bundle);
      final int exit = new ProcessBuilder(command).start().waitFor();
      if (exit == 0)
        return true;

      Logger.warn("unable to launch " + bundle + ", exit code: " + exit);
    }
    catch (InterruptedException e)
    {
      Thread.currentThread().interrupt();
      Logger.error("interrupted while launching app bundle",e);
    }
    catch (IOException e)
    {
      Logger.error("unable to launch app bundle",e);
    }
    return false;
  }

  /**
   * Liefert die Kommandozeile fuer die neue Instanz.
   * @return die Kommandozeile.
   */
  private static List<String> getCommand()
  {
    final ProcessHandle.Info info = ProcessHandle.current().info();

    final List<String> command = new ArrayList<>();
    command.add(info.command().orElse(System.getProperty("java.home") + File.separator + "bin" + File.separator + "java"));

    // Unter Linux und MacOS kriegen wir die originalen Parameter direkt vom Betriebssystem.
    // Unter Windows gibt es die nicht, da muessen wir sie rekonstruieren.
    final String[] args = info.arguments().orElse(null);
    if (args != null)
      command.addAll(Arrays.asList(args));
    else
      command.addAll(getJavaParams());

    command.addAll(getWorkdirParams());
    return command;
  }

  /**
   * Rekonstruiert die Parameter fuer Java aus der laufenden VM.
   * @return die Parameter fuer Java.
   */
  private static List<String> getJavaParams()
  {
    final List<String> params = new ArrayList<>(ManagementFactory.getRuntimeMXBean().getInputArguments());

    // SWT benoetigt das unter MacOS zwingend. Die VM liefert den Parameter aber nicht zurueck.
    if (Application.getPlatform().getOS() == Platform.OS_MAC)
      params.add("-XstartOnFirstThread");

    final String classpath = System.getProperty("java.class.path");
    if (classpath.endsWith(".jar") && !classpath.contains(File.pathSeparator))
    {
      params.add("-jar");
      params.add(classpath);
    }
    else
    {
      params.add("-cp");
      params.add(classpath);
      params.add(Main.class.getName());
    }

    params.addAll(Arrays.asList(Application.getStartupParams().getParams()));
    return params;
  }

  /**
   * Liefert die Parameter, mit denen die neue Instanz den aktuellen Benutzerordner
   * verwendet, ohne den User erneut danach zu fragen.
   * @return die Parameter. Leer, wenn der User ohnehin nicht gefragt wird.
   */
  private static List<String> getWorkdirParams()
  {
    if (Application.getStartupParams().getWorkDir() != null || !BootstrapSettings.getAskWorkdir())
      return new ArrayList<>();

    return Arrays.asList("-f",Application.getConfig().getWorkDir());
  }
}
