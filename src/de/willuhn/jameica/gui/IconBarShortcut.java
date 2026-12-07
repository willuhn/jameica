package de.willuhn.jameica.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.eclipse.jface.bindings.keys.KeyStroke;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Event;

/**
 * Eine globale Tastenkombination fuer einen Symbolleisten-Eintrag.
 */
public final class IconBarShortcut
{
  private static final List<String> MODIFIERS = Arrays.asList(
      "", "ALT", "CTRL", "ALT+CTRL", "SHIFT", "ALT+SHIFT", "CTRL+SHIFT", "ALT+CTRL+SHIFT",
      "COMMAND", "ALT+COMMAND", "CTRL+COMMAND", "ALT+CTRL+COMMAND",
      "SHIFT+COMMAND", "ALT+SHIFT+COMMAND", "CTRL+SHIFT+COMMAND", "ALT+CTRL+SHIFT+COMMAND");

  private final String modifier;
  private final String key;
  private final int modifierMask;
  private final int keyCode;

  public IconBarShortcut(String modifier, String key)
  {
    modifier = normalizeModifier(modifier);

    int parsedKey = parseKey(key);
    boolean functionKey = isFunctionKey(parsedKey) || isNavigationKey(parsedKey);
    if (!functionKey && !isPrintable(parsedKey))
      throw new IllegalArgumentException("Invalid shortcut key: " + key);
    if (isNavigationKey(parsedKey) && (modifier.length() == 0 || "SHIFT".equals(modifier)))
      throw new IllegalArgumentException("Navigation shortcuts require Ctrl, Alt or Command");
    if (modifier.length() == 0 && !functionKey)
      throw new IllegalArgumentException("Printable shortcuts require a modifier");
    if ("SHIFT".equals(modifier) && !functionKey)
      throw new IllegalArgumentException("Shift-only printable shortcuts are not supported");
    if ("ALT".equals(modifier) && parsedKey == SWT.F4)
      throw new IllegalArgumentException("ALT+F4 is reserved by the operating system");

    this.modifier = modifier;
    this.keyCode = Character.isLetter(parsedKey) ? Character.toLowerCase(parsedKey) : parsedKey;
    this.key = formatKey(parsedKey);
    this.modifierMask = getModifierMask(modifier);
  }

  public static IconBarShortcut parse(String value)
  {
    if (value == null || value.trim().length() == 0)
      return null;
    int separator = value.lastIndexOf('+');
    return new IconBarShortcut(separator < 0 ? "" : value.substring(0,separator),
        value.substring(separator + 1));
  }

  public static IconBarShortcut fromKeyStroke(KeyStroke keyStroke)
  {
    if (keyStroke == null)
      return null;

    int mask = keyStroke.getModifierKeys();
    String modifier = getModifier(mask);
    return new IconBarShortcut(modifier,formatKey(keyStroke.getNaturalKey()));
  }

  public static List<String> getKeys(String modifier)
  {
    int mask = getModifierMask(modifier);
    List<String> keys = new ArrayList<String>();
    if (mask != 0 && mask != SWT.SHIFT)
    {
      for (int codePoint=33;codePoint<=126;++codePoint)
        keys.add(formatKey(codePoint));
    }
    for (int i=1;i<=12;++i)
    {
      if ("ALT".equals(modifier) && i == 4)
        continue;
      keys.add("F" + i);
    }
    return keys;
  }

  public String getModifier()
  {
    return this.modifier;
  }

  public String getKey()
  {
    return this.key;
  }

  public KeyStroke getKeyStroke()
  {
    return KeyStroke.getInstance(this.modifierMask,this.keyCode);
  }

  public String getLabel()
  {
    return getLabel(text -> de.willuhn.jameica.system.Application.getI18n().tr(text));
  }

  String getLabel(java.util.function.Function<String,String> translate)
  {
    List<String> parts = new ArrayList<String>();
    if ((this.modifierMask & SWT.ALT) != 0) parts.add(translate.apply("ALT"));
    if ((this.modifierMask & SWT.CTRL) != 0) parts.add(translate.apply("CTRL"));
    if ((this.modifierMask & SWT.SHIFT) != 0) parts.add(translate.apply("SHIFT"));
    if ((this.modifierMask & SWT.COMMAND) != 0) parts.add(translate.apply("COMMAND"));
    parts.add(displayKey(this.keyCode,translate));
    return String.join("+",parts);
  }

  String getMenuLabel(String platform)
  {
    if (!"gtk".equals(platform))
      return getLabel();
    return getLabel(key -> {
      switch (key)
      {
        case "ALT": return "Alt";
        case "CTRL": return "Ctrl";
        case "SHIFT": return "Shift";
        case "COMMAND": return "Command";
        case "Shortcut-Taste Links": return "Left";
        case "Shortcut-Taste Rechts": return "Right";
        case "Shortcut-Taste Oben": return "Up";
        case "Shortcut-Taste Unten": return "Down";
        default: return key;
      }
    });
  }

  public boolean matches(Event event)
  {
    return event.type == SWT.KeyDown
        && (event.stateMask & SWT.MODIFIER_MASK) == this.modifierMask
        && (event.keyCode == this.keyCode
            || (Character.isLetter(this.keyCode) && Character.toLowerCase(event.keyCode) == this.keyCode));
  }

  @Override
  public boolean equals(Object other)
  {
    if (this == other)
      return true;
    if (!(other instanceof IconBarShortcut))
      return false;
    IconBarShortcut shortcut = (IconBarShortcut) other;
    return this.modifierMask == shortcut.modifierMask && this.keyCode == shortcut.keyCode;
  }

  @Override
  public int hashCode()
  {
    return 31 * this.modifierMask + this.keyCode;
  }

  @Override
  public String toString()
  {
    return (this.modifier.length() == 0 ? "" : this.modifier + "+") + this.key;
  }

  private static int parseKey(String key)
  {
    if (key == null)
      throw new IllegalArgumentException("Invalid shortcut key: null");

    String normalized = key.toUpperCase(Locale.ROOT);
    if (normalized.matches("F([1-9]|1[0-2])"))
      return SWT.F1 + Integer.parseInt(normalized.substring(1)) - 1;
    if ("ARROW_LEFT".equals(normalized))
      return SWT.ARROW_LEFT;
    if ("ARROW_RIGHT".equals(normalized))
      return SWT.ARROW_RIGHT;
    if ("ARROW_UP".equals(normalized))
      return SWT.ARROW_UP;
    if ("ARROW_DOWN".equals(normalized))
      return SWT.ARROW_DOWN;
    if (normalized.matches("CHAR-[0-9A-F]{4,6}"))
      return Integer.parseInt(normalized.substring(5),16);
    if (key.codePointCount(0,key.length()) == 1)
      return key.codePointAt(0);
    throw new IllegalArgumentException("Invalid shortcut key: " + key);
  }

  private static String formatKey(int keyCode)
  {
    if (isFunctionKey(keyCode))
      return "F" + (keyCode - SWT.F1 + 1);
    if (keyCode == SWT.ARROW_LEFT) return "ARROW_LEFT";
    if (keyCode == SWT.ARROW_RIGHT) return "ARROW_RIGHT";
    if (keyCode == SWT.ARROW_UP) return "ARROW_UP";
    if (keyCode == SWT.ARROW_DOWN) return "ARROW_DOWN";
    if (keyCode <= 127 && Character.isLetterOrDigit(keyCode))
      return String.valueOf((char) Character.toUpperCase(keyCode));
    return String.format(Locale.ROOT,"CHAR-%04X",keyCode);
  }

  private static String displayKey(int keyCode, java.util.function.Function<String,String> translate)
  {
    if (keyCode == SWT.ARROW_LEFT) return translate.apply("Shortcut-Taste Links");
    if (keyCode == SWT.ARROW_RIGHT) return translate.apply("Shortcut-Taste Rechts");
    if (keyCode == SWT.ARROW_UP) return translate.apply("Shortcut-Taste Oben");
    if (keyCode == SWT.ARROW_DOWN) return translate.apply("Shortcut-Taste Unten");
    if (isFunctionKey(keyCode))
      return formatKey(keyCode);
    if (keyCode == '+')
      return "'+'";
    return new String(Character.toChars(keyCode)).toUpperCase(Locale.ROOT);
  }

  private static boolean isPrintable(int codePoint)
  {
    return Character.isValidCodePoint(codePoint)
        && !(codePoint >= Character.MIN_SURROGATE && codePoint <= Character.MAX_SURROGATE)
        && !Character.isISOControl(codePoint)
        && !Character.isWhitespace(codePoint)
        && !Character.isSpaceChar(codePoint);
  }

  private static boolean isNavigationKey(int keyCode)
  {
    return keyCode == SWT.ARROW_LEFT || keyCode == SWT.ARROW_RIGHT || keyCode == SWT.ARROW_UP || keyCode == SWT.ARROW_DOWN;
  }

  private static boolean isFunctionKey(int keyCode)
  {
    return keyCode >= SWT.F1 && keyCode <= SWT.F12;
  }

  private static String normalizeModifier(String modifier)
  {
    if (modifier != null)
      modifier = modifier.replace("Ctrl","CTRL");
    if (!MODIFIERS.contains(modifier))
      throw new IllegalArgumentException("Invalid shortcut modifier: " + modifier);
    return modifier;
  }

  private static int getModifierMask(String modifier)
  {
    modifier = normalizeModifier(modifier);
    return (modifier.contains("ALT") ? SWT.ALT : 0)
        | (modifier.contains("CTRL") ? SWT.CTRL : 0)
        | (modifier.contains("SHIFT") ? SWT.SHIFT : 0)
        | (modifier.contains("COMMAND") ? SWT.COMMAND : 0);
  }

  private static String getModifier(int mask)
  {
    StringBuilder modifier = new StringBuilder();
    if ((mask & SWT.ALT) != 0)
      modifier.append("ALT");
    if ((mask & SWT.CTRL) != 0)
    {
      if (modifier.length() > 0)
        modifier.append('+');
      modifier.append("CTRL");
    }
    if ((mask & SWT.SHIFT) != 0)
    {
      if (modifier.length() > 0)
        modifier.append('+');
      modifier.append("SHIFT");
    }
    if ((mask & SWT.COMMAND) != 0)
    {
      if (modifier.length() > 0)
        modifier.append('+');
      modifier.append("COMMAND");
    }
    String value = modifier.toString();
    if (!MODIFIERS.contains(value) || (mask & ~(SWT.ALT | SWT.CTRL | SWT.SHIFT | SWT.COMMAND)) != 0)
      throw new IllegalArgumentException("Invalid shortcut modifier mask: " + mask);
    return value;
  }
}