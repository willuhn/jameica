/**********************************************************************
 *
 * Copyright (c) 2004 Olaf Willuhn
 * All rights reserved.
 * 
 * This software is copyrighted work licensed under the terms of the
 * Jameica License.  Please consult the file "LICENSE" for details. 
 *
 **********************************************************************/

package de.willuhn.jameica.gui.input;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.jface.bindings.keys.KeyStroke;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.DisposeEvent;
import org.eclipse.swt.events.DisposeListener;
import org.eclipse.swt.events.FocusEvent;
import org.eclipse.swt.events.FocusListener;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Text;

import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.util.SWTUtil;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;

/**
 * Eingabefeld zum Festlegen eines Shortcuts.
 */
public class ShortcutInput extends TextInput
{
  private static final String DATAKEY_SHORTCUT_CAPTURE = ShortcutInput.class.getName() + ".capture";
  private static final String DATAKEY_ACCEPTS = ShortcutInput.class.getName() + ".accepts";
  private static final String DATAKEY_LISTENER = ShortcutInput.class.getName() + ".listener";

  private Listener listener = new MyListener();
  private KeyStroke value = null;
  
  /**
   * ct.
   * @param value
   */
  public ShortcutInput(String value)
  {
    this(SWTUtil.getKeyStroke(StringUtils.trimToNull(value)));
  }
  
  /**
   * ct.
   * @param value
   */
  public ShortcutInput(KeyStroke value)
  {
    super("");
    this.setValue(value);
    this.setHint(Application.getI18n().tr("<Hier klicken und Tastekürzel drücken>"));
    this.setName(Application.getI18n().tr("Tastenkürzel"));
  }

  protected boolean allowShortcutWithoutModifier()
  {
    return false;
  }

  protected void onShortcutChanged()
  {
  }

  protected String formatKeyStroke(KeyStroke keyStroke)
  {
    try
    {
      return de.willuhn.jameica.gui.IconBarShortcut.fromKeyStroke(keyStroke).getLabel();
    }
    catch (IllegalArgumentException e)
    {
      // Other uses of ShortcutInput may accept keys not supported by the icon bar.
    }
    String formatted = keyStroke.format();
    int keyCode = keyStroke.getNaturalKey();
    if (!Character.isValidCodePoint(keyCode) || Character.isISOControl(keyCode))
      return formatted;

    String prefix = keyStroke.getModifierKeys() == SWT.NONE ? ""
        : formatted.substring(0,formatted.lastIndexOf('+') + 1);
    if (Character.isLetter(keyCode))
      return prefix + new String(Character.toChars(keyCode)).toUpperCase(java.util.Locale.ROOT);
    if (keyCode == '+')
    {
      if (keyStroke.getModifierKeys() != SWT.NONE && formatted.endsWith("+"))
        prefix = formatted.substring(0,formatted.length() - 1);
      return prefix + "'+'";
    }
    if (!Character.isWhitespace(keyCode) && !Character.isSpaceChar(keyCode))
      return prefix + new String(Character.toChars(keyCode));
    return formatted;
  }

  public static boolean isCapturingShortcut(Display display)
  {
    if (display == null || display.isDisposed())
      return false;
    org.eclipse.swt.widgets.Control focus = display.getFocusControl();
    return focus != null && !focus.isDisposed()
        && Boolean.TRUE.equals(focus.getData(DATAKEY_SHORTCUT_CAPTURE));
  }

  public static boolean acceptsKeyDown(Event event)
  {
    org.eclipse.swt.widgets.Control focus = event.display.getFocusControl();
    if (focus == null || focus.isDisposed())
      return false;
    Object accepts = focus.getData(DATAKEY_ACCEPTS);
    if (accepts instanceof java.util.function.Predicate<?>)
    {
      @SuppressWarnings("unchecked")
      java.util.function.Predicate<Event> predicate = (java.util.function.Predicate<Event>) accepts;
      return predicate.test(event);
    }
    int modifiers = event.stateMask & SWT.MODIFIER_MASK;
    if (event.keyCode == SWT.TAB && (modifiers == SWT.NONE || modifiers == SWT.SHIFT))
      return false;
    if (modifiers == SWT.NONE && (event.keyCode == SWT.CR || event.keyCode == SWT.ESC))
      return false;
    if ((event.stateMask & SWT.MODIFIER_MASK) == SWT.ALT && event.keyCode == SWT.F4)
      return false;
    return true;
  }

  public static boolean captureKeyUp(Event event)
  {
    if (!isCapturingShortcut(event.display) || !acceptsKeyDown(event))
      return false;
    org.eclipse.swt.widgets.Control focus = event.display.getFocusControl();
    Object listener = focus.getData(DATAKEY_LISTENER);
    if (!(listener instanceof Listener))
      return false;
    ((Listener) listener).handleEvent(event);
    return true;
  }

  private static void refreshMenu()
  {
    if (GUI.getMenu() != null)
      GUI.getMenu().refreshShortcuts();
  }
  /**
   * Erlaubt die Shortcut-Eingabe auch auf einem anderen Control.
   * @param control das Control, auf dem die Eingabe erfolgen soll.
   * @param accepts entscheidet, welche Tastendruecke abgefangen werden.
   */
  public void captureOn(org.eclipse.swt.widgets.Control control, java.util.function.Predicate<Event> accepts)
  {
    control.setData(DATAKEY_SHORTCUT_CAPTURE,Boolean.TRUE);
    control.setData(DATAKEY_ACCEPTS,accepts);
    control.setData(DATAKEY_LISTENER,listener);
    control.addListener(SWT.FocusIn,event -> refreshMenu());
    control.addListener(SWT.FocusOut,event -> control.getDisplay().asyncExec(() -> refreshMenu()));
    control.addListener(SWT.KeyDown,event -> {
      if (accepts.test(event))
        event.doit = false;
    });
    control.addListener(SWT.KeyUp,event -> {
      if (accepts.test(event))
      {
        event.doit = false;
        listener.handleEvent(event);
      }
    });
  }
  /**
   * @see de.willuhn.jameica.gui.input.TextInput#getValue()
   * Liefert ein Objekt vom Typ {@link KeyStroke}.
   */
  @Override
  public Object getValue()
  {
    return this.value;
  }
  
  /**
   * @see de.willuhn.jameica.gui.input.TextInput#setValue(java.lang.Object)
   */
  @Override
  public void setValue(Object value)
  {
    // Direkt als KeyStroke uebergeben
    if (value instanceof KeyStroke)
    {
      this.value = (KeyStroke) value;
      super.setValue(formatKeyStroke(this.value));
      return;
    }

    // String uebergeben
    String s = value != null ? StringUtils.trimToNull(value.toString()) : null;
    
    // String leer
    if (s == null)
    {
      this.value = null;
      super.setValue(null);
      return;
    }

    // String enthaelt Shortcut
    this.value = SWTUtil.getKeyStroke(s);
    super.setValue(this.value != null ? formatKeyStroke(this.value) : null);
  }

  /**
   * @see de.willuhn.jameica.gui.input.TextInput#getTextWidget()
   */
  @Override
  protected Text getTextWidget()
  {
    if (this.text != null)
      return this.text;
    
    final Text text = super.getTextWidget();

    final Display display = GUI.getDisplay();
    text.setData(DATAKEY_SHORTCUT_CAPTURE,Boolean.TRUE);
    text.setData(DATAKEY_LISTENER,listener);
    
    // Wir haengen einen Display-Filter an, der nur dann aktiv ist, wenn das Widget den Fokus hat
    text.addFocusListener(new FocusListener() {
      public void focusLost(FocusEvent e)
      {
        display.removeFilter(SWT.KeyUp,listener);
        display.asyncExec(() -> refreshMenu());
      }
      
      public void focusGained(FocusEvent e)
      {
        display.addFilter(SWT.KeyUp,listener);
        refreshMenu();
      }
    });
    
    text.addDisposeListener(new DisposeListener() {
      public void widgetDisposed(DisposeEvent e)
      {
        display.removeFilter(SWT.KeyUp,listener);
      }
    });
    
    return text;
  }
  
  /**
   * Der Listener, welcher die Texteingabe captured.
   */
  private class MyListener implements Listener
  {
    /**
     * @see org.eclipse.swt.widgets.Listener#handleEvent(org.eclipse.swt.widgets.Event)
     */
    public void handleEvent(Event event)
    {
      if (text == null || text.isDisposed() || !acceptsKeyDown(event))
        return;
      
      // Wenn der Keycode ebenfalls ein Modifier-Key ist, ignorieren wir es.
      // Wenn man das eigentliche Zeichen loslaesst und noch STRG gedrueckt hat,
      // kommt u.U. noch ein "CTRL+CTRL" als vermeintliches Tastenkuerzel hinterher.
      
      int i = event.keyCode;
      if (i == SWT.ALT || i == SWT.CTRL || i == SWT.SHIFT || i == SWT.COMMAND)
        return;
      
      // Ohne Modifier-Key erlauben nicht
      if (event.stateMask == SWT.NONE
          && (!allowShortcutWithoutModifier() || event.keyCode == SWT.BS || event.keyCode == SWT.DEL))
      {
        setValue(null);
        onShortcutChanged();
        return;
      }
      
      try
      {
        KeyStroke ks = KeyStroke.getInstance(event.stateMask,event.keyCode);
        if (ks.isComplete())
        {
          setValue(ks);
          onShortcutChanged();
        }
      }
      catch (Exception e)
      {
        Logger.error("invalid shortcut",e);
      }
    }
  }

}

