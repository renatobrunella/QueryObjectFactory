package uk.co.brunella.qof;

import org.junit.jupiter.api.Test;

import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.*;

public class ConstructorTest {

    @Test
    public void testConstructor() {
        TestConstructorClass test = QueryObjectFactory.createQueryObject(TestConstructorClass.class, null, 99);
        assertNotNull(test);
        assertEquals(99, test.num);

        test = QueryObjectFactory.createQueryObject(TestConstructorClass.class, new Object[]{null});
        assertNotNull(test);
        assertEquals(-1, test.num);

        try {
            QueryObjectFactory.createQueryObject(TestConstructorClass.class);
            fail("RuntimeException expected");
        } catch (RuntimeException e) {
            assertNotNull(e);
        }
    }

    @Test
    public void testNonPublicConstructors() {
        TestProtectedConstructorClass test =
                QueryObjectFactory.createQueryObject(TestProtectedConstructorClass.class, "protected");
        assertEquals("protected", test.source);
        test = QueryObjectFactory.createQueryObject(TestProtectedConstructorClass.class, 1);
        assertEquals("package-private", test.source);
        test = QueryObjectFactory.createQueryObject(TestProtectedConstructorClass.class);
        assertEquals("no-arg", test.source);
        // a Character argument matches a char parameter
        test = QueryObjectFactory.createQueryObject(TestProtectedConstructorClass.class, 'x');
        assertEquals("char x", test.source);
        // the private constructor is not available
        assertThrows(RuntimeException.class,
                () -> QueryObjectFactory.createQueryObject(TestProtectedConstructorClass.class, 1L));
    }

    public static abstract class TestProtectedConstructorClass implements BaseQuery {

        final String source;

        protected TestProtectedConstructorClass() {
            this("no-arg");
        }

        protected TestProtectedConstructorClass(String source) {
            this.source = source;
        }

        TestProtectedConstructorClass(int ignored) {
            this("package-private");
        }

        protected TestProtectedConstructorClass(char c) {
            this("char " + c);
        }

        @SuppressWarnings("unused")
        private TestProtectedConstructorClass(long ignored) {
            this("private");
        }

        @Query(sql = "select id {%%} from test")
        protected abstract int select();
    }

    public static abstract class TestConstructorClass implements BaseQuery {

        protected Connection connection;
        int num;

        public TestConstructorClass(Connection connection) {
            this(connection, -1);
        }

        public TestConstructorClass(Connection connection, int num) {
            this.connection = connection;
            this.num = num;
        }

        @Query(sql = "select id {%%} from test")
        protected abstract int select();
    }
}
