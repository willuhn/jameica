package de.willuhn.jameica.gui;

import static org.junit.Assert.*;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Map;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.SashForm;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;

import de.willuhn.boot.BootLoader;
import de.willuhn.boot.Bootable;
import de.willuhn.jameica.messaging.MessagingFactory;
import de.willuhn.jameica.messaging.Message;
import de.willuhn.jameica.messaging.MessageConsumer;
import de.willuhn.jameica.messaging.MessagingQueue;
import de.willuhn.jameica.messaging.QueryMessage;
import de.willuhn.jameica.services.BeanService;
import de.willuhn.jameica.services.MessagingService;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.Config;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.MultipleClassLoader;

public class NavigationHistoryTest
{
  @Rule
  public TemporaryFolder temporaryFolder = new TemporaryFolder();

  private Display display;
  private Shell shell;
  private Navigation navigation;
  private Tree tree;
  private TreeItem first;
  private TreeItem second;
  private Object oldApplication;

  @Before
  public void setUp() throws Exception
  {
    Field application = field(Application.class,"app");
    this.oldApplication = application.get(null);
    Constructor<Application> appConstructor = Application.class.getDeclaredConstructor();
    appConstructor.setAccessible(true);
    Application app = appConstructor.newInstance();
    Constructor<Config> configConstructor = Config.class.getDeclaredConstructor();
    configConstructor.setAccessible(true);
    Config config = configConstructor.newInstance();
    File dir = this.temporaryFolder.getRoot();
    field(Config.class,"configDir").set(config,dir);
    field(Config.class,"workDir").set(config,dir);
    field(Config.class,"locale").set(config,Locale.ENGLISH);
    field(Application.class,"config").set(app,config);
    BootLoader loader = new BootLoader();
    @SuppressWarnings("unchecked")
    Map<Class<?>,Bootable> services = (Map<Class<?>,Bootable>) field(BootLoader.class,"services").get(loader);
    MessagingService messaging = new MessagingService();
    field(MessagingService.class,"factory").set(messaging,MessagingFactory.getInstance());
    services.put(MessagingService.class,messaging);
    services.put(BeanService.class,new BeanService());
    field(Application.class,"loader").set(app,loader);
    MultipleClassLoader classLoader = new MultipleClassLoader();
    classLoader.addClassloader(getClass().getClassLoader());
    field(Application.class,"classLoader").set(app,classLoader);
    application.set(null,app);

    this.display = new Display();
    this.shell = new Shell(this.display);
    this.tree = new Tree(this.shell,SWT.NONE);
    this.first = new TreeItem(this.tree,SWT.NONE);
    this.second = new TreeItem(this.tree,SWT.NONE);
    this.navigation = new Navigation();
    field(Navigation.class,"mainTree").set(this.navigation,this.tree);
    this.navigation.getItemLookup().put("first",this.first);
    this.navigation.getItemLookup().put("second",this.second);

    GUI gui = new GUI();
    field(GUI.class,"display").set(gui,this.display);
    field(GUI.class,"navi").set(gui,this.navigation);
    field(GUI.class,"view").set(gui,new TestViewContainer(new Composite(this.shell,SWT.NONE)));
    SashForm left = new SashForm(this.shell,SWT.NONE);
    new Composite(left,SWT.NONE);
    field(GUI.class,"left").set(gui,left);
  }

  @After
  public void tearDown() throws Exception
  {
    if (this.shell != null && !this.shell.isDisposed())
      this.shell.dispose();
    if (this.display != null && !this.display.isDisposed())
      this.display.dispose();
    field(GUI.class,"gui").set(null,null);
    field(Application.class,"app").set(null,this.oldApplication);
  }

  @Test
  public void restoresTheNavigationOfEachViewWithoutExecutingItsAction() throws Exception
  {
    int[] calls = { 0 };
    this.tree.addListener(SWT.DefaultSelection,event -> calls[0]++);
    this.navigation.execute("first",context -> GUI.startView(new FirstView(),null),null);
    this.navigation.execute("second",context -> GUI.startView(new SecondView(),null),null);
    GUI.startView(new DetailView(),"detail");

    GUI.startPreviousView();
    assertTrue(GUI.getCurrentView() instanceof SecondView);
    assertSame(this.second,this.tree.getSelection()[0]);
    GUI.startPreviousView();
    assertTrue(GUI.getCurrentView() instanceof FirstView);
    assertSame(this.first,this.tree.getSelection()[0]);
    assertEquals(0,calls[0]);
    assertFalse(GUI.hasPreviousView());
  }

  @Test
  public void nestedNavigationActionsRestoreTheirExecutionContext() throws Exception
  {
    this.navigation.execute("first",context -> {
      assertEquals("first",this.navigation.getExecutingId());
      this.navigation.execute("second",nested -> assertEquals("second",this.navigation.getExecutingId()),null);
      assertEquals("first",this.navigation.getExecutingId());
    },null);
    assertNull(this.navigation.getExecutingId());
  }

  @Test
  public void failedBackKeepsTheCurrentSelectionAndHistory() throws Exception
  {
    this.navigation.execute("first",context -> GUI.startView(new FirstView(),null),null);
    this.navigation.execute("second",context -> GUI.startView(new RejectingView(),null),null);
    MessagingQueue queue = Application.getMessagingFactory().getMessagingQueue("jameica.gui.view.unbind.fail");
    MessageConsumer consumer = new MessageConsumer() {
      public void handleMessage(Message message) { ((QueryMessage) message).setData(Boolean.TRUE); }
      public Class[] getExpectedMessageTypes() { return new Class[] { QueryMessage.class }; }
      public boolean autoRegister() { return false; }
    };
    queue.registerMessageConsumer(consumer);
    try
    {
      GUI.startPreviousView();
      assertTrue(GUI.getCurrentView() instanceof RejectingView);
      assertSame(this.second,this.tree.getSelection()[0]);
      assertTrue(GUI.hasPreviousView());
    }
    finally
    {
      queue.unRegisterMessageConsumer(consumer);
    }
  }

  @Test
  public void missingNavigationEntryClearsSelectionWithoutExecutingAnAction() throws Exception
  {
    int[] calls = { 0 };
    this.tree.addListener(SWT.DefaultSelection,event -> calls[0]++);
    this.navigation.execute("first",context -> GUI.startView(new FirstView(),null),null);
    this.navigation.execute("missing",context -> GUI.startView(new SecondView(),null),null);
    assertEquals(0,this.tree.getSelectionCount());
    GUI.startPreviousView();
    assertSame(this.first,this.tree.getSelection()[0]);
    assertEquals(0,calls[0]);
  }

  @Test
  public void iconBarNavigationCarriesItsIdIntoTheHistory() throws Exception
  {
    IconBar iconBar = new IconBar();
    Method execute = IconBar.class.getDeclaredMethod("execute",IconBarEntry.class,Action.class,Event.class);
    execute.setAccessible(true);
    IconBarEntry entry = new IconBarEntry(IconBarEntry.TYPE_NAVIGATION,"first","First",null);
    execute.invoke(iconBar,entry,(Action) context -> GUI.startView(new FirstView(),null),new Event());
    this.navigation.execute("second",context -> GUI.startView(new SecondView(),null),null);
    GUI.startPreviousView();
    assertTrue(GUI.getCurrentView() instanceof FirstView);
    assertSame(this.first,this.tree.getSelection()[0]);
  }

  @Test
  public void historyRetainsContextsForViewsWithTheSameClass() throws Exception
  {
    Object firstContext = new Object();
    Object secondContext = new Object();
    this.navigation.execute("first",context -> GUI.startView(new FirstView(),firstContext),null);
    this.navigation.execute("second",context -> GUI.startView(new FirstView(),secondContext),null);
    GUI.startPreviousView();
    assertSame(firstContext,GUI.getCurrentView().getCurrentObject());
    assertSame(this.first,this.tree.getSelection()[0]);
  }

  @Test
  public void restoredSelectionIsVisibleInsideCollapsedParents() throws Exception
  {
    TreeItem parent = new TreeItem(this.tree,SWT.NONE);
    TreeItem child = new TreeItem(parent,SWT.NONE);
    this.navigation.getItemLookup().put("child",child);
    this.navigation.execute("child",context -> GUI.startView(new FirstView(),null),null);
    this.navigation.execute("second",context -> GUI.startView(new SecondView(),null),null);
    parent.setExpanded(false);
    GUI.startPreviousView();
    assertSame(child,this.tree.getSelection()[0]);
    assertTrue(parent.getExpanded());
  }

  private static Field field(Class<?> type, String name) throws Exception
  {
    Field field = type.getDeclaredField(name);
    field.setAccessible(true);
    return field;
  }

  private static class TestViewContainer extends View
  {
    private final Composite content;

    TestViewContainer(Composite content)
    {
      this.content = content;
    }

    protected void cleanContent() {}
    protected void refreshContent() {}
    protected Composite getContent() { return this.content; }
  }

  public static class FirstView extends AbstractView
  {
    public void bind() {}
    public boolean canBookmark() { return false; }
    public boolean canAttach() { return false; }
  }

  public static class SecondView extends FirstView {}
  public static class DetailView extends FirstView {}
  public static class RejectingView extends FirstView
  {
    public void unbind() throws ApplicationException
    {
      throw new ApplicationException("blocked");
    }
  }
}
