/**********************************************************************
 *
 * Copyright (c) 2026 Olaf Willuhn
 * All rights reserved.
 * 
 * This software is copyrighted work licensed under the terms of the
 * Jameica License.  Please consult the file "LICENSE" for details. 
 *
 **********************************************************************/
package de.willuhn.jameica.gui.util;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Display;

import de.willuhn.jameica.gui.GUI;

/**
 * Verwaltet das Theme (hell/dunkel) der Anwendung.
 * Erkennt automatisch das System-Theme und stellt entsprechende Farben bereit.
 */
public class ThemeManager
{
  private static boolean darkMode = false;
  private static boolean initialized = false;
  
  /**
   * Initialisiert den ThemeManager.
   * Erkennt das System-Theme basierend auf der Helligkeit der SWT-Systemfarben.
   */
  public static void initialize()
  {
    if (initialized)
      return;
    
    Display display = GUI.getDisplay();
    if (display != null && !display.isDisposed())
      {
      // Pruefe ob das System im Dark Mode ist
      // SWT COLOR_WIDGET_BACKGROUND ist hell bei light theme, dunkel bei dark theme
      org.eclipse.swt.graphics.Color bgColor = display.getSystemColor(SWT.COLOR_WIDGET_BACKGROUND);
      if (bgColor != null)
        {
        RGB bg = bgColor.getRGB();
        // Berechne Helligkeit: (R + G + B) / 3
        int brightness = (bg.red + bg.green + bg.blue) / 3;
        darkMode = brightness < 128;
        }
      }
    initialized = true;
  }
  
  /**
   * @return true wenn Dark Mode aktiv ist.
   */
  public static boolean isDarkMode()
  {
    initialize();
    return darkMode;
  }
  
  /**
   * Prueft ob eine Farbe als "dunkel" gilt.
   * @param rgb die zu pruefende Farbe.
   * @return true wenn die Farbe dunkel ist.
   */
  public static boolean isDark(RGB rgb)
  {
    int brightness = (rgb.red + rgb.green + rgb.blue) / 3;
    return brightness < 128;
  }
  
  /**
   * Errechnet eine hellere Variante einer Farbe.
   * @param rgb die Ausgangsfarbe.
   * @param amount der Prozentsatz (0-100) um den aufgehellt werden soll.
   * @return die aufgehellte Farbe.
   */
  public static RGB lighten(RGB rgb, int amount)
  {
    int r = Math.min(255, rgb.red + (255 - rgb.red) * amount / 100);
    int g = Math.min(255, rgb.green + (255 - rgb.green) * amount / 100);
    int b = Math.min(255, rgb.blue + (255 - rgb.blue) * amount / 100);
    return new RGB(r, g, b);
  }
  
  /**
   * Errechnet eine dunklere Variante einer Farbe.
   * @param rgb die Ausgangsfarbe.
   * @param amount der Prozentsatz (0-100) um den abgedunkelt werden soll.
   * @return die abgedunkelte Farbe.
   */
  public static RGB darken(RGB rgb, int amount)
  {
    int r = Math.max(0, rgb.red * (100 - amount) / 100);
    int g = Math.max(0, rgb.green * (100 - amount) / 100);
    int b = Math.max(0, rgb.blue * (100 - amount) / 100);
    return new RGB(r, g, b);
  }
  
  /**
   * Errechnet die konträre Farbe (fuer Text auf Hintergrund).
   * @param rgb die Hintergrundfarbe.
   * @return schwarz oder weiss, je nachdem was besser lesbar ist.
   */
  public static RGB getContrastingColor(RGB rgb)
  {
    int brightness = (rgb.red + rgb.green + rgb.blue) / 3;
    return brightness < 128 ? new RGB(255, 255, 255) : new RGB(0, 0, 0);
  }
}
