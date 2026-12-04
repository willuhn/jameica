package de.willuhn.jameica.gui;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import de.willuhn.jameica.plugin.Manifest;

public class IconBarDefaultsTest
{
  @Test
  public void manifestDefaultsPreserveChangesAndCollisions() throws Exception
  {
    Class<?> application = Class.forName("de.willuhn.jameica.system.Application");
    Field singleton = application.getDeclaredField("app");
    singleton.setAccessible(true);
    Object previous = singleton.get(null);
    Constructor<?> ctor = application.getDeclaredConstructor();
    ctor.setAccessible(true);
    Object instance = ctor.newInstance();
    Class<?> configClass = Class.forName("de.willuhn.jameica.system.Config");
    Constructor<?> configCtor = configClass.getDeclaredConstructor();
    configCtor.setAccessible(true);
    Object config = configCtor.newInstance();
    File dir = Files.createTempDirectory("jameica-shortcut-test").toFile();
    Field configDir = configClass.getDeclaredField("configDir");
    configDir.setAccessible(true);
    configDir.set(config,dir);
    Field configField = application.getDeclaredField("config");
    configField.setAccessible(true);
    configField.set(instance,config);
    Field i18n = application.getDeclaredField("i18n");
    i18n.setAccessible(true);
    i18n.set(instance,new de.willuhn.util.I18N());
    Field manifestField = application.getDeclaredField("manifest");
    manifestField.setAccessible(true);
    Manifest manifest = new Manifest(new java.io.ByteArrayInputStream(Files.readAllBytes(new File("plugin.xml").toPath())));
    manifestField.set(instance,manifest);
    singleton.set(null,instance);
    try
    {
      List<IconBarEntry> entries = IconBarSettings.getEntries();
      Assert.assertEquals(7,entries.size());
      Assert.assertEquals("jameica.menu.bookmarks",entries.get(0).getItemId());
      Assert.assertEquals("jameica.menu.back",entries.get(1).getItemId());
      Assert.assertEquals("jameica.menu.navigation.toggle",entries.get(2).getItemId());
      Assert.assertEquals("jameica.menu.quit",entries.get(3).getItemId());
      Assert.assertEquals("jameica.start",entries.get(4).getItemId());
      Assert.assertEquals("jameica.appointments",entries.get(5).getItemId());
      Assert.assertEquals("jameica.menu.settings",entries.get(6).getItemId());
      Assert.assertEquals(IconBarShortcut.parse("CTRL+E"),find(entries,"jameica.menu.settings").getShortcut());
      Assert.assertTrue(find(entries,"jameica.menu.settings").isVisible());
      Assert.assertEquals(IconBarShortcut.parse("ALT+ARROW_LEFT"),find(entries,"jameica.menu.back").getShortcut());
      Assert.assertFalse(find(entries,"jameica.menu.back").isVisible());
      Assert.assertEquals(IconBarShortcut.parse("CTRL+L"),find(entries,"jameica.menu.bookmarks").getShortcut());
      Assert.assertEquals(IconBarShortcut.parse("ALT+N"),find(entries,"jameica.menu.navigation.toggle").getShortcut());
      Assert.assertEquals(IconBarShortcut.parse("CTRL+Q"),find(entries,"jameica.menu.quit").getShortcut());
      find(entries,"jameica.menu.back").setShortcut(IconBarShortcut.parse("COMMAND+B"));
      entries.remove(find(entries,"jameica.menu.quit"));
      entries.add(0,entries.remove(entries.size()-1));
      IconBarSettings.setEntries(entries);
      entries = IconBarSettings.getEntries();
      Assert.assertEquals(IconBarShortcut.parse("COMMAND+B"),find(entries,"jameica.menu.back").getShortcut());
      Assert.assertNull(find(entries,"jameica.menu.quit"));
      Assert.assertEquals("jameica.menu.settings",entries.get(0).getItemId());

      List<IconBarEntry> legacy = new ArrayList<IconBarEntry>();
      IconBarEntry legacySettings = new IconBarEntry(IconBarEntry.TYPE_MENU,"jameica.menu.settings","Settings",null);
      legacy.add(legacySettings);
      IconBarSettings.setEntries(legacy);
      Field settingsField = IconBarSettings.class.getDeclaredField("SETTINGS");
      settingsField.setAccessible(true);
      de.willuhn.jameica.system.Settings stored = (de.willuhn.jameica.system.Settings) settingsField.get(null);
      stored.setAttribute("shortcuts.defaults.created",false);
      List<IconBarEntry> migrated = IconBarSettings.getEntries();
      Assert.assertNull(find(migrated,"jameica.menu.settings").getShortcut());
      find(migrated,"jameica.menu.settings").setShortcut(null);
      IconBarSettings.setEntries(migrated);
      Assert.assertNull(find(IconBarSettings.getEntries(),"jameica.menu.settings").getShortcut());
      find(migrated,"jameica.menu.settings").setShortcut(IconBarShortcut.parse("CTRL+SHIFT+E"));
      IconBarSettings.setEntries(migrated);
      stored.setAttribute("shortcuts.defaults.created",false);
      Assert.assertEquals(IconBarShortcut.parse("CTRL+SHIFT+E"),find(IconBarSettings.getEntries(),"jameica.menu.settings").getShortcut());

      List<IconBarEntry> existing = new ArrayList<IconBarEntry>();
      IconBarEntry occupied = new IconBarEntry(IconBarEntry.TYPE_NAVIGATION,"other","Other",null);
      occupied.setShortcut(IconBarShortcut.parse("CTRL+L"));
      existing.add(occupied);
      IconBarEntry settings = new IconBarEntry(IconBarEntry.TYPE_MENU,"jameica.menu.settings","Settings",null);
      existing.add(settings);
      IconBarSettings.addShortcutDefaults(existing,manifest.getMenu(),false);
      Assert.assertNull(find(existing,"jameica.menu.bookmarks").getShortcut());
      Assert.assertNull(settings.getShortcut());
      Assert.assertEquals(IconBarShortcut.parse("ALT+ARROW_LEFT"),find(existing,"jameica.menu.back").getShortcut());

      Manifest system = new Manifest(new java.io.ByteArrayInputStream(Files.readAllBytes(new File("plugin.xml").toPath())));
      MenuItem systemMenu = system.getMenu();
      java.util.Set<MenuItem> systemItems = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<MenuItem,Boolean>());
      Menu.rememberSystemItems(systemMenu,systemItems);
      MenuItem parentMenu = (MenuItem) systemMenu.getChildren().next();
      MenuItem original = (MenuItem) parentMenu.getChildren().next();
      Assert.assertTrue(systemItems.contains(original));
      Manifest plugin = new Manifest(new java.io.ByteArrayInputStream(Files.readAllBytes(new File("plugin.xml").toPath())));
      MenuItem extension = (MenuItem) ((MenuItem) plugin.getMenu().getChildren().next()).getChildren().next();
      parentMenu.addChild(extension);
      Assert.assertFalse(systemItems.contains(extension));

      String xml = new String(Files.readAllBytes(new File("plugin.xml").toPath()),"ISO-8859-1");
      Assert.assertTrue(xml.contains("shortcut=\"CTRL+L\""));
      byte[] modified = xml.replace("shortcut=\"CTRL+L\"","shortcut=\"CTRL+SHIFT+L\"").getBytes("ISO-8859-1");
      List<IconBarEntry> changed = new ArrayList<IconBarEntry>();
      IconBarSettings.addShortcutDefaults(changed,new Manifest(new java.io.ByteArrayInputStream(modified)).getMenu(),false);
      Assert.assertEquals(IconBarShortcut.parse("CTRL+SHIFT+L"),find(changed,"jameica.menu.bookmarks").getShortcut());

      Field platformField = application.getDeclaredField("platform");
      platformField.setAccessible(true);
      Object previousPlatform = platformField.get(instance);
      platformField.set(instance,new de.willuhn.jameica.system.PlatformMacOS());
      try
      {
        List<IconBarEntry> mac = new ArrayList<IconBarEntry>();
        IconBarSettings.addShortcutDefaults(mac,manifest.getMenu(),false);
        Assert.assertEquals(IconBarShortcut.parse("COMMAND+ARROW_LEFT"),find(mac,"jameica.menu.back").getShortcut());
        Assert.assertEquals(IconBarShortcut.parse("COMMAND+N"),find(mac,"jameica.menu.navigation.toggle").getShortcut());
        Assert.assertEquals(IconBarShortcut.parse("CTRL+L"),find(mac,"jameica.menu.bookmarks").getShortcut());
        IconBarEntry custom = new IconBarEntry(IconBarEntry.TYPE_MENU,"jameica.menu.back","Back",null);
        custom.setShortcut(IconBarShortcut.parse("ALT+ARROW_LEFT"));
        List<IconBarEntry> saved = new ArrayList<IconBarEntry>();
        saved.add(custom);
        IconBarSettings.addShortcutDefaults(saved,manifest.getMenu(),false);
        Assert.assertEquals(IconBarShortcut.parse("ALT+ARROW_LEFT"),custom.getShortcut());
      }
      finally
      {
        platformField.set(instance,previousPlatform);
      }
    }
    finally
    {
      singleton.set(null,previous);
      File[] files = dir.listFiles();
      if (files != null)
        for (File file:files) Files.delete(file.toPath());
      Files.delete(dir.toPath());
    }
  }

  private static IconBarEntry find(List<IconBarEntry> entries, String id)
  {
    for (IconBarEntry entry:entries)
      if (id.equals(entry.getItemId())) return entry;
    return null;
  }
}