/**********************************************************************
 *
 * Copyright (c) 2004 Olaf Willuhn
 * All rights reserved.
 * 
 * This software is copyrighted work licensed under the terms of the
 * Jameica License.  Please consult the file "LICENSE" for details. 
 *
 **********************************************************************/
package de.willuhn.jameica.gui.util;

import java.util.HashMap;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.RGB;

import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.system.Settings;

/**
 * Farbwerte.
 * Wir haben die SWT-Farben hier nochmal gekapselt, damit wir sie
 * in Properties-Dateien speichern koennen.
 * Unterstuetzt jetzt auch Dark Mode durch dynamische Farbableitung.
 */
public class Color {

  private static HashMap<String, org.eclipse.swt.graphics.Color> colorCache = new HashMap<String, org.eclipse.swt.graphics.Color>();

	/**
	 * Hintergrundfarbe von Widgets.
	 * @deprecated Stattdessen sollte nur noch Color.BACKGROUND verwendet werden.
	 */
	public final static Color WIDGET_BG   = new Color(null,	                GUI.getDisplay().getSystemColor(SWT.COLOR_WIDGET_BACKGROUND).getRGB());

  /**
   * Vordergrundfarbe von Widgets.
   * @deprecated Stattdessen sollte nur noch Color.FOREGROUND verwendet werden.
   */
  public final static Color WIDGET_FG   = new Color(null,           		  GUI.getDisplay().getSystemColor(SWT.COLOR_WIDGET_FOREGROUND).getRGB());

  /**
   * Hintergrundfarbe der Views.
   * Nicht mehr konfigurierbar, weil es eine Reihe
   * von Widgets gibt, bei denen das ohnehin nicht funktioniert
   */
  public final static Color BACKGROUND 	= new Color(null,		              GUI.getDisplay().getSystemColor(SWT.COLOR_WIDGET_BACKGROUND).getRGB());

  /**
   * Vordergrundfarbe der Views.
   * Nicht konfigurierbar, damit das auch auf dunklen Themes funktioniert.
   */
  public final static Color FOREGROUND  = new Color(null,                 GUI.getDisplay().getSystemColor(SWT.COLOR_WIDGET_FOREGROUND).getRGB());

  /**
   * Weiss.
   */
  public final static Color WHITE       = new Color(null,                 GUI.getDisplay().getSystemColor(SWT.COLOR_WHITE).getRGB());

  /**
   * Schwarz.
   */
  public final static Color BLACK       = new Color(null,                 GUI.getDisplay().getSystemColor(SWT.COLOR_BLACK).getRGB());

  /**
   * Rahmenfarbe von Elementen (zB Tabellen).
   * Wird dynamisch an das Theme angepasst.
   */
  public final static Color BORDER 			= new Color("color.border",				getBorderColor());

  /**
   * Farbe von Kommentaren.
   */
  public final static Color COMMENT 		= new Color("color.comment",			getMiddle(BACKGROUND,FOREGROUND));

  /**
   * Farbe von Fehlertexten.
   * Wird fuer Dark Mode heller.
   */
  public final static Color ERROR				= new Color("color.error",				getErrorColor());

  /**
   * Farbe von Erfolgsmeldungen.
   * Wird fuer Dark Mode heller.
   */
  public final static Color SUCCESS			= new Color("color.success",			getSuccessColor());

  /**
   * Farbe von Links.
   * Wird fuer Dark Mode heller.
   */
  public final static Color LINK				= new Color("color.link",					getLinkColor());

  /**
   * Farbe von aktiven Links.
   * Wird fuer Dark Mode heller.
   */
  public final static Color LINK_ACTIVE	= new Color("color.link.active",	getLinkActiveColor());

  /**
   * Hintergrundfarbe von Pflichtfeldern.
   * Wird fuer Dark Mode angepasst.
   */
  public final static Color MANDATORY_BG = new Color("color.mandatory.bg",  getMandatoryBgColor());

  /**
   * Hintergrundfarbe von eigenen Tooltips.
   * Wird fuer Dark Mode angepasst.
   */
  public final static Color TOOLTIP_BG = new Color("color.tooltip.bg", getTooltipBgColor());

  private String name;
	private RGB value;
	private RGB defaultValue;
	private static Settings settings = new Settings(Color.class);
  
  /**
   * Errechnet einen Farbton, der sich genau zwischen beiden Farben befindet,
   * Wird verwendet, um eine passende Text-Farbe fuer Kommentare zu errechnen, die genau zwischen
   * Vorder- und Hintergrund ist. 
   * @param c1 Farbe 1.
   * @param c2 Farbe 2.
   * @return die errechnete Farbe.
   */
  private static RGB getMiddle(Color c1, Color c2)
  {
    RGB r1 = c1.getSWTColor().getRGB();
    RGB r2 = c2.getSWTColor().getRGB();
    return new RGB(middle(r1.red,r2.red),middle(r1.green,r2.green),middle(r1.blue,r2.blue));
  }
  
  /**
   * Errechnet den Mittelwert.
   * @param i1 Wert 1.
   * @param i2 Wert 2.
   * @return der Mittelwert.
   */
  private static int middle(int i1, int i2)
  {
    return (i1 + i2) / 2;
  }
  
  /**
   * Liefert die Border-Farbe abhaengig vom Theme.
   * @return die Border-Farbe.
   */
  private static RGB getBorderColor()
  {
    ThemeManager.initialize();
    RGB bg = BACKGROUND.getSWTColor().getRGB();
    return ThemeManager.isDarkMode() ? ThemeManager.lighten(bg, 30) : new RGB(0, 0, 0);
  }
  
  /**
   * Liefert die Error-Farbe abhaengig vom Theme.
   * @return die Error-Farbe.
   */
  private static RGB getErrorColor()
  {
    ThemeManager.initialize();
    return ThemeManager.isDarkMode() ? new RGB(255, 100, 100) : new RGB(250, 10, 10);
  }
  
  /**
   * Liefert die Success-Farbe abhaengig vom Theme.
   * @return die Success-Farbe.
   */
  private static RGB getSuccessColor()
  {
    ThemeManager.initialize();
    return ThemeManager.isDarkMode() ? new RGB(100, 200, 100) : new RGB(0, 130, 32);
  }
  
  /**
   * Liefert die Link-Farbe abhaengig vom Theme.
   * @return die Link-Farbe.
   */
  private static RGB getLinkColor()
  {
    ThemeManager.initialize();
    return ThemeManager.isDarkMode() ? new RGB(100, 150, 255) : new RGB(0, 0, 100);
  }
  
  /**
   * Liefert die aktive Link-Farbe abhaengig vom Theme.
   * @return die aktive Link-Farbe.
   */
  private static RGB getLinkActiveColor()
  {
    ThemeManager.initialize();
    return ThemeManager.isDarkMode() ? new RGB(150, 180, 255) : new RGB(0, 0, 200);
  }
  
  /**
   * Liefert die Mandatory-BG-Farbe abhaengig vom Theme.
   * @return die Mandatory-BG-Farbe.
   */
  private static RGB getMandatoryBgColor()
  {
    ThemeManager.initialize();
    if (ThemeManager.isDarkMode())
      {
      RGB bg = BACKGROUND.getSWTColor().getRGB();
      return ThemeManager.lighten(bg, 20);
      }
    return new RGB(255, 240, 220);
  }
  
  /**
   * Liefert die Tooltip-BG-Farbe abhaengig vom Theme.
   * @return die Tooltip-BG-Farbe.
   */
  private static RGB getTooltipBgColor()
  {
    ThemeManager.initialize();
    if (ThemeManager.isDarkMode())
      {
      RGB bg = BACKGROUND.getSWTColor().getRGB();
      return ThemeManager.lighten(bg, 15);
      }
    return new RGB(239, 230, 159);
  }
  
  /**
	 * ct.
   * @param name Alias-Name der Farbe.
   * @param defaultValue Default-Farbwert.
   */
  public Color(String name,RGB defaultValue)
	{
		this.name = name;
		this.defaultValue = defaultValue;
	}
	
	/**
	 * Liefert das zugehoerige SWT-Color-Objekt.
   * @return die zugehoerige SWT-Farbe.
   */
  public final org.eclipse.swt.graphics.Color getSWTColor()
	{
		if (value == null)
    		value = name != null ? settings.getRGB(name,defaultValue) : defaultValue;
      
    org.eclipse.swt.graphics.Color c = colorCache.get(value.toString());
    if (c != null && !c.isDisposed())
      return c;
    
    c = new org.eclipse.swt.graphics.Color(GUI.getDisplay(),value);
    colorCache.put(value.toString(),c);
    return c;
	}
	
  /**
   * Speichert einen neuen Farbwert.
   * @param newColor die neue Farbe.
   */
  public final void setSWTColor(org.eclipse.swt.graphics.Color newColor)
	{
		if (newColor == null || newColor.isDisposed())
			return;
		value = newColor.getRGB();
    
    if (name != null)
      settings.setAttribute(name,value);
    
    colorCache.remove(value.toString());
	}

	/**
   * Setzt die Farbe wieder auf den Default-Wert zurueck.
   */
  public final void reset()
	{
		value = defaultValue;
    if (name != null)
      settings.setAttribute(name,value);

    colorCache.remove(value.toString());
  }
}