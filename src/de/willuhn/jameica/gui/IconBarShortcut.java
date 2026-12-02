package de.willuhn.jameica.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Event;

/**
 * Eine globale Tastenkombination fuer einen Symbolleisten-Eintrag.
 */
public final class IconBarShortcut
{
  private final String modifier;
  private final String key;
  private final int modifierMask;
  private final int keyCode;

  public IconBarShortcut(String modifier, String key)
  {
    if (!Arrays.asList("ALT","ALT+CTRL","CTRL","").contains(modifier))
      throw new IllegalArgumentException("Invalid shortcut modifier: " + modifier);
    if (key == null || !key.matches("[A-Za-z0-9]|[Ff]([1-9]|1[0-2])")
        || !getKeys(modifier).contains(key.toUpperCase(Locale.ROOT)))
      throw new IllegalArgumentException("Invalid shortcut key: " + key);

    this.modifier = modifier;
    this.key = key.toUpperCase(Locale.ROOT);
    this.modifierMask = ("ALT".equals(modifier) ? SWT.ALT :
                        "ALT+CTRL".equals(modifier) ? SWT.ALT | SWT.CTRL :
                        "CTRL".equals(modifier) ? SWT.CTRL : 0);
    this.keyCode = this.key.startsWith("F") && this.key.length() > 1
        ? SWT.F1 + Integer.parseInt(this.key.substring(1)) - 1
        : Character.toLowerCase(this.key.charAt(0));
  }

  public static IconBarShortcut parse(String value)
  {
    if (value == null || value.trim().length() == 0)
      return null;
    int separator = value.lastIndexOf('+');
    return new IconBarShortcut(separator < 0 ? "" : value.substring(0,separator),
        value.substring(separator + 1));
  }

  public static List<String> getKeys(String modifier)
  {
    List<String> keys = new ArrayList<String>();
    if (!"".equals(modifier))
    {
      for (char c='A';c<='Z';++c)
        keys.add(String.valueOf(c));
      for (char c='0';c<='9';++c)
        keys.add(String.valueOf(c));
    }
    for (int i=1;i<=12;++i)
      keys.add("F" + i);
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

  public String getLabel()
  {
    String prefix = this.modifier.replace("CTRL","STRG");
    return (prefix.length() == 0 ? "" : prefix + "+")
        + (this.key.length() == 1 ? this.key.toLowerCase(Locale.ROOT) : this.key);
  }

  public boolean matches(Event event)
  {
    return event.type == SWT.KeyDown
        && (event.stateMask & SWT.MODIFIER_MASK) == this.modifierMask
        && (event.keyCode == this.keyCode
            || (this.key.length() == 1 && event.keyCode == this.key.charAt(0)));
  }

  @Override
  public String toString()
  {
    return (this.modifier.length() == 0 ? "" : this.modifier + "+") + this.key;
  }
}
