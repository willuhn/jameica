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
import org.eclipse.swt.widgets.Display;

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
  public final static Color COMMENT 		= new Color("color.comment",			getCommentColor());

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

  // Initiale Defaults synthetisch normalisieren: Die SWT-Systemfarbe
  // ist auf macOS im Light Mode ein Grauton (zB 242) statt weiss.
  // Beim Start soll hell also schon weiss/schwarz sein, nicht erst
  // nach dem ersten Theme-Wechsel.
  static
  {
    try
    {
      if (ThemeManager.isDarkMode())
      {
        WIDGET_BG.defaultValue = new RGB(45, 45, 45);
        WIDGET_FG.defaultValue = new RGB(235, 235, 235);
      }
      else
      {
        WIDGET_BG.defaultValue = new RGB(255, 255, 255);
        WIDGET_FG.defaultValue = new RGB(0, 0, 0);
      }
      BACKGROUND.defaultValue = WIDGET_BG.defaultValue;
      FOREGROUND.defaultValue = WIDGET_FG.defaultValue;
    }
    catch (Exception e)
    {
      // Display noch nicht verfuegbar: Systemfarben behalten.
    }
  }

  private String name;
	private RGB value;
	private RGB defaultValue;
	private static Settings settings = new Settings(Color.class);
  private static Boolean lastKnownDarkMode = null;

  /**
   * Erkennt einen Theme-Wechsel waehrend der Laufzeit und invalidiert
   * dann alle gecachten Farbwerte, damit neue Ansichten sofort die
   * Farben des aktuellen System-Themes verwenden.
   */
  private static void checkThemeChange()
  {
    boolean dark = ThemeManager.isDarkMode();
    if (lastKnownDarkMode != null && lastKnownDarkMode.booleanValue() == dark)
      return;
    boolean first = lastKnownDarkMode == null;
    lastKnownDarkMode = dark;
    if (first)
      return;
    de.willuhn.logging.Logger.info("Color theme flip to " + (dark ? "dark" : "light") + " mode");
    // Defaults aus den aktuellen Systemfarben neu ableiten
    Display display = GUI.getDisplay();
    if (display == null || display.isDisposed())
      return;
    // Nach einem Theme-Wechsel sind die SWT-Systemfarben auf macOS
    // nicht verlaesslich (stale oder Grauton statt Weiss) - daher
    // immer synthetische Defaults fuer das erkannte Theme verwenden,
    // damit hell immer weiss/schwarz und dunkel immer 45/235 ist.
    if (dark)
    {
      WIDGET_BG.defaultValue = new RGB(45, 45, 45);
      WIDGET_FG.defaultValue = new RGB(235, 235, 235);
    }
    else
    {
      WIDGET_BG.defaultValue = new RGB(255, 255, 255);
      WIDGET_FG.defaultValue = new RGB(0, 0, 0);
    }
    BACKGROUND.defaultValue = WIDGET_BG.defaultValue;
    FOREGROUND.defaultValue = WIDGET_FG.defaultValue;
    WHITE.defaultValue = display.getSystemColor(SWT.COLOR_WHITE).getRGB();
    BLACK.defaultValue = display.getSystemColor(SWT.COLOR_BLACK).getRGB();
    BORDER.defaultValue = getBorderColor();
    COMMENT.defaultValue = getCommentColor();
    ERROR.defaultValue = getErrorColor();
    SUCCESS.defaultValue = getSuccessColor();
    LINK.defaultValue = getLinkColor();
    LINK_ACTIVE.defaultValue = getLinkActiveColor();
    MANDATORY_BG.defaultValue = getMandatoryBgColor();
    TOOLTIP_BG.defaultValue = getTooltipBgColor();
    Color[] all = {WIDGET_BG, WIDGET_FG, BACKGROUND, FOREGROUND, WHITE, BLACK,
        BORDER, COMMENT, ERROR, SUCCESS, LINK, LINK_ACTIVE, MANDATORY_BG, TOOLTIP_BG};
    for (Color c : all)
      c.value = null;
    colorCache.clear();
  }
  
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
   * Wird aus der Hintergrundfarbe abgeleitet.
   * @return die Border-Farbe.
   */
  private static RGB getBorderColor()
  {
    ThemeManager.initialize();
    RGB bg = BACKGROUND.getSWTColor().getRGB();
    return ThemeManager.isDarkMode() ? ThemeManager.lighten(bg, 30) : ThemeManager.darken(bg, 20);
  }
  
  /**
   * Liefert die Error-Farbe abhaengig vom Theme.
   * Wird aus einer Basisfarbe abgeleitet und an das Theme angepasst.
   * @return die Error-Farbe.
   */
  private static RGB getErrorColor()
  {
    ThemeManager.initialize();
    if (ThemeManager.isDarkMode())
      return ThemeManager.lighten(new RGB(200, 50, 50), 20);
    return new RGB(200, 50, 50);
  }
  
  /**
   * Liefert die Success-Farbe abhaengig vom Theme.
   * Wird aus einer Basisfarbe abgeleitet und an das Theme angepasst.
   * @return die Success-Farbe.
   */
  private static RGB getSuccessColor()
  {
    ThemeManager.initialize();
    if (ThemeManager.isDarkMode())
      return ThemeManager.lighten(new RGB(50, 150, 50), 20);
    return new RGB(50, 150, 50);
  }
  
  /**
   * Liefert die Link-Farbe abhaengig vom Theme.
   * Wird aus einer Basisfarbe abgeleitet und an das Theme angepasst.
   * @return die Link-Farbe.
   */
  private static RGB getLinkColor()
  {
    ThemeManager.initialize();
    if (ThemeManager.isDarkMode())
      return ThemeManager.lighten(new RGB(50, 100, 200), 30);
    return new RGB(50, 100, 200);
  }
  
  /**
   * Liefert die aktive Link-Farbe abhaengig vom Theme.
   * Wird aus einer Basisfarbe abgeleitet und an das Theme angepasst.
   * @return die aktive Link-Farbe.
   */
  private static RGB getLinkActiveColor()
  {
    ThemeManager.initialize();
    if (ThemeManager.isDarkMode())
      return ThemeManager.lighten(new RGB(50, 100, 200), 40);
    return new RGB(50, 100, 200);
  }
  
  /**
   * Liefert die Mandatory-BG-Farbe abhaengig vom Theme.
   * Wird aus der Hintergrundfarbe abgeleitet.
   * @return die Mandatory-BG-Farbe.
   */
  private static RGB getMandatoryBgColor()
  {
    ThemeManager.initialize();
    RGB bg = BACKGROUND.getSWTColor().getRGB();
    if (ThemeManager.isDarkMode())
      return ThemeManager.lighten(bg, 20);
    return ThemeManager.lighten(bg, 10);
  }
  
  /**
   * Liefert die Tooltip-BG-Farbe abhaengig vom Theme.
   * Wird aus der Hintergrundfarbe abgeleitet.
   * @return die Tooltip-BG-Farbe.
   */
  private static RGB getTooltipBgColor()
  {
    ThemeManager.initialize();
    RGB bg = BACKGROUND.getSWTColor().getRGB();
    if (ThemeManager.isDarkMode())
      return ThemeManager.lighten(bg, 15);
    return ThemeManager.lighten(bg, 5);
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
  private static RGB getCommentColor()
  {
    ThemeManager.initialize();
    RGB middle = getMiddle(BACKGROUND,FOREGROUND);
    // Auf dunklem Hintergrund deutlich aufhellen, sonst kaum lesbar
    return ThemeManager.isDarkMode() ? ThemeManager.lighten(middle, 35) : middle;
  }

  /**
   * Prueft, ob eine gespeicherte Farbe gegen den aktuellen Hintergrund
   * noch ausreichend Kontrast hat. Gespeicherte Light-Mode-Farben
   * (zB dunkelblau/grau) wuerden auf dunklem Hintergrund sonst
   * kaum lesbar sein -> dann wird der theme-abhaengige Default genutzt.
   */
  private boolean hasUsableContrast(RGB stored)
  {
    if (stored == null || defaultValue == null)
      return true;
    RGB bg = BACKGROUND.defaultValue;
    int storedBrightness = (stored.red + stored.green + stored.blue) / 3;
    int bgBrightness = (bg.red + bg.green + bg.blue) / 3;
    boolean isBackgroundColor = name != null && name.endsWith(".bg");
    if (isBackgroundColor)
      return ThemeManager.isDarkMode() ? storedBrightness < 128 : storedBrightness > 128;
    // Text-/Akzentfarben brauchen deutlichen Helligkeitsunterschied zum Hintergrund
    return Math.abs(storedBrightness - bgBrightness) >= 50;
  }

  public final org.eclipse.swt.graphics.Color getSWTColor()
	{
    checkThemeChange();
		if (value == null)
    {
      RGB stored = name != null ? settings.getRGB(name,defaultValue) : defaultValue;
      value = hasUsableContrast(stored) ? stored : defaultValue;
    }
      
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