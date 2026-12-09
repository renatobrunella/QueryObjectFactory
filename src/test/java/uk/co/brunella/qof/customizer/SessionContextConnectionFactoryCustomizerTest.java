package uk.co.brunella.qof.customizer;

import org.hsqldb.jdbc.JDBCDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import uk.co.brunella.qof.BaseQuery;
import uk.co.brunella.qof.Query;
import uk.co.brunella.qof.QueryObjectFactory;
import uk.co.brunella.qof.session.SessionContext;
import uk.co.brunella.qof.session.SessionContextFactory;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

public class SessionContextConnectionFactoryCustomizerTest {

    @AfterEach
    public void tearDown() {
        QueryObjectFactory.setDefaultCustomizer();
        SessionContextFactory.removeContext();
    }

    @Test
    public void testWithoutUseSessionContextUsesDefaultContext() throws Exception {
        QueryObjectFactory.setCustomizer(new AlwaysSessionContextCustomizer());
        JDBCDataSource dataSource = new JDBCDataSource();
        dataSource.setDatabase("jdbc:hsqldb:mem:sessionContextCustomizer");
        dataSource.setUser("sa");
        dataSource.setPassword("");
        SessionContextFactory.removeContext();
        SessionContextFactory.setDataSource(dataSource);

        Queries queries = QueryObjectFactory.createQueryObject(Queries.class);
        SessionContext context = SessionContextFactory.getContext();
        context.startSession();
        try {
            assertSame(context.getConnection(), queries.getConnection());
        } finally {
            context.stopSession();
        }
    }

    public static class AlwaysSessionContextCustomizer extends DefaultCustomizer {
        @Override
        public ConnectionFactoryCustomizer getConnectionFactoryCustomizer(Class<?> queryDefinitionClass) {
            return new SessionContextConnectionFactoryCustomizer();
        }
    }

    // no @UseSessionContext
    public interface Queries extends BaseQuery {
        @Query(sql = "select id {%%} from test")
        int select() throws SQLException;
    }
}
