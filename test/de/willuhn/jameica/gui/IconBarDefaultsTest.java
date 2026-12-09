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
      Assert.assertNotNull(find(entries,"jameica.menu.bookmarks"));
      Assert.assertNotNull(find(entries,"jameica.menu.back"));
      Assert.assertNotNull(find(entries,"jameica.menu.navigation.toggle"));
      Assert.assertNotNull(find(entries,"jameica.menu.quit"));
      Assert.assertNotNull(find(entries,"jameica.start"));
      Assert.assertNotNull(find(entries,"jameica.appointments"));
      Assert.assertNotNull(find(entries,"jameica.menu.settings"));
      Assert.assertEquals(IconBarShortcut.parse("CTRL+E"),find(entries,"jameica.menu.settings").getShortcut());
      Assert.assertFalse(find(entries,"jameica.menu.settings").isVisible());
      Assert.assertEquals(IconBarShortcut.parse("ALT+ARROW_LEFT"),find(entries,"jameica.menu.back").getShortcut());
      Assert.assertFalse(find(entries,"jameica.menu.back").isVisible());
      Assert.assertEquals(IconBarShortcut.parse("CTRL+L"),find(entries,"jameica.menu.bookmarks").getShortcut());
      Assert.assertEquals(IconBarShortcut.parse("ALT+N"),find(entries,"jameica.menu.navigation.toggle").getShortcut());
      Assert.assertEquals(IconBarShortcut.parse("CTRL+Q"),find(entries,"jameica.menu.quit").getShortcut());
      List<IconBarEntry> candidates = new ArrayList<IconBarEntry>();
      candidates.add(new IconBarEntry(IconBarEntry.TYPE_MENU,"jameica.menu.back","Back",null));
      candidates.add(new IconBarEntry(IconBarEntry.TYPE_NAVIGATION,"new.target","New target",null));
      candidates.add(new IconBarEntry(IconBarEntry.TYPE_NAVIGATION,"new.target","Duplicate",null));
      candidates.add(new IconBarEntry(IconBarEntry.TYPE_NAVIGATION,"jameica.menu.back","Different type",null));
      List<IconBarEntry> available = IconBarSettings.filterAvailable(candidates);
      Assert.assertEquals(2,available.size());
      Assert.assertEquals("new.target",available.get(0).getItemId());
      Assert.assertEquals(IconBarEntry.TYPE_NAVIGATION,available.get(1).getType());
      find(entries,"jameica.menu.back").setShortcut(IconBarShortcut.parse("COMMAND+B"));
      entries.remove(find(entries,"jameica.menu.quit"));
      entries.add(0,entries.remove(entries.size()-1));
      IconBarSettings.setEntries(entries);
      entries = IconBarSettings.getEntries();
      Assert.assertEquals(IconBarShortcut.parse("COMMAND+B"),find(entries,"jameica.menu.back").getShortcut());
      Assert.assertNull(find(entries,"jameica.menu.quit"));

      List<IconBarEntry> legacy = new ArrayList<IconBarEntry>();
      IconBarEntry legacySettings = new IconBarEntry(IconBarEntry.TYPE_MENU,"jameica.menu.settings","Settings",null);
      legacy.add(legacySettings);
      IconBarSettings.setEntries(legacy);
      Field settingsField = IconBarSettings.class.getDeclaredField("SETTINGS");
      settingsField.setAccessible(true);
      de.willuhn.jameica.system.Settings stored = (de.willuhn.jameica.system.Settings) settingsField.get(null);
      legacySettings.setShortcut(IconBarShortcut.parse("CTRL+E"));
      IconBarSettings.setEntries(legacy);
      Assert.assertEquals("CTRL+E",stored.getString("entry.0.shortcut",null));
      stored.setAttribute("entry.0.shortcut","Ctrl+E");
      Assert.assertEquals(IconBarShortcut.parse("CTRL+E"),find(IconBarSettings.getEntries(),"jameica.menu.settings").getShortcut());
      legacySettings.setShortcut(null);
      IconBarSettings.setEntries(legacy);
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

      String pluginXml = xml.replace("jameica.menu.quit","hibiscus.menu.transfer.sepaueb")
          .replace("shortcut=\"CTRL+Q\"","shortcut=\"ALT+U\"")
          .replace("jameica.menu.","testplugin.menu.")
          .replace("shortcut=\"ALT+N\"","shortcut=\"ALT+F4\"");
      Manifest pluginDefaults = new Manifest(new java.io.ByteArrayInputStream(pluginXml.getBytes("ISO-8859-1")));
      List<MenuItem> pluginItems = new ArrayList<MenuItem>();
      collectShortcutItems(pluginDefaults.getMenu(),pluginItems);
      Assert.assertEquals(5,pluginItems.size());
      List<IconBarEntry> savedPluginEntries = new ArrayList<IconBarEntry>();
      IconBarEntry occupiedPluginShortcut = new IconBarEntry(IconBarEntry.TYPE_NAVIGATION,"occupied","Occupied",null);
      occupiedPluginShortcut.setShortcut(IconBarShortcut.parse("CTRL+L"));
      savedPluginEntries.add(occupiedPluginShortcut);
      IconBarEntry clearedPluginShortcut = new IconBarEntry(IconBarEntry.TYPE_MENU,"testplugin.menu.back","Back",null);
      savedPluginEntries.add(clearedPluginShortcut);
      IconBarEntry customPluginShortcut = new IconBarEntry(IconBarEntry.TYPE_MENU,"testplugin.menu.settings","Settings",null);
      customPluginShortcut.setShortcut(IconBarShortcut.parse("CTRL+SHIFT+E"));
      savedPluginEntries.add(customPluginShortcut);
      IconBarSettings.setEntries(savedPluginEntries);
      IconBarSettings.addPluginShortcutDefaults(pluginItems);
      List<IconBarEntry> imported = IconBarSettings.getEntries();
      Assert.assertEquals(5,imported.size());
      Assert.assertNull(find(imported,"testplugin.menu.back").getShortcut());
      Assert.assertEquals(IconBarShortcut.parse("CTRL+SHIFT+E"),find(imported,"testplugin.menu.settings").getShortcut());
      Assert.assertNull(find(imported,"testplugin.menu.bookmarks").getShortcut());
      Assert.assertFalse(find(imported,"testplugin.menu.bookmarks").isVisible());
      Assert.assertEquals(IconBarShortcut.parse("ALT+U"),find(imported,"hibiscus.menu.transfer.sepaueb").getShortcut());
      Assert.assertFalse(find(imported,"hibiscus.menu.transfer.sepaueb").isVisible());
      Assert.assertNull(find(imported,"testplugin.menu.navigation.toggle"));
      imported.remove(find(imported,"hibiscus.menu.transfer.sepaueb"));
      IconBarSettings.setEntries(imported);
      IconBarSettings.addPluginShortcutDefaults(pluginItems);
      Assert.assertNull(find(IconBarSettings.getEntries(),"hibiscus.menu.transfer.sepaueb"));
      Assert.assertEquals(4,IconBarSettings.getEntries().size());

      String laterPluginXml = xml.replace("jameica.menu.","laterplugin.menu.");
      Manifest laterPlugin = new Manifest(new java.io.ByteArrayInputStream(laterPluginXml.getBytes("ISO-8859-1")));
      List<MenuItem> laterItems = new ArrayList<MenuItem>();
      collectShortcutItems(laterPlugin.getMenu(),laterItems);
      IconBarSettings.addPluginShortcutDefaults(laterItems);
      List<IconBarEntry> withLaterPlugin = IconBarSettings.getEntries();
      Assert.assertEquals(9,withLaterPlugin.size());
      Assert.assertEquals(IconBarShortcut.parse("ALT+ARROW_LEFT"),find(withLaterPlugin,"laterplugin.menu.back").getShortcut());
      Assert.assertFalse(find(withLaterPlugin,"laterplugin.menu.back").isVisible());
      Assert.assertNull(find(withLaterPlugin,"hibiscus.menu.transfer.sepaueb"));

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

  private static void collectShortcutItems(MenuItem item, List<MenuItem> result) throws Exception
  {
    if (item.getShortcut() != null)
      result.add(item);
    de.willuhn.datasource.GenericIterator children = item.getChildren();
    if (children != null)
      while (children.hasNext())
        collectShortcutItems((MenuItem) children.next(),result);
  }

  private static IconBarEntry find(List<IconBarEntry> entries, String id)
  {
    for (IconBarEntry entry:entries)
      if (id.equals(entry.getItemId())) return entry;
    return null;
  }
}