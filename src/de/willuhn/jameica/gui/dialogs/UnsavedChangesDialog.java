/**********************************************************************
 *
 * Copyright (c) 2026 Olaf Willuhn
 * All rights reserved.
 *
 * This software is copyrighted work licensed under the terms of the
 * Jameica License.  Please consult the file "LICENSE" for details.
 *
 **********************************************************************/
package de.willuhn.jameica.gui.dialogs;

import org.eclipse.swt.widgets.Composite;

import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.parts.ButtonArea;
import de.willuhn.jameica.gui.util.Container;
import de.willuhn.jameica.gui.util.SimpleContainer;
import de.willuhn.util.ApplicationException;

/**
 * Dialog zur Entscheidung, was mit ungespeicherten Aenderungen geschehen soll.
 */
public class UnsavedChangesDialog extends AbstractDialog<Integer>
{
  public static final int SAVE = 1;
  public static final int DISCARD = 2;
  public static final int CANCEL = 3;

  private int result = CANCEL;

  public UnsavedChangesDialog(int position)
  {
    super(position);
  }

  @Override
  protected void paint(Composite parent) throws Exception
  {
    setTitle(i18n.tr("Nicht gespeichert"));

    Container container = new SimpleContainer(parent);
    container.addText(i18n.tr("Die \u00c4nderungen wurden noch nicht gespeichert.\n"
        + "Sollen sie vor dem Verlassen gespeichert werden?"),true);

    ButtonArea buttons = new ButtonArea();
    buttons.addButton(i18n.tr("Speichern"),new Action()
    {
      public void handleAction(Object context) throws ApplicationException
      {
        result = SAVE;
        close();
      }
    },null,true,"document-save.png");
    buttons.addButton(i18n.tr("Ohne Speichern verlassen"),new Action()
    {
      public void handleAction(Object context) throws ApplicationException
      {
        result = DISCARD;
        close();
      }
    },null,false,"edit-undo.png");
    buttons.addButton(i18n.tr("Abbrechen"),new Action()
    {
      public void handleAction(Object context) throws ApplicationException
      {
        result = CANCEL;
        close();
      }
    },null,false,"process-stop.png");
    container.addButtonArea(buttons);
  }

  @Override
  protected void onEscape()
  {
    result = CANCEL;
    close();
  }

  @Override
  protected Integer getData()
  {
    return Integer.valueOf(result);
  }
}
