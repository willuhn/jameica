package de.willuhn.jameica.gui;

import static org.junit.Assert.*;

import java.io.File;
import java.io.FileInputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Locale;
import java.util.Properties;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import de.willuhn.jameica.messaging.MessageConsumer;
import de.willuhn.jameica.messaging.QueryMessage;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.Config;

public class NavigationViewPersistenceTest
{
  @Rule
  public TemporaryFolder folder = new TemporaryFolder();

  private Object oldApplication;
  private Display display;
  private Shell shell;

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
    field(Config.class,"configDir").set(config,this.folder.getRoot());
    field(Config.class,"workDir").set(config,this.folder.getRoot());
    field(Config.class,"locale").set(config,Locale.ENGLISH);
    field(Application.class,"config").set(app,config);
    application.set(null,app);
    this.display = new Display();
    this.shell = new Shell(this.display);
    GUI gui = new GUI();
    field(GUI.class,"display").set(gui,this.display);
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
  public void learnedMappingSurvivesNavigationRecreationAndCanBeUpdated() throws Exception
  {
    Navigation first = new Navigation();
    Tree firstTree = tree(first);
    MessageConsumer firstConsumer = consumer(first);
    NavigationItem firstItem = item("plugin.accounts",() -> bind(firstConsumer,new AccountsView()));
    TreeItem firstNode = node(first,firstTree,firstItem);
    start(first,firstItem);
    assertSame(firstNode,firstTree.getSelection()[0]);

    File file = new File(this.folder.getRoot(),"de.willuhn.jameica.gui.Navigation.properties");
    Properties properties = new Properties();
    try (FileInputStream input = new FileInputStream(file))
    {
      properties.load(input);
    }
    assertEquals(AccountsView.class.getName(),properties.getProperty("view.plugin.accounts"));
    firstTree.dispose();

    Navigation second = new Navigation();
    Tree secondTree = tree(second);
    MessageConsumer secondConsumer = consumer(second);
    NavigationItem secondItem = item("plugin.accounts",() -> bind(secondConsumer,new OtherView()));
    TreeItem secondNode = node(second,secondTree,secondItem);
    TreeItem unrelated = node(second,secondTree,item("plugin.other",() -> {}));
    secondConsumer.handleMessage(new QueryMessage(new AccountsView()));
    assertSame(secondNode,secondTree.getSelection()[0]);

    secondNode.dispose();
    secondNode = node(second,secondTree,secondItem);
    secondConsumer.handleMessage(new QueryMessage(new AccountsView()));
    assertSame(secondNode,secondTree.getSelection()[0]);

    secondTree.setSelection(unrelated);
    secondConsumer.handleMessage(new QueryMessage(new OtherView()));
    assertEquals(0,secondTree.getSelectionCount());

    start(second,secondItem);
    secondTree.dispose();

    Navigation third = new Navigation();
    Tree thirdTree = tree(third);
    MessageConsumer thirdConsumer = consumer(third);
    TreeItem thirdNode = node(third,thirdTree,item("plugin.accounts",() -> {}));
    thirdConsumer.handleMessage(new QueryMessage(new AccountsView()));
    assertEquals(0,thirdTree.getSelectionCount());
    thirdConsumer.handleMessage(new QueryMessage(new OtherView()));
    assertSame(thirdNode,thirdTree.getSelection()[0]);
  }

  @Test
  public void openingAnUnmappedViewClearsTheSelection() throws Exception
  {
    Navigation navigation = new Navigation();
    Tree tree = tree(navigation);
    MessageConsumer consumer = consumer(navigation);
    NavigationItem accounts = item("plugin.accounts",() -> bind(consumer,new AccountsView()));
    TreeItem accountsNode = node(navigation,tree,accounts);
    start(navigation,accounts);
    assertSame(accountsNode,tree.getSelection()[0]);

    consumer.handleMessage(new QueryMessage(new OtherView()));
    assertEquals(0,tree.getSelectionCount());
    consumer.handleMessage(new QueryMessage(new AccountsView()));
    assertSame(accountsNode,tree.getSelection()[0]);
  }

  @Test
  public void multipleMappingsSelectAMatchAndExplicitNavigationStillSelects() throws Exception
  {
    Navigation navigation = new Navigation();
    Tree tree = tree(navigation);
    MessageConsumer consumer = consumer(navigation);
    NavigationItem first = item("plugin.first",() -> bind(consumer,new AccountsView()));
    NavigationItem second = item("plugin.second",() -> bind(consumer,new AccountsView()));
    TreeItem firstNode = node(navigation,tree,first);
    TreeItem secondNode = node(navigation,tree,second);
    start(navigation,first);
    start(navigation,second);
    assertSame(secondNode,tree.getSelection()[0]);

    consumer.handleMessage(new QueryMessage(new AccountsView()));
    assertEquals(1,tree.getSelectionCount());
    assertTrue(tree.getSelection()[0] == firstNode || tree.getSelection()[0] == secondNode);

    start(navigation,first);
    assertSame(firstNode,tree.getSelection()[0]);
  }

  private Tree tree(Navigation navigation) throws Exception
  {
    Tree tree = new Tree(this.shell,SWT.NONE);
    field(Navigation.class,"mainTree").set(navigation,tree);
    return tree;
  }

  private TreeItem node(Navigation navigation, Tree tree, NavigationItem item) throws Exception
  {
    TreeItem node = new TreeItem(tree,SWT.NONE);
    navigation.initialize(node,item);
    return node;
  }

  private NavigationItem item(String id, Runnable action)
  {
    return (NavigationItem) Proxy.newProxyInstance(getClass().getClassLoader(),
        new Class[] { NavigationItem.class },(proxy,method,args) -> {
          if (method.getName().equals("getID") || method.getName().equals("getName")) return id;
          if (method.getName().equals("isEnabled")) return true;
          if (method.getName().equals("isExpanded")) return false;
          if (method.getName().equals("getAction")) return (Action) context -> action.run();
          return null;
        });
  }

  private MessageConsumer consumer(Navigation navigation) throws Exception
  {
    Class<?> type = Class.forName(Navigation.class.getName() + "$ViewBindConsumer");
    Constructor<?> constructor = type.getDeclaredConstructor(Navigation.class);
    constructor.setAccessible(true);
    return (MessageConsumer) constructor.newInstance(navigation);
  }

  private void start(Navigation navigation, NavigationItem item) throws Exception
  {
    Method start = Navigation.class.getDeclaredMethod("start",NavigationItem.class,Event.class);
    start.setAccessible(true);
    start.invoke(navigation,item,null);
  }

  private void bind(MessageConsumer consumer, AbstractView view)
  {
    try
    {
      consumer.handleMessage(new QueryMessage(view));
    }
    catch (Exception e)
    {
      throw new AssertionError(e);
    }
  }

  private static Field field(Class<?> type, String name) throws Exception
  {
    Field field = type.getDeclaredField(name);
    field.setAccessible(true);
    return field;
  }

  public static class AccountsView extends AbstractView
  {
    public void bind() {}
  }

  public static class OtherView extends AbstractView
  {
    public void bind() {}
  }
}
