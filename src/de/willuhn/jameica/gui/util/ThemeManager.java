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
  private static long lastMacCheck = 0;
  private static Boolean macDark = null;

  /**
   * Erkennt das aktuelle System-Theme live (nicht nur einmalig beim Start).
   * Auf macOS meldet SWT die Systemfarben beim Theme-Wechsel nicht
   * zuverlaessig, daher wird dort die AppleInterfaceStyle-Einstellung
   * abgefragt. Auf anderen Plattformen wird die Helligkeit der
   * SWT-Systemfarbe verwendet.
   */
  public static void initialize()
  {
    if (isMacOS())
      {
      long now = System.currentTimeMillis();
      if (macDark == null || now - lastMacCheck >= 1000)
        {
        lastMacCheck = now;
        macDark = detectMacDarkMode();
        }
      if (macDark != null)
        {
        darkMode = macDark.booleanValue();
        return;
        }
      }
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
  }

  private static boolean isMacOS()
  {
    String os = System.getProperty("os.name", "");
    return os.toLowerCase().contains("mac");
  }

  /**
   * Liest auf macOS die globale Appearance-Einstellung.
   * @return true bei Dark Mode, false bei Light Mode, null wenn nicht lesbar.
   */
  private static Boolean detectMacDarkMode()
  {
    try
    {
      Process p = new ProcessBuilder("defaults", "read", "-g", "AppleInterfaceStyle").redirectErrorStream(true).start();
      java.io.InputStream in = p.getInputStream();
      java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
      byte[] buf = new byte[256];
      int n;
      while ((n = in.read(buf)) != -1)
        baos.write(buf, 0, n);
      int rc = p.waitFor();
      String out = baos.toString().trim();
      if (rc != 0 || out.isEmpty())
        return Boolean.FALSE; // Kein Eintrag = Light Mode
      return Boolean.valueOf("Dark".equalsIgnoreCase(out));
    }
    catch (Exception e)
    {
      return null;
    }
  }

  /**
   * @return true wenn Dark Mode aktiv ist (live vom System abgefragt).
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
