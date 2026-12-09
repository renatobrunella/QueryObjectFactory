package uk.co.brunella.qof;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AdapterRegistrationTest {

    @Test
    public void testRegistration() {
        assertFalse(QueryObjectFactory.isMapperRegistered("name"));
        QueryObjectFactory.registerMapper("name", new DynamicNameAdapter());
        assertTrue(QueryObjectFactory.isMapperRegistered("name"));
        QueryObjectFactory.unregisterMapper("name");
        assertFalse(QueryObjectFactory.isMapperRegistered("name"));
    }
}
