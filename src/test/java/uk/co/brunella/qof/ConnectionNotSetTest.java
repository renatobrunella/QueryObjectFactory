package uk.co.brunella.qof;

import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

public class ConnectionNotSetTest {

    @Test
    public void testNoConnection() {
        Queries dao = QueryObjectFactory.createQueryObject(Queries.class);
        try {
            dao.select();
            fail("Should throw exception");
        } catch (SQLException e) {
            assertEquals("Connection was not set", e.getMessage());
        } catch (Exception e) {
            fail("Invalid exception " + e);
        }
    }

    public interface Queries extends BaseQuery {

        @Query(sql = "select abc {%%} from test")
        String select() throws SQLException;
    }
}
