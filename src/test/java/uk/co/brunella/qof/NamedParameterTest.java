package uk.co.brunella.qof;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import uk.co.brunella.qof.exception.ValidationException;
import uk.co.brunella.qof.testtools.MockConnectionData;
import uk.co.brunella.qof.testtools.MockConnectionFactory;

import java.lang.invoke.MethodHandles;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Parameters referenced by name instead of index (requires the javac option -parameters, which the
 * build uses for the tests).
 */
public class NamedParameterTest {

    private Connection connection;
    private List<String> log;

    @BeforeEach
    public void setUp() {
        connection = MockConnectionFactory.getConnection();
        log = ((MockConnectionData) connection).getLog();
        QueryObjectFactory.unregisterMapper("name-dyn");
        QueryObjectFactory.registerMapper("name-dyn", new DynamicNameAdapter());
    }

    @AfterEach
    public void tearDown() {
        QueryObjectFactory.unregisterMapper("name-dyn");
    }

    private <T extends BaseQuery> T create(Class<T> queryDefinition) {
        T queries = QueryObjectFactory.createQueryObject(queryDefinition);
        queries.setConnection(connection);
        return queries;
    }

    private void setResult(String column, Object value) {
        List<Map<String, Object>> results = new ArrayList<>();
        Map<String, Object> row = new HashMap<>();
        row.put(column, value);
        results.add(row);
        ((MockConnectionData) connection).setResultSetData(results);
    }

    @Test
    public void testSingleLetterAndTypedNames() throws SQLException {
        Queries queries = create(Queries.class);
        setResult("value", "result");
        assertEquals("result", queries.select(5, "x"));
        assertEquals("prepareStatement(select value from test where a = ? and b = ? and a2 = ? )", log.get(0));
        assertTrue(log.contains("setInt(1,5)"), log.toString());
        assertTrue(log.contains("setString(2,x)"), log.toString());
        assertTrue(log.contains("setInt(3,5)"), log.toString());
    }

    @Test
    public void testDollarInName() throws SQLException {
        Queries queries = create(Queries.class);
        setResult("value", "result");
        assertEquals("result", queries.selectDollar("d"));
        assertTrue(log.contains("setString(1,d)"), log.toString());
    }

    @Test
    public void testBeanFields() throws SQLException {
        Queries queries = create(Queries.class);
        TestBean parent = new TestBean();
        parent.setId(7);
        TestBean bean = new TestBean();
        bean.setName("bean");
        bean.setParent(parent);
        queries.update(bean);
        assertEquals("prepareStatement(update test set name = ? where id = ? )", log.get(0));
        assertTrue(log.contains("setString(1,bean)"), log.toString());
        assertTrue(log.contains("setInt(2,7)"), log.toString());
    }

    @Test
    public void testArrayInListAndSeparator() throws SQLException {
        Queries queries = create(Queries.class);
        ((MockConnectionData) connection).setResultSetData(new ArrayList<>());
        queries.selectIn(new int[]{1, 2}, new String[]{"a%", "b%"});
        assertEquals("prepareStatement(select value from test where id in ( ?,? ) and (name like ?  or name like  ? ) )",
                log.get(0));
        assertTrue(log.contains("setInt(1,1)") && log.contains("setInt(2,2)"), log.toString());
        assertTrue(log.contains("setString(3,a%)") && log.contains("setString(4,b%)"), log.toString());
    }

    @Test
    public void testCollectionBatch() throws SQLException {
        Queries queries = create(Queries.class);
        TestBean bean1 = new TestBean();
        bean1.setId(1);
        bean1.setName("one");
        TestBean bean2 = new TestBean();
        bean2.setId(2);
        bean2.setName("two");
        queries.insert(List.of(bean1, bean2), "tag");
        assertEquals("prepareStatement(insert into test values ( ? , ? , ? ) )", log.get(0));
        assertTrue(log.contains("setInt(1,1)") && log.contains("setString(2,one)"), log.toString());
        assertTrue(log.contains("setInt(1,2)") && log.contains("setString(2,two)"), log.toString());
        assertTrue(log.contains("setString(3,tag)"), log.toString());
    }

    @Test
    public void testPartialDefinitions() throws SQLException {
        Queries queries = create(Queries.class);
        queries.insertName(3, new Name("Jane", "Doe"));
        assertTrue(log.contains("setInt(1,3)"), log.toString());
        assertTrue(log.contains("setString(2,Jane)"), log.toString());
        assertTrue(log.contains("setString(3,Doe)"), log.toString());
    }

    @Test
    public void testCallWithInOutParameter() throws SQLException {
        Queries queries = create(Queries.class);
        List<Object> result = new ArrayList<>();
        result.add(43);
        ((MockConnectionData) connection).setResultData(result);
        assertEquals(43, queries.increment(42));
        assertEquals("prepareCall({  call increment( ? )  })", log.get(0));
        assertTrue(log.contains("setInt(1,42)"), log.toString());
        assertTrue(log.contains("registerOutParameter(1," + java.sql.Types.INTEGER + ")"), log.toString());
    }

    @Test
    public void testAbstractClassProtectedMethod() throws SQLException {
        Dao dao = QueryObjectFactory.createQueryObject(Dao.class);
        dao.setConnection(connection);
        setResult("value", "result");
        assertEquals("result", dao.find("key"));
        assertTrue(log.contains("setString(1,key)"), log.toString());
    }

    @Test
    public void testUnknownNameListsAvailableParameters() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> QueryObjectFactory.createQueryObject(Misspelled.class));
        assertTrue(e.getMessage().startsWith("Invalid parameter name nmae for method "), e.getMessage());
        assertTrue(e.getMessage().endsWith("; available parameters: id, name"), e.getMessage());
    }

    @Test
    public void testNamesWithoutParametersOption() throws Exception {
        // a class compiled without -parameters has no MethodParameters attribute - generated here
        Class<?> definition = MethodHandles.lookup().defineClass(interfaceWithoutParameterNames());
        ValidationException e = assertThrows(ValidationException.class,
                () -> QueryObjectFactory.createQueryObject(definition));
        assertTrue(e.getMessage().startsWith("Parameter name name used in method "), e.getMessage());
        assertTrue(e.getMessage().endsWith("but parameter names are not available: compile the query definition "
                + "with the javac option -parameters or use the parameter index, for example {%1}"), e.getMessage());
    }

    /*
     * public interface NoParameterNames extends BaseQuery {
     *     @Query(sql = "select value {%%} from test where name = {%name}")
     *     String find(String name) throws SQLException;
     * }
     */
    private static byte[] interfaceWithoutParameterNames() {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE,
                "uk/co/brunella/qof/NamedParameterTest$NoParameterNames", null, "java/lang/Object",
                new String[]{Type.getInternalName(BaseQuery.class)});
        var mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "find",
                "(Ljava/lang/String;)Ljava/lang/String;", null, new String[]{"java/sql/SQLException"});
        AnnotationVisitor av = mv.visitAnnotation(Type.getDescriptor(Query.class), true);
        av.visit("sql", "select value {%%} from test where name = {%name}");
        av.visitEnd();
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    public interface Queries extends BaseQuery {
        @Query(sql = "select value {%%} from test where a = {%a} and b = {string%b} and a2 = {int%a}")
        String select(int a, String b) throws SQLException;

        @Query(sql = "select value {%%} from test where d = {%$d}")
        String selectDollar(String $d) throws SQLException;

        @Update(sql = "update test set name = {%bean.name} where id = {%bean.parent.id}")
        void update(TestBean bean) throws SQLException;

        @Query(sql = "select value {%%} from test where id in ({%ids}) and (name like {%patterns# or name like #})")
        List<String> selectIn(int[] ids, String[] patterns) throws SQLException;

        @Insert(sql = "insert into test values ({%beans.id}, {%beans.name}, {%tag})")
        void insert(List<TestBean> beans, String tag) throws SQLException;

        @Insert(sql = "insert into test values ({%id}, {name-dyn%name@1}, {name-dyn%name@2})")
        void insertName(int id, Name name) throws SQLException;

        @Call(sql = "{ call increment({%value,%%}) }")
        int increment(int value) throws SQLException;
    }

    public static abstract class Dao implements BaseQuery {
        @Query(sql = "select value {%%} from test where key = {%key}")
        protected abstract String select(String key) throws SQLException;

        public String find(String key) throws SQLException {
            return select(key);
        }
    }

    public interface Misspelled extends BaseQuery {
        @Query(sql = "select value {%%} from test where id = {%id} and name = {%nmae}")
        String select(int id, String name) throws SQLException;
    }
}
