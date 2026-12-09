package uk.co.brunella.qof;

import org.junit.jupiter.api.Test;
import uk.co.brunella.qof.adapter.DynamicMappingAdapter;
import uk.co.brunella.qof.exception.ValidationException;
import uk.co.brunella.qof.testtools.IsolatingClassLoader;

import java.lang.reflect.InvocationTargetException;
import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * QOF keeps registered mappers (and customizers, dialects and generated classes) per class loader.
 * Simulates two applications sharing one copy of QOF, e.g. two web applications in a container.
 */
public class ClassLoaderSeparationTest {

    private static final String ADAPTER_NAME = "testadapter";

    @Test
    public void testSameAdapterNameInSeparateClassLoaders() throws Exception {
        ClassLoader classLoader1 = new IsolatingClassLoader(ClassLoaderSeparationTest.class);
        ClassLoader classLoader2 = new IsolatingClassLoader(ClassLoaderSeparationTest.class);

        Class<?> dao1FactoryClass = classLoader1.loadClass(Dao1Factory.class.getName());
        Class<?> dao2FactoryClass = classLoader2.loadClass(Dao2Factory.class.getName());

        // the factories are isolated, QOF itself is shared
        assertSame(classLoader1, dao1FactoryClass.getClassLoader());
        assertSame(classLoader2, dao2FactoryClass.getClassLoader());
        assertSame(QueryObjectFactory.class, classLoader1.loadClass(QueryObjectFactory.class.getName()));
        assertSame(QueryObjectFactory.class, classLoader2.loadClass(QueryObjectFactory.class.getName()));

        // both register the same adapter name and create a query object using it
        Object dao1Factory = dao1FactoryClass.getDeclaredConstructor().newInstance();
        Object dao2Factory = dao2FactoryClass.getDeclaredConstructor().newInstance();
        assertSame(classLoader1, dao1FactoryClass.getField("dao").get(dao1Factory).getClass().getClassLoader());
        assertSame(classLoader2, dao2FactoryClass.getField("dao").get(dao2Factory).getClass().getClassLoader());
    }

    @Test
    public void testSameAdapterNameTwiceInOneClassLoaderFails() throws Exception {
        Class<?> dao1FactoryClass = new IsolatingClassLoader(ClassLoaderSeparationTest.class).loadClass(Dao1Factory.class.getName());
        dao1FactoryClass.getDeclaredConstructor().newInstance();
        try {
            dao1FactoryClass.getDeclaredConstructor().newInstance();
            fail("registering the same adapter name twice in one class loader should fail");
        } catch (InvocationTargetException e) {
            assertTrue(e.getCause() instanceof ValidationException);
            assertEquals("Type " + ADAPTER_NAME + " already registered", e.getCause().getMessage());
        }
    }

    public static class Dao1Factory {
        public final Dao dao;

        public Dao1Factory() {
            QueryObjectFactory.registerMapper(ADAPTER_NAME, new TestAdapter());
            dao = QueryObjectFactory.createQueryObject(Dao.class);
        }

        public interface Dao extends BaseQuery {
            @Query(sql = "select {" + ADAPTER_NAME + "%%} from test where s = {" + ADAPTER_NAME + "%1}")
            String getSomething(String s) throws SQLException;
        }
    }

    public static class Dao2Factory {
        public final Dao dao;

        public Dao2Factory() {
            QueryObjectFactory.registerMapper(ADAPTER_NAME, new TestAdapter());
            dao = QueryObjectFactory.createQueryObject(Dao.class);
        }

        public interface Dao extends BaseQuery {
            @Query(sql = "select {" + ADAPTER_NAME + "%%} from test where s = {" + ADAPTER_NAME + "%1}")
            String getSomething(String s) throws SQLException;
        }
    }

    public static class TestAdapter implements DynamicMappingAdapter {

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
            Set<Class<?>> set = new HashSet<>();
            set.add(String.class);
            return set;
        }

    }
}
