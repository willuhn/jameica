/**********************************************************************
 *
 * Copyright (c) 2004 Olaf Willuhn
 * All rights reserved.
 * 
 * This software is copyrighted work licensed under the terms of the
 * Jameica License.  Please consult the file "LICENSE" for details. 
 *
 **********************************************************************/
package de.willuhn.jameica.gui.style;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;

import de.willuhn.jameica.gui.util.Font;

/**
 * Default-Implementierung der Style-Factory.
 */
public class StyleFactoryDefaultImpl implements StyleFactory
{

  private static org.eclipse.swt.graphics.Color lightBg = null;
  private static org.eclipse.swt.graphics.Color lightFg = null;

  private static org.eclipse.swt.graphics.Color getLightBg()
  {
    if (lightBg == null || lightBg.isDisposed())
      lightBg = new org.eclipse.swt.graphics.Color(de.willuhn.jameica.gui.GUI.getDisplay(), new org.eclipse.swt.graphics.RGB(255, 255, 255));
    return lightBg;
  }

  private static org.eclipse.swt.graphics.Color getLightFg()
  {
    if (lightFg == null || lightFg.isDisposed())
      lightFg = new org.eclipse.swt.graphics.Color(de.willuhn.jameica.gui.GUI.getDisplay(), new org.eclipse.swt.graphics.RGB(0, 0, 0));
    return lightFg;
  }

  /**
   * @see de.willuhn.jameica.gui.style.StyleFactory#createButton(org.eclipse.swt.widgets.Composite)
   */
  public Button createButton(Composite parent)
  {
    Button button = new Button(parent,SWT.PUSH);
    button.setFont(Font.DEFAULT.getSWTFont());
    // Immer explizit einfärben: Im Dark Mode Theme-Farben, im
    // Light Mode explizit weiss/schwarz - sonst haben neu erzeugte
    // Buttons (zB nach Navigation zurueck) eine graue native Kante.
    if (de.willuhn.jameica.gui.util.ThemeManager.isDarkMode())
    {
      button.setBackground(de.willuhn.jameica.gui.util.Color.BACKGROUND.getSWTColor());
      button.setForeground(de.willuhn.jameica.gui.util.Color.FOREGROUND.getSWTColor());
    }
    else
    {
      button.setBackground(getLightBg());
      button.setForeground(getLightFg());
    }
    return button;
  }
  
  /**
   * @see de.willuhn.jameica.gui.style.StyleFactory#createCheckbox(org.eclipse.swt.widgets.Composite)
   */
  public Button createCheckbox(Composite parent)
  {
    Button check = new Button(parent,SWT.CHECK);
    check.setFont(Font.DEFAULT.getSWTFont());
    if (de.willuhn.jameica.gui.util.ThemeManager.isDarkMode())
    {
      check.setBackground(de.willuhn.jameica.gui.util.Color.BACKGROUND.getSWTColor());
      check.setForeground(de.willuhn.jameica.gui.util.Color.FOREGROUND.getSWTColor());
    }
    else
    {
      check.setBackground(getLightBg());
      check.setForeground(getLightFg());
    }
    return check;
  }

  /**
   * @see de.willuhn.jameica.gui.style.StyleFactory#createText(org.eclipse.swt.widgets.Composite)
   */
  public Text createText(Composite parent)
  {
    Text text = new Text(parent,SWT.BORDER | SWT.SINGLE);
    text.setFont(Font.DEFAULT.getSWTFont());
    return text;
  }
  
  /**
   * @see de.willuhn.jameica.gui.style.StyleFactory#createText(org.eclipse.swt.widgets.Composite, int)
   */
  public Text createText(Composite parent, int style)
  {
    Text text = new Text(parent,SWT.BORDER | style);
    text.setFont(Font.DEFAULT.getSWTFont());
    return text;
  }

  /**
   * @see de.willuhn.jameica.gui.style.StyleFactory#createTextArea(org.eclipse.swt.widgets.Composite)
   */
  public Text createTextArea(Composite parent)
  {
    Text text = new Text(parent,SWT.BORDER | SWT.MULTI | SWT.WRAP | SWT.V_SCROLL);
    text.setFont(Font.DEFAULT.getSWTFont());
    return text;
  }

  /**
   * @see de.willuhn.jameica.gui.style.StyleFactory#createCombo(org.eclipse.swt.widgets.Composite, int)
   */
  public Combo createCombo(Composite parent, int style)
  {
    Combo combo = new Combo(parent,SWT.BORDER | style);
    combo.setFont(Font.DEFAULT.getSWTFont());
    return combo;
  }

  /**
   * @see de.willuhn.jameica.gui.style.StyleFactory#createTable(org.eclipse.swt.widgets.Composite, int)
   */
  public Table createTable(Composite parent, int style)
  {
    Table t = new Table(parent, SWT.BORDER | style);
    t.setBackground(de.willuhn.jameica.gui.util.Color.BACKGROUND.getSWTColor());
    t.setForeground(de.willuhn.jameica.gui.util.Color.FOREGROUND.getSWTColor());
    t.setFont(Font.DEFAULT.getSWTFont());
    return t;
  }

  /**
   * @see de.willuhn.jameica.gui.style.StyleFactory#getName()
   */
  public String getName() {
    return "Default-Look";
  }

  /**
   * @see de.willuhn.jameica.gui.style.StyleFactory#createLabel(org.eclipse.swt.widgets.Composite, int)
   */
  public Label createLabel(Composite parent, int style)
  {
    Label label = new Label(parent,style);
    label.setFont(Font.DEFAULT.getSWTFont());
    return label;
  }

}
