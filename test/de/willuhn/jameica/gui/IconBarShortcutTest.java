package de.willuhn.jameica.gui;

import java.util.Arrays;
import java.util.List;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Event;
import org.junit.Assert;
import org.junit.Test;

public class IconBarShortcutTest
{
  @Test
  public void permittedKeys()
  {
    for (String modifier:Arrays.asList("ALT","ALT+CTRL","CTRL",""))
    {
      List<String> keys = IconBarShortcut.getKeys(modifier);
      Assert.assertEquals(modifier.length() == 0 ? 12 : 48,keys.size());
      for (String key:keys)
      {
        Assert.assertTrue(key.matches(modifier.length() == 0 ? "F([1-9]|1[0-2])" : "[A-Z0-9]|F([1-9]|1[0-2])"));
        IconBarShortcut shortcut = new IconBarShortcut(modifier,key);
        IconBarShortcut restored = IconBarShortcut.parse(shortcut.toString());
        Assert.assertEquals(modifier,restored.getModifier());
        Assert.assertEquals(key,restored.getKey());

        Event event = new Event();
        event.type = SWT.KeyDown;
        event.stateMask = modifier.contains("ALT") ? SWT.ALT : 0;
        if (modifier.contains("CTRL"))
          event.stateMask |= SWT.CTRL;
        event.keyCode = key.length() == 1 ? Character.toLowerCase(key.charAt(0))
            : SWT.F1 + Integer.parseInt(key.substring(1)) - 1;
        Assert.assertTrue(shortcut.matches(event));
        event.stateMask |= SWT.SHIFT;
        Assert.assertFalse(shortcut.matches(event));
        event.stateMask &= ~SWT.SHIFT;
        event.keyCode = SWT.ESC;
        Assert.assertFalse(shortcut.matches(event));
      }
    }
  }

  @Test
  public void invalidCombinations()
  {
    for (String value:Arrays.asList("A","0","SHIFT+A","CTRL+SHIFT+A","CTRL+@","ALT+F13","F0","CTRL+","CTRL+SPACE","CTRL+F01","CTRL+\u017f"))
    {
      try
      {
        IconBarShortcut.parse(value);
        Assert.fail("Accepted " + value);
      }
      catch (IllegalArgumentException expected)
      {
        // Ungueltige gespeicherte Belegungen muessen abgewiesen werden.
      }
    }
  }

  @Test
  public void labelsAndRemoval() throws Exception
  {
    Assert.assertNull(IconBarShortcut.parse(null));
    Assert.assertNull(IconBarShortcut.parse(""));
    IconBarEntry entry = new IconBarEntry(IconBarEntry.TYPE_MENU,"settings","Settings",null);
    Assert.assertEquals("",entry.getAttribute("shortcut"));
    entry.setShortcut(new IconBarShortcut("ALT+CTRL","a"));
    Assert.assertEquals("ALT+STRG+a",entry.getAttribute("shortcut"));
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
    IconBarShortcut shortcut = new IconBarShortcut("CTRL","a");
    Event event = new Event();
    event.type = SWT.KeyDown;
    event.stateMask = SWT.CTRL | SWT.CAPS_LOCK;
    event.keyCode = 'A';
    Assert.assertTrue(shortcut.matches(event));
    event.stateMask = SWT.ALT;
    Assert.assertFalse(shortcut.matches(event));
    event.stateMask = SWT.CTRL | SWT.COMMAND;
    Assert.assertFalse(shortcut.matches(event));
    event.stateMask = SWT.CTRL;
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
    }
  }
}
