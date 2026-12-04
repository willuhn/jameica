package de.willuhn.jameica.gui;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Set;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.junit.Assert;
import org.junit.Test;

import de.willuhn.jameica.gui.input.ShortcutInput;

public class IconBarEventTest
{
  @Test
  public void captureSuppressesKeyDownButKeepsTabTraversal() throws Exception
  {
    Class<?> application = Class.forName("de.willuhn.jameica.system.Application");
    Field singleton = application.getDeclaredField("app");
    singleton.setAccessible(true);
    Object previous = singleton.get(null);
    if (previous == null)
    {
      java.lang.reflect.Constructor<?> constructor = application.getDeclaredConstructor();
      constructor.setAccessible(true);
      Object instance = constructor.newInstance();
      Field i18n = application.getDeclaredField("i18n");
      i18n.setAccessible(true);
      i18n.set(instance,new de.willuhn.util.I18N());
      singleton.set(null,instance);
    }
    Display display = new Display();
    Shell shell = new Shell(display);
    try
    {
      Text text = new Text(shell,SWT.NONE);
      text.setData(ShortcutInput.class.getName() + ".capture",Boolean.TRUE);
      shell.open();
      text.setFocus();
      while (display.readAndDispatch()) {}
      Assert.assertSame(text,display.getFocusControl());
      ShortcutInput input = new ShortcutInput((org.eclipse.jface.bindings.keys.KeyStroke) null);
      Field inputText = de.willuhn.jameica.gui.input.TextInput.class.getDeclaredField("text");
      inputText.setAccessible(true);
      inputText.set(input,text);
      Field inputListener = ShortcutInput.class.getDeclaredField("listener");
      inputListener.setAccessible(true);
      Listener capture = (Listener) inputListener.get(input);
      Event commandKey = new Event();
      commandKey.display = display;
      commandKey.type = SWT.KeyUp;
      commandKey.keyCode = 'a';
      commandKey.stateMask = SWT.COMMAND | SWT.SHIFT;
      capture.handleEvent(commandKey);
      Assert.assertEquals(IconBarShortcut.parse("SHIFT+COMMAND+A"),IconBarShortcut.fromKeyStroke((org.eclipse.jface.bindings.keys.KeyStroke) input.getValue()));
      commandKey.keyCode = SWT.COMMAND;
      commandKey.stateMask = SWT.NONE;
      capture.handleEvent(commandKey);
      Assert.assertEquals(IconBarShortcut.parse("SHIFT+COMMAND+A"),IconBarShortcut.fromKeyStroke((org.eclipse.jface.bindings.keys.KeyStroke) input.getValue()));
      IconBar iconBar = new IconBar();
      Method handler = IconBar.class.getDeclaredMethod("handleShortcut",Event.class);
      handler.setAccessible(true);
      Event shortcut = new Event();
      shortcut.display = display;
      shortcut.type = SWT.KeyDown;
      shortcut.keyCode = 'n';
      shortcut.stateMask = SWT.CTRL;
      int[] downstream = {0,0};
      display.addFilter(SWT.KeyDown,event -> {
        try { handler.invoke(iconBar,event); }
        catch (ReflectiveOperationException e) { throw new AssertionError(e); }
      });
      display.addFilter(SWT.KeyDown,event -> downstream[0]++);
      text.addListener(SWT.KeyUp,event -> downstream[1]++);
      text.notifyListeners(SWT.KeyDown,shortcut);
      Assert.assertEquals(SWT.None,shortcut.type);
      Assert.assertFalse(shortcut.doit);
      Assert.assertEquals(0,downstream[0]);
      Event release = new Event();
      release.keyCode = 'n';
      release.stateMask = SWT.CTRL;
      text.notifyListeners(SWT.KeyUp,release);
      Assert.assertEquals(1,downstream[1]);
      int[] captured = {0};
      text.setData(ShortcutInput.class.getName() + ".listener",(Listener) event -> captured[0]++);
      Field releaseField = IconBar.class.getDeclaredField("shortcutReleaseListener");
      releaseField.setAccessible(true);
      display.addFilter(SWT.KeyUp,(Listener) releaseField.get(iconBar));
      Event capturedRelease = new Event();
      capturedRelease.keyCode = 'n';
      capturedRelease.stateMask = SWT.CTRL;
      text.notifyListeners(SWT.KeyUp,capturedRelease);
      Assert.assertEquals(1,captured[0]);
      Assert.assertEquals(1,downstream[1]);
      Event tab = new Event();
      tab.display = display;
      tab.type = SWT.KeyDown;
      tab.keyCode = SWT.TAB;
      tab.stateMask = SWT.SHIFT;
      handler.invoke(iconBar,tab);
      Assert.assertEquals(SWT.KeyDown,tab.type);
    }
    finally
    {
      shell.dispose();
      display.dispose();
      singleton.set(null,previous);
    }
  }

  @Test
  public void modalShellDoesNotRunGlobalShortcut() throws Exception
  {
    Display display = new Display();
    Shell main = new Shell(display);
    Shell dialog = new Shell(main,SWT.DIALOG_TRIM | SWT.APPLICATION_MODAL);
    try
    {
      IconBar iconBar = new IconBar();
      Field container = IconBar.class.getDeclaredField("container");
      container.setAccessible(true);
      container.set(iconBar,new org.eclipse.swt.widgets.Composite(main,SWT.NONE));
      Method modal = IconBar.class.getDeclaredMethod("isModalContext",Display.class);
      modal.setAccessible(true);
      main.open();
      while (display.readAndDispatch()) {}
      Assert.assertEquals(Boolean.FALSE,modal.invoke(iconBar,display));
      dialog.open();
      dialog.forceActive();
      while (display.readAndDispatch()) {}
      Assert.assertSame(dialog,display.getActiveShell());
      Assert.assertEquals(Boolean.TRUE,modal.invoke(iconBar,display));
      IconBarEntry entry = new IconBarEntry(IconBarEntry.TYPE_MENU,"jameica.menu.quit","Quit",null);
      entry.setShortcut(IconBarShortcut.parse("CTRL+Q"));
      Field entries = IconBar.class.getDeclaredField("shortcutEntries");
      entries.setAccessible(true);
      entries.set(iconBar,java.util.Collections.singletonList(entry));
      Method handler = IconBar.class.getDeclaredMethod("handleShortcut",Event.class);
      handler.setAccessible(true);
      Event shortcut = new Event();
      shortcut.display = display;
      shortcut.type = SWT.KeyDown;
      shortcut.keyCode = 'q';
      shortcut.stateMask = SWT.CTRL;
      shortcut.doit = true;
      handler.invoke(iconBar,shortcut);
      Assert.assertEquals(SWT.KeyDown,shortcut.type);
      Assert.assertTrue(shortcut.doit);
      dialog.close();
      main.forceActive();
      while (display.readAndDispatch()) {}
      Assert.assertEquals(Boolean.FALSE,modal.invoke(iconBar,display));
    }
    finally
    {
      if (!dialog.isDisposed()) dialog.dispose();
      main.dispose();
      display.dispose();
    }
  }

  @Test
  public void consumedKeyReleaseDoesNotReachOtherListeners() throws Exception
  {
    IconBar iconBar = new IconBar();
    Field keys = IconBar.class.getDeclaredField("consumedKeys");
    keys.setAccessible(true);
    @SuppressWarnings("unchecked")
    Set<Integer> consumed = (Set<Integer>) keys.get(iconBar);
    consumed.add(Integer.valueOf('n'));
    Field field = IconBar.class.getDeclaredField("shortcutReleaseListener");
    field.setAccessible(true);
    Listener listener = (Listener) field.get(iconBar);
    Event event = new Event();
    event.type = SWT.KeyUp;
    event.keyCode = 'n';
    listener.handleEvent(event);
    Assert.assertEquals(SWT.None,event.type);
    Assert.assertTrue(consumed.isEmpty());
  }
}
