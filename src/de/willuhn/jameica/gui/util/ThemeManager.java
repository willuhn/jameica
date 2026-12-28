package de.willuhn.jameica.gui.util;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Display;

import de.willuhn.jameica.gui.GUI;
import de.willuhn.logging.Logger;

/**
 * Zentrale, plattformuebergreifende Erkennung des System-Themes.
 * Nutzt Display.isSystemDarkTheme(), falls vorhanden (SWT 3.131+),
 * andernfalls die Helligkeit der SWT-Systemfarbe COLOR_WIDGET_BACKGROUND.
 * Kein plattformspezifischer Prozessaufruf (z. B. macOS "defaults read").
 */
public class ThemeManager {

  public interface ThemeListener {
    void themeChanged(boolean darkMode);
  }

  private static final List<ThemeListener> listeners = new ArrayList<ThemeListener>();
  private static Boolean cachedDarkMode = null;
  private static long lastCheckMillis = 0;

  public static boolean isDarkMode() {
    if (cachedDarkMode == null) {
      cachedDarkMode = detectDarkMode();
    }
    return cachedDarkMode.booleanValue();
  }

  /** Prueft hoechstens alle 500 ms; bei Aenderung Cache invalidieren und Listener benachrichtigen. */
  public static void checkForThemeChange() {
    long now = System.currentTimeMillis();
    if (now - lastCheckMillis < 500) return;
    lastCheckMillis = now;
    boolean dark = detectDarkMode();
    if (cachedDarkMode == null) {
      cachedDarkMode = Boolean.valueOf(dark);
      // Erste Erkennung auch melden, damit neu erzeugte Views die Palette erhalten
      for (ThemeListener l : new ArrayList<ThemeListener>(listeners)) {
        try { l.themeChanged(dark); } catch (Exception e) { Logger.warn("ThemeListener failed: " + e); }
      }
      return;
    }
    if (cachedDarkMode.booleanValue() != dark) {
      cachedDarkMode = Boolean.valueOf(dark);
      Logger.info("system theme changed to " + (dark ? "dark" : "light"));
      Color.invalidateCache();
      for (ThemeListener l : new ArrayList<ThemeListener>(listeners)) {
        try { l.themeChanged(dark); } catch (Exception e) { Logger.warn("ThemeListener failed: " + e); }
      }
    }
  }

  public static void addThemeListener(ThemeListener l) { if (l != null && !listeners.contains(l)) listeners.add(l); }
  public static void removeThemeListener(ThemeListener l) { listeners.remove(l); }

  // Explizite Palette: SWT-Systemfarben folgen dem Dark Mode auf Cocoa nicht
  // zuverlaessig (Composite-Grund bleibt weiss, Schrift dunkel).
  public static RGB getBackgroundRGB() { return isDarkMode() ? new RGB(45,45,45) : new RGB(255,255,255); }
  public static RGB getForegroundRGB() { return isDarkMode() ? new RGB(235,235,235) : new RGB(0,0,0); }
  /** Eingabefelder leicht vom Grund absetzen, damit sie nicht in der Flaeche verschwinden. */
  public static RGB getInputBackgroundRGB() { return isDarkMode() ? new RGB(65,65,65) : new RGB(255,255,255); }
  /** Abgeleitete Rahmenfarbe: Vordergrund mit Hintergrund gemischt (sichtbar in beiden Modi). */
  public static RGB getBorderRGB() {
    RGB bg = getBackgroundRGB(), fg = getForegroundRGB();
    return new RGB(mix(bg.red,fg.red), mix(bg.green,fg.green), mix(bg.blue,fg.blue));
  }
  private static int mix(int a, int b) { return (a + b) / 2; }

  private static boolean detectDarkMode() {
    try {
      Method m = Display.class.getMethod("isSystemDarkTheme");
      return ((Boolean) m.invoke(null)).booleanValue();
    } catch (Exception e) {
      // SWT ohne isSystemDarkTheme() oder Erkennung nicht verfuegbar: Helligkeits-Fallback.
      try {
        Display d = GUI.getDisplay();
        if (d != null && !d.isDisposed()) {
          RGB bg = d.getSystemColor(SWT.COLOR_WIDGET_BACKGROUND).getRGB();
          return (0.299 * bg.red + 0.587 * bg.green + 0.114 * bg.blue) < 128;
        }
      } catch (Exception ignored) { }
      return false;
    }
  }
}
