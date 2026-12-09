package uk.co.brunella.qof;

import org.junit.jupiter.api.Test;
import uk.co.brunella.qof.adapter.DynamicMappingAdapter;
import uk.co.brunella.qof.customizer.DefaultCustomizer;
import uk.co.brunella.qof.dialect.HSQLDbDialect;
import uk.co.brunella.qof.testtools.IsolatingClassLoader;
import uk.co.brunella.qof.util.DelegatorFactory;

import java.lang.ref.WeakReference;
import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * QOF must not keep an application's class loader alive once the application is gone, e.g. after
 * undeploying a web application from a container that shares one copy of QOF.
 */
public class ClassLoaderLeakTest {

    @Test
    public void testApplicationClassLoaderCanBeCollected() throws Exception {
        WeakReference<ClassLoader> classLoader = runApplication();
        assertTrue(isCollected(classLoader), "application class loader was not garbage collected");
    }

    /*
     * Runs the application in its own class loader and returns only a weak reference to the class loader.
     * Kept in a separate method so no local variable keeps the application alive.
     */
    private static WeakReference<ClassLoader> runApplication() throws Exception {
        ClassLoader classLoader = new IsolatingClassLoader(ClassLoaderLeakTest.class);
        Class<?> applicationClass = classLoader.loadClass(Application.class.getName());
        Object application = applicationClass.getDeclaredConstructor().newInstance();

        // sanity checks - everything was created and lives in the application's class loader (or a child of it)
        Object dao = applicationClass.getField("dao").get(application);
        assertSame(classLoader, dao.getClass().getClassLoader().getParent(),
                "query object should be defined in a child class loader (different package)");
        Object list = applicationClass.getField("list").get(application);
        assertEquals(1, ((List<?>) list).size());
        assertSame(classLoader, list.getClass().getClassLoader().getParent(),
                "delegator for a JDK class should be defined in a child class loader of the factory");

        return new WeakReference<>(classLoader);
    }

    private static boolean isCollected(WeakReference<?> reference) throws InterruptedException {
        for (int i = 0; i < 50 && reference.get() != null; i++) {
            System.gc();
            byte[][] garbage = new byte[64][];
            for (int j = 0; j < garbage.length; j++) {
                garbage[j] = new byte[64 * 1024];
            }
            Thread.sleep(100);
        }
        return reference.get() == null;
    }

    /**
     * The "application": registers its own adapter, customizer and SQL dialect, creates a query object
     * (generated into a different package, so it gets a child class loader) and a delegator.
     */
    public static class Application {
        public final Dao dao;
        public final List<?> list;

        public Application() {
            QueryObjectFactory.registerMapper("leakadapter", new ApplicationAdapter());
            QueryObjectFactory.setCustomizer(new ApplicationCustomizer());
            QueryObjectFactory.setSQLDialect(new ApplicationDialect());
            dao = QueryObjectFactory.createQueryObject(Dao.class);
            list = DelegatorFactory.create(ArrayList.class, ListFactory.class, "element");
            list.size();
        }

        public interface Dao extends BaseQuery {
            @Query(sql = "select {leakadapter%%} from test where s = {leakadapter%1}")
            String getSomething(String s) throws SQLException;
        }
    }

    public static class ApplicationCustomizer extends DefaultCustomizer {
        @Override
        public String getClassName(Class<?> queryDefinitionClass) {
            return "generated." + queryDefinitionClass.getName() + "$Impl";
        }
    }

    public static class ApplicationDialect extends HSQLDbDialect {
    }

    public static class ListFactory {
        @SuppressWarnings("unused")
        public static void initialize(ArrayList<Object> list, String element) {
            list.add(element);
        }
    }

    public static class ApplicationAdapter implements DynamicMappingAdapter {

        public Object get(ResultSet rs, int[] indexes) {
            return null;
        }

        public Object get(ResultSet rs, String[] columns) {
            return null;
        }

        public Object get(CallableStatement cs, int[] indexes) {
            return null;
        }

        public void registerOutputParameter(CallableStatement cs, int[] indexes) {
        }

        public void set(PreparedStatement ps, Object value, int[] indexes) {
        }

        public int getNumberOfColumns() {
            return 1;
        }

        public Set<Class<?>> getTypes() {
            return Set.of(String.class);
        }
    }
}
