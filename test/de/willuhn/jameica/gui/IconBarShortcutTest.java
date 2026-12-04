package de.willuhn.jameica.gui;

import java.util.Arrays;
import java.util.List;

import org.eclipse.jface.bindings.keys.KeyStroke;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Event;
import org.junit.Assert;
import org.junit.Test;

public class IconBarShortcutTest
{
  private static final List<String> MODIFIERS = Arrays.asList(
      "", "ALT", "CTRL", "ALT+CTRL", "SHIFT", "ALT+SHIFT", "CTRL+SHIFT", "ALT+CTRL+SHIFT");

  @Test
  public void permittedKeys()
  {
    for (String modifier:MODIFIERS)
    {
      List<String> keys = IconBarShortcut.getKeys(modifier);
      boolean printableKeys = modifier.length() > 0 && !"SHIFT".equals(modifier);
      int expectedSize = printableKeys ? 106 : 12;
      if ("ALT".equals(modifier))
        --expectedSize;
      Assert.assertEquals(expectedSize,keys.size());
      for (String key:keys)
      {
        IconBarShortcut shortcut = new IconBarShortcut(modifier,key);
        IconBarShortcut restored = IconBarShortcut.parse(shortcut.toString());
        Assert.assertEquals(shortcut,restored);
        Assert.assertEquals(modifier,restored.getModifier());
        Assert.assertEquals(key,restored.getKey());

        KeyStroke keyStroke = shortcut.getKeyStroke();
        Event event = new Event();
        event.type = SWT.KeyDown;
        event.stateMask = keyStroke.getModifierKeys();
        event.keyCode = keyStroke.getNaturalKey();
        Assert.assertTrue(shortcut.matches(event));
        event.stateMask ^= SWT.SHIFT;
        Assert.assertFalse(shortcut.matches(event));
      }
    }
  }

  @Test
  public void punctuationAndUppercaseLabels()
  {
    for (int codePoint=33;codePoint<=126;++codePoint)
    {
      IconBarShortcut shortcut = IconBarShortcut.fromKeyStroke(
          KeyStroke.getInstance(SWT.CTRL | SWT.SHIFT,codePoint));
      Assert.assertEquals("CTRL+SHIFT",shortcut.getModifier());
      Assert.assertEquals(shortcut,IconBarShortcut.parse(shortcut.toString()));
      String expectedKey = Character.isLetterOrDigit(codePoint)
          ? String.valueOf((char) Character.toUpperCase(codePoint))
          : (codePoint == '+' ? "'+'" : new String(Character.toChars(codePoint)));
      Assert.assertTrue(shortcut.getLabel().endsWith(expectedKey));
    }

    Assert.assertEquals("ALT+STRG+SHIFT+A",
        new IconBarShortcut("ALT+CTRL+SHIFT","a").getLabel());
    Assert.assertEquals("STRG+SHIFT+!",
        new IconBarShortcut("CTRL+SHIFT","!").getLabel());
    Assert.assertEquals("STRG+SHIFT+'+'",
        new IconBarShortcut("CTRL+SHIFT","+").getLabel());
  }

  @Test
  public void invalidCombinations()
  {
    for (String value:Arrays.asList("A","0","SHIFT+A","CTRL+SHIFT+SPACE","CTRL+F13",
        "F0","CTRL+","CTRL+BACKSPACE","ALT+F4","CTRL+CHAR-000A","CTRL+CHAR-0020"))
    {
      try
      {
        IconBarShortcut.parse(value);
        Assert.fail("Accepted " + value);
      }
      catch (IllegalArgumentException expected)
      {
        // Ungueltige oder reservierte Belegungen muessen abgewiesen werden.
      }
    }
  }

  @Test
  public void shortcutEquality()
  {
    IconBarShortcut lowerCase = new IconBarShortcut("ALT","a");
    IconBarShortcut upperCase = new IconBarShortcut("ALT","A");
    Assert.assertEquals(lowerCase,upperCase);
    Assert.assertEquals(lowerCase.hashCode(),upperCase.hashCode());
    Assert.assertFalse(lowerCase.equals(new IconBarShortcut("CTRL","A")));
    Assert.assertFalse(lowerCase.equals(new IconBarShortcut("SHIFT","F1")));
  }

  @Test
  public void labelsAndRemoval() throws Exception
  {
    Assert.assertNull(IconBarShortcut.parse(null));
    Assert.assertNull(IconBarShortcut.parse(""));
    IconBarEntry entry = new IconBarEntry(IconBarEntry.TYPE_MENU,"settings","Settings",null);
    Assert.assertEquals("",entry.getAttribute("shortcut"));
    entry.setShortcut(new IconBarShortcut("ALT+CTRL","a"));
    Assert.assertEquals("ALT+STRG+A",entry.getAttribute("shortcut"));
    Assert.assertEquals("F12",new IconBarShortcut("","F12").getLabel());
    entry.setShortcut(null);
    Assert.assertEquals("",entry.getAttribute("shortcut"));
  }

  @Test(expected = IllegalArgumentException.class)
  public void spacersHaveNoShortcut()
  {
    IconBarEntry.createSpacer().setShortcut(new IconBarShortcut("CTRL","A"));
  }

  @Test
  public void exactEventMatching()
  {
    IconBarShortcut shortcut = new IconBarShortcut("CTRL+SHIFT","A");
    Event event = new Event();
    event.type = SWT.KeyDown;
    event.stateMask = SWT.CTRL | SWT.SHIFT | SWT.CAPS_LOCK;
    event.keyCode = 'A';
    Assert.assertTrue(shortcut.matches(event));
    event.stateMask = SWT.CTRL;
    Assert.assertFalse(shortcut.matches(event));
    event.stateMask = SWT.CTRL | SWT.SHIFT | SWT.COMMAND;
    Assert.assertFalse(shortcut.matches(event));
    event.stateMask = SWT.CTRL | SWT.SHIFT;
    event.type = SWT.KeyUp;
    Assert.assertFalse(shortcut.matches(event));
  }

  @Test
  public void swtFunctionKeys()
  {
    int[] keys = {SWT.F1,SWT.F2,SWT.F3,SWT.F4,SWT.F5,SWT.F6,SWT.F7,SWT.F8,SWT.F9,SWT.F10,SWT.F11,SWT.F12};
    for (int i=0;i<keys.length;++i)
    {
      Event event = new Event();
      event.type = SWT.KeyDown;
      event.keyCode = keys[i];
      Assert.assertTrue(new IconBarShortcut("","F" + (i+1)).matches(event));
      event.stateMask = SWT.SHIFT;
      Assert.assertTrue(new IconBarShortcut("SHIFT","F" + (i+1)).matches(event));
    }
  }
}