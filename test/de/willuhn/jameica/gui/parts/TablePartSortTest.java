package de.willuhn.jameica.gui.parts;

import static org.junit.Assert.*;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.TableEditor;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.parts.table.FeatureSummary;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.Config;
import de.willuhn.jameica.system.StartupParams;
import de.willuhn.util.I18N;
import de.willuhn.util.MultipleClassLoader;

public class TablePartSortTest
{
  @ClassRule
  public static TemporaryFolder folder = new TemporaryFolder();

  private static Object previousApplication;
  private static Object previousGUI;
  private static Display display;
  private Shell shell;

  @BeforeClass
  public static void initializeApplication() throws Exception
  {
    previousApplication = field(Application.class,"app").get(null);
    Constructor<Application> constructor = Application.class.getDeclaredConstructor();
    constructor.setAccessible(true);
    Application app = constructor.newInstance();
    Constructor<Config> configConstructor = Config.class.getDeclaredConstructor();
    configConstructor.setAccessible(true);
    Config config = configConstructor.newInstance();
    field(Config.class,"configDir").set(config,folder.getRoot());
    field(Config.class,"workDir").set(config,folder.getRoot());
    field(Config.class,"locale").set(config,Locale.ENGLISH);
    field(Application.class,"config").set(app,config);
    field(Application.class,"params").set(app,new StartupParams(new String[0]));
    field(Application.class,"i18n").set(app,new I18N());
    MultipleClassLoader loader = new MultipleClassLoader();
    loader.addClassloader(TablePartSortTest.class.getClassLoader());
    field(Application.class,"classLoader").set(app,loader);
    field(Application.class,"app").set(null,app);
    previousGUI = field(GUI.class,"gui").get(null);
    field(GUI.class,"gui").set(null,null);
    display = new Display();
    GUI gui = new GUI();
    field(GUI.class,"display").set(gui,display);
  }

  @AfterClass
  public static void restoreApplication() throws Exception
  {
    if (display != null && !display.isDisposed())
      display.dispose();
    field(GUI.class,"gui").set(null,previousGUI);
    field(Application.class,"app").set(null,previousApplication);
  }

  @Before
  public void createShell()
  {
    shell = new Shell(display);
    shell.setLayout(new FillLayout());
    shell.setSize(400,200);
  }

  @After
  public void disposeShell()
  {
    shell.dispose();
  }

  @Test
  public void sortsWithoutReplacingRowsAndPreservesState() throws Exception
  {
    List<Row> rows = new ArrayList<Row>();
    for (int i=0;i<100;++i)
      rows.add(new Row("group",99-i));
    SortableTable part = table(rows);
    part.setCheckable(true);
    part.setMulti(true);
    part.paint(shell);
    Table table = control(part);
    shell.open();
    shell.layout();
    TableItem[] original = table.getItems();
    int[] disposed = {0};
    for (int i=0;i<original.length;++i)
    {
      original[i].setChecked(i % 3 == 0);
      original[i].setGrayed(i % 5 == 0);
      original[i].addDisposeListener(event -> ++disposed[0]);
    }
    table.setSelection(new int[] {0,17});
    table.setTopIndex(25);
    int topIndex = table.getTopIndex();

    part.sortBy("amount");

    assertEquals(100,table.getItemCount());
    assertEquals(0,disposed[0]);
    assertEquals(topIndex,table.getTopIndex());
    for (int i=0;i<original.length;++i)
    {
      assertSame(original[i],table.getItem(i));
      assertSame(rows.get(99-i),table.getItem(i).getData());
      assertEquals(Integer.toString(i),table.getItem(i).getText(1));
      assertEquals((99-i) % 3 == 0,table.getItem(i).getChecked());
      assertEquals((99-i) % 5 == 0,table.getItem(i).getGrayed());
    }
    assertArrayEquals(new int[] {82,99},table.getSelectionIndices());
  }

  @Test
  public void supportsMultipleColumnsStableTiesAndLaterChanges() throws Exception
  {
    Row first = new Row("b",2);
    Row second = new Row("a",1);
    Row third = new Row("a",3);
    Row tied = new Row("a",3);
    SortableTable part = table(Arrays.asList(first,second,third,tied));
    part.paint(shell);

    part.sortBy("group,!amount");
    assertEquals(Arrays.asList(third,tied,second,first),part.getItems());
    third.amount = 0;
    part.updateItem(third,third);
    part.removeItem(second);
    Row added = new Row("a",2);
    part.addItem(added);
    part.sort();
    assertEquals(Arrays.asList(tied,added,third,first),part.getItems());
    part.sortBy("!group,amount");
    assertEquals(Arrays.asList(first,third,added,tied),part.getItems());
  }

  @Test
  public void resetsFormattingAndKeepsDuplicateRowCheckboxesSeparate() throws Exception
  {
    Row styled = new Row("b",2);
    Row plain = new Row("a",1);
    SortableTable part = table(Arrays.asList(styled,plain,plain));
    part.setCheckable(true);
    Image image = new Image(display,1,1);
    try
    {
      part.setFormatter(item -> {
        if (item.getData() == styled)
        {
          item.setImage(0,image);
          item.setBackground(0,display.getSystemColor(SWT.COLOR_RED));
        }
      });
      part.paint(shell);
      Table table = control(part);
      org.eclipse.swt.graphics.Color defaultBackground = table.getItem(1).getBackground(0);
      table.getItem(1).setChecked(true);
      table.getItem(2).setChecked(false);

      part.sortBy("group");

      assertSame(plain,table.getItem(0).getData());
      assertNull(table.getItem(0).getImage(0));
      assertEquals(defaultBackground,table.getItem(0).getBackground(0));
      assertTrue(table.getItem(0).getChecked());
      assertFalse(table.getItem(1).getChecked());
      assertSame(image,table.getItem(2).getImage(0));
      assertEquals(display.getSystemColor(SWT.COLOR_RED),table.getItem(2).getBackground(0));
    }
    finally
    {
      image.dispose();
    }
  }

  @Test
  public void skipsRewritingWhenOrderDoesNotChange() throws Exception
  {
    SortableTable part = table(Arrays.asList(new Row("a",1),new Row("b",2)));
    int[] formatted = {0};
    part.setFormatter(item -> ++formatted[0]);
    part.paint(shell);
    assertEquals(2,formatted[0]);

    part.sort();
    part.sortBy("group");
    part.sort();
    assertEquals(2,formatted[0]);
  }

  @Test
  public void discardsActiveInlineEditorBeforeReusingRows() throws Exception
  {
    Row edited = new Row("a",2);
    Button defaultButton = new Button(GUI.getShell(),SWT.PUSH);
    GUI.getShell().setDefaultButton(defaultButton);
    SortableTable part = new SortableTable(Arrays.asList(edited,new Row("b",1)));
    part.removeFeature(FeatureSummary.class);
    part.addColumn("Group","group",null,true);
    part.addColumn("Amount","amount");
    part.paint(shell);
    Table table = control(part);
    shell.open();
    shell.layout();

    Rectangle bounds = table.getItem(0).getBounds(0);
    Event mouseDown = new Event();
    mouseDown.button = 1;
    mouseDown.x = bounds.x + bounds.width / 2;
    mouseDown.y = bounds.y + bounds.height / 2;
    table.notifyListeners(SWT.MouseDown,mouseDown);

    TableEditor editor = (TableEditor) field(TablePart.class,"editor").get(part);
    Text editorControl = (Text) editor.getEditor();
    assertNotNull(editorControl);
    Object[] changedObject = {null};
    part.addChangeListener((object,attribute,newValue) -> changedObject[0] = object);
    editorControl.setFocus();
    editorControl.setText("edited");
    assertFalse(defaultButton.getEnabled());

    part.sortBy("amount");

    assertTrue(editorControl.isDisposed());
    assertTrue(defaultButton.getEnabled());
    assertNull(changedObject[0]);
    assertSame(part.getItems().get(0),table.getItem(0).getData());
    GUI.getShell().setDefaultButton(null);
    defaultButton.dispose();
  }

  private SortableTable table(List<Row> rows)
  {
    SortableTable part = new SortableTable(rows);
    part.removeFeature(FeatureSummary.class);
    part.addColumn("Group","group");
    part.addColumn("Amount","amount");
    return part;
  }

  private static Table control(TablePart part) throws Exception
  {
    return (Table) field(TablePart.class,"table").get(part);
  }

  private static Field field(Class<?> type, String name) throws Exception
  {
    Field field = type.getDeclaredField(name);
    field.setAccessible(true);
    return field;
  }

  private static class SortableTable extends TablePart
  {
    SortableTable(List<Row> rows)
    {
      super(rows,null);
    }

    void sortBy(String columns)
    {
      orderBy(columns);
    }
  }

  public static class Row
  {
    private final String group;
    private int amount;

    Row(String group, int amount)
    {
      this.group = group;
      this.amount = amount;
    }

    public String getGroup()
    {
      return group;
    }

    public int getAmount()
    {
      return amount;
    }
  }
}
