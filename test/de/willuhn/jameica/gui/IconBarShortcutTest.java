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
  private static Object previousApplication;

  @org.junit.BeforeClass
  public static void initializeTranslations() throws Exception
  {
    Class<?> application = Class.forName("de.willuhn.jameica.system.Application");
    java.lang.reflect.Field singleton = application.getDeclaredField("app");
    singleton.setAccessible(true);
    previousApplication = singleton.get(null);
    if (previousApplication == null)
    {
      java.lang.reflect.Constructor<?> constructor = application.getDeclaredConstructor();
      constructor.setAccessible(true);
      Object instance = constructor.newInstance();
      java.lang.reflect.Field i18n = application.getDeclaredField("i18n");
      i18n.setAccessible(true);
      i18n.set(instance,new de.willuhn.util.I18N("lang/system_messages",java.util.Locale.GERMANY,IconBarShortcutTest.class.getClassLoader()));
      singleton.set(null,instance);
    }
  }

  @org.junit.AfterClass
  public static void restoreApplication() throws Exception
  {
    java.lang.reflect.Field singleton = Class.forName("de.willuhn.jameica.system.Application").getDeclaredField("app");
    singleton.setAccessible(true);
    singleton.set(null,previousApplication);
  }

  private static final List<String> MODIFIERS = Arrays.asList(
      "", "ALT", "CTRL", "ALT+CTRL", "SHIFT", "ALT+SHIFT", "CTRL+SHIFT", "ALT+CTRL+SHIFT",
      "COMMAND", "ALT+COMMAND", "CTRL+COMMAND", "ALT+CTRL+COMMAND",
      "SHIFT+COMMAND", "ALT+SHIFT+COMMAND", "CTRL+SHIFT+COMMAND", "ALT+CTRL+SHIFT+COMMAND");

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

    IconBarShortcut ctrl = IconBarShortcut.parse("Ctrl+L");
    Assert.assertEquals("CTRL+L",ctrl.toString());
    Assert.assertEquals(ctrl,IconBarShortcut.parse("Ctrl+L"));
    Assert.assertEquals("CTRL+L",IconBarShortcut.parse("Ctrl+L").toString());
    Assert.assertEquals("Ctrl+L",ctrl.getMenuLabel("gtk"));
    Assert.assertEquals("Strg+L",ctrl.getMenuLabel("win32"));
    Assert.assertEquals("Alt+Left",IconBarShortcut.parse("ALT+ARROW_LEFT").getMenuLabel("gtk"));
    Assert.assertEquals("CTRL+L",ctrl.getLabel(key -> key));
    de.willuhn.util.I18N english = new de.willuhn.util.I18N("lang/system_messages",java.util.Locale.ENGLISH,IconBarShortcutTest.class.getClassLoader());
    Assert.assertEquals("Strg+L",ctrl.getLabel());
    Assert.assertEquals("Ctrl+L",ctrl.getLabel(key -> english.tr(key)));

    IconBarShortcut allModifiers = IconBarShortcut.parse("ALT+CTRL+SHIFT+COMMAND+A");
    Assert.assertEquals("ALT+CTRL+SHIFT+COMMAND+A",allModifiers.toString());
    Assert.assertEquals("ALT+CTRL+SHIFT+COMMAND+A",allModifiers.getLabel(key -> key));
    Assert.assertEquals("Alt+Strg+Shift+Command+A",allModifiers.getLabel());
    Assert.assertEquals("Alt+Ctrl+Shift+Command+A",allModifiers.getLabel(key -> english.tr(key)));

    Assert.assertEquals("Alt+Strg+Shift+A",
        new IconBarShortcut("ALT+CTRL+SHIFT","a").getLabel());
    Assert.assertEquals("Strg+Shift+!",
        new IconBarShortcut("CTRL+SHIFT","!").getLabel());
    Assert.assertEquals("Strg+Shift+'+'",
        new IconBarShortcut("CTRL+SHIFT","+").getLabel());
  }

  @Test
  public void invalidCombinations()
  {
    for (String value:Arrays.asList("A","0","SHIFT+A","CTRL+SHIFT+SPACE","Ctrl+F13",
        "F0","Ctrl+","Ctrl+BACKSPACE","ALT+F4","Ctrl+CHAR-000A","Ctrl+CHAR-0020"))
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
    Assert.assertEquals("Alt+Strg+A",entry.getAttribute("shortcut"));
    Assert.assertEquals("F12",new IconBarShortcut("","F12").getLabel());
    entry.setShortcut(null);
    Assert.assertEquals("",entry.getAttribute("shortcut"));
  }

  @Test
  public void shortcutRemainsOnHiddenEntry() throws Exception
  {
    IconBarEntry entry = new IconBarEntry(IconBarEntry.TYPE_MENU,"settings","Settings",null);
    IconBarShortcut shortcut = new IconBarShortcut("CTRL","A");
    entry.setShortcut(shortcut);
    Assert.assertTrue(entry.isVisible());
    entry.setVisible(false);
    Assert.assertFalse(entry.isVisible());
    Assert.assertEquals(shortcut,entry.getShortcut());
    entry.setVisible(true);
    Assert.assertEquals(shortcut,entry.getShortcut());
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
  public void commandModifiers()
  {
    IconBarShortcut shortcut = IconBarShortcut.fromKeyStroke(KeyStroke.getInstance(SWT.CTRL | SWT.SHIFT | SWT.COMMAND,'a'));
    Assert.assertEquals("CTRL+SHIFT+COMMAND+A",shortcut.toString());
    Assert.assertEquals("Strg+Shift+Command+A",shortcut.getLabel());
    Assert.assertEquals(shortcut,IconBarShortcut.parse(shortcut.toString()));
    Event event = new Event();
    event.type = SWT.KeyDown;
    event.keyCode = 'a';
    event.stateMask = SWT.CTRL | SWT.SHIFT | SWT.COMMAND;
    Assert.assertTrue(shortcut.matches(event));
    event.stateMask = SWT.CTRL | SWT.SHIFT;
    Assert.assertFalse(shortcut.matches(event));
    Assert.assertEquals("Command+Links",IconBarShortcut.parse("COMMAND+ARROW_LEFT").getLabel());
  }

  @Test
  public void modifiedArrowShortcuts()
  {
    IconBarShortcut shortcut = IconBarShortcut.parse("ALT+ARROW_LEFT");
    Assert.assertEquals("Alt+Links",shortcut.getLabel());
    de.willuhn.util.I18N english = new de.willuhn.util.I18N("lang/system_messages",java.util.Locale.ENGLISH,IconBarShortcutTest.class.getClassLoader());
    Assert.assertEquals("Alt+Left",shortcut.getLabel(key -> english.tr(key)));
    Assert.assertEquals("Leave view?",english.tr("Ansicht verlassen?"));
    Assert.assertEquals("Continue editing",english.tr("Weiter bearbeiten"));
    Assert.assertEquals("There are unsaved changes.\nWould you like to save them before leaving the view?",
        english.tr("Es gibt ungespeicherte Änderungen.\nMöchten Sie diese speichern, bevor Sie die Ansicht verlassen?"));
    Assert.assertEquals("Visible",english.tr("Sichtbar"));
    Assert.assertEquals("Hide entry",english.tr("Eintrag ausblenden"));
    Assert.assertEquals("Show entry",english.tr("Eintrag einblenden"));
    Assert.assertEquals("Clear shortcut",english.tr("Shortcut löschen"));
    Assert.assertEquals("This shortcut is not supported.",english.tr("Dieser Shortcut wird nicht unterstützt."));
    Assert.assertEquals("Could not check for shortcut conflicts.",english.tr("Shortcuts konnten nicht auf Kollisionen geprüft werden."));
    Assert.assertEquals("Ctrl+Shift+Left",IconBarShortcut.parse("CTRL+SHIFT+ARROW_LEFT").getLabel(key -> english.tr(key)));
    Assert.assertEquals("Alt+Rechts",IconBarShortcut.parse("ALT+ARROW_RIGHT").getLabel());
    Assert.assertEquals("Alt+Oben",IconBarShortcut.parse("ALT+ARROW_UP").getLabel());
    Assert.assertEquals("Alt+Unten",IconBarShortcut.parse("ALT+ARROW_DOWN").getLabel());
    Assert.assertEquals(shortcut,IconBarShortcut.fromKeyStroke(shortcut.getKeyStroke()));
    Event event = new Event();
    event.type = SWT.KeyDown;
    event.stateMask = SWT.ALT;
    event.keyCode = SWT.ARROW_LEFT;
    Assert.assertTrue(shortcut.matches(event));
    event.keyCode = SWT.ARROW_RIGHT;
    Assert.assertFalse(shortcut.matches(event));
    try
    {
      IconBarShortcut.parse("ARROW_LEFT");
      Assert.fail("Unmodified navigation must remain available");
    }
    catch (IllegalArgumentException expected)
    {
    }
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