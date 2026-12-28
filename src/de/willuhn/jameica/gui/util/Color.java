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
 */
public class Color {

  private static HashMap<String, org.eclipse.swt.graphics.Color> colorCache = new HashMap<String, org.eclipse.swt.graphics.Color>();

	/**
	 * Hintergrundfarbe von Widgets.
	 * @deprecated Stattdessen sollte nur noch Color.BACKGROUND verwendet werden.
	 */
	public final static Color WIDGET_BG   = new Color(null, SWT.COLOR_WIDGET_BACKGROUND);

  /**
   * Vordergrundfarbe von Widgets.
   * @deprecated Stattdessen sollte nur noch Color.FOREGROUND verwendet werden.
   */
  public final static Color WIDGET_FG   = new Color(null, SWT.COLOR_WIDGET_FOREGROUND);

  /**
   * Hintergrundfarbe der Views.
   * Nicht mehr konfigurierbar, weil es eine Reihe
   * von Widgets gibt, bei denen das ohnehin nicht funktioniert
   */
  public final static Color BACKGROUND 	= new Color(null, SWT.COLOR_WIDGET_BACKGROUND);

  /**
   * Vordergrundfarbe der Views.
   * Nicht konfigurierbar, damit das auch auf dunklen Themes funktioniert.
   */
  public final static Color FOREGROUND  = new Color(null, SWT.COLOR_WIDGET_FOREGROUND);

  /**
   * Weiss.
   */
  public final static Color WHITE       = new Color(null, SWT.COLOR_WHITE);

  /**
   * Schwarz.
   */
  public final static Color BLACK       = new Color(null, SWT.COLOR_BLACK);

  /**
   * Rahmenfarbe von Elementen (zB Tabellen).
   */
  public final static Color BORDER 			= new Color("color.border",				new RGB(0,0,0), Derived.BORDER);

  /**
   * Farbe von Kommentaren.
   */
  public final static Color COMMENT 		= new Color("color.comment",			new RGB(128,128,128), Derived.COMMENT);

  /**
   * Farbe von Fehlertexten.
   */
  public final static Color ERROR				= new Color("color.error",				new RGB(250,10,10));

  /**
   * Farbe von Erfolgsmeldungen.
   */
  public final static Color SUCCESS			= new Color("color.success",			new RGB(0,130,32));

  /**
   * Farbe von Links.
   */
  public final static Color LINK				= new Color("color.link",					new RGB(0,0,100), Derived.LINK);

  /**
   * Farbe von aktiven Links.
   */
  public final static Color LINK_ACTIVE	= new Color("color.link.active",	new RGB(0,0,200), Derived.LINK_ACTIVE);

  /**
   * Hintergrundfarbe von Pflichtfeldern.
   */
  public final static Color MANDATORY_BG = new Color("color.mandatory.bg",  new RGB(255,240,220));

  /**
   * Hintergrundfarbe von eigenen Tooltips.
   */
  public final static Color TOOLTIP_BG = new Color("color.tooltip.bg", new RGB(239,230,159));

  enum Derived { NONE, COMMENT, BORDER, LINK, LINK_ACTIVE }
  private String name;
	private RGB value;
	private RGB defaultValue;
	private int systemColorId = -1;
	private Derived derived = Derived.NONE;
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
	 * ct.
   * @param name Alias-Name der Farbe.
   * @param defaultValue Default-Farbwert.
   */
  public Color(String name,RGB defaultValue)
	{
		this.name = name;
		this.defaultValue = defaultValue;
	}
  /** Dynamische SWT-Systemfarbe: wird bei jedem Zugriff aktuell gelesen, kein fester RGB-Wert. */
  public Color(String name,int systemColorId)
	{
		this.name = name;
		this.systemColorId = systemColorId;
	}
  public Color(String name,RGB defaultValue,Derived derived)
	{
		this.name = name;
		this.defaultValue = defaultValue;
		this.derived = derived;
	}
  private RGB resolveValue()
	{
		if (systemColorId == SWT.COLOR_WIDGET_BACKGROUND) return ThemeManager.getBackgroundRGB();
		if (systemColorId == SWT.COLOR_WIDGET_FOREGROUND) return ThemeManager.getForegroundRGB();
		if (systemColorId >= 0) {
			try {
				org.eclipse.swt.widgets.Display d = GUI.getDisplay();
				if (d != null && !d.isDisposed()) return d.getSystemColor(systemColorId).getRGB();
			} catch (Exception ignored) { }
			return defaultValue != null ? defaultValue : new RGB(0,0,0);
		}
		// Link-Farben im Dark Mode immer aufhellen (auch bei gespeicherter Einstellung)
		if ((derived == Derived.LINK || derived == Derived.LINK_ACTIVE) && ThemeManager.isDarkMode())
			return derived == Derived.LINK ? new RGB(120,160,255) : new RGB(150,185,255);
		if (derived != Derived.NONE && name != null && settings.getString(name + ".r", null) == null) {
			if (derived == Derived.COMMENT) return getMiddle(BACKGROUND, FOREGROUND);
			if (derived == Derived.BORDER) return ThemeManager.getBorderRGB();
			if (ThemeManager.isDarkMode()) return derived == Derived.LINK ? new RGB(120,160,255) : new RGB(150,185,255);
			return defaultValue;
		}
		if (value == null) value = name != null ? settings.getRGB(name, defaultValue) : defaultValue;
		return value;
	}  /** Entfernt den Cache (z. B. nach Theme-Wechsel).
   *  Die gecachten Color-Objekte werden bewusst NICHT disposed: Sie sind
   *  geteilt und koennen noch von Controls referenziert werden. Ein dispose()
   *  wuerde diese Controls auf die native (falsche) Farbe zurueckfallen lassen. */
  public static void invalidateCache()
  {
    colorCache.clear();
  }
	
	/**
	 * Liefert das zugehoerige SWT-Color-Objekt.
   * @return die zugehoerige SWT-Farbe.
   */
  public final org.eclipse.swt.graphics.Color getSWTColor()
	{
    RGB rgb = resolveValue();
    org.eclipse.swt.graphics.Color c = colorCache.get(rgb.toString());
    if (c != null && !c.isDisposed())
      return c;
    c = new org.eclipse.swt.graphics.Color(GUI.getDisplay(),rgb);
    colorCache.put(rgb.toString(),c);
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
