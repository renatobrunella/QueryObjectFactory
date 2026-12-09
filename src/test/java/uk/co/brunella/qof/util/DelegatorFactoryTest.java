package uk.co.brunella.qof.util;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DelegatorFactoryTest {

    private static boolean initializerCalled;

    @Test
    public void testDelegatorFactory() {
        initializerCalled = false;
        Person person = DelegatorFactory.create(Person.class, PersonFactory.class, "John", "Smith");
        assertFalse(initializerCalled);
        assertEquals("John Smith", person.toString());
        assertTrue(initializerCalled);
    }

    @Test
    public void testDelegatorFactory2() {
        initializerCalled = false;
        Person person1 = DelegatorFactory.create(Person.class, PersonFactory2.class, 1);
        Person person2 = DelegatorFactory.create(Person.class, PersonFactory2.class, 2);
        Person person3 = DelegatorFactory.create(Person.class, PersonFactory2.class, 3);
        assertFalse(initializerCalled);
        assertEquals("John Smith", person1.toString());
        assertTrue(initializerCalled);
        assertEquals("Peter Smithers", person2.toString());
        try {
            String thisShouldFail = person3.toString();
            fail("exception expected " + thisShouldFail);
        } catch (RuntimeException e) {
            assertEquals("wrong id", e.getMessage());
        }
    }

    @Test
    public void testDelegatorFactoryForJdkClass() {
        // generated class name starts with "$java.util" - defined in a child class loader
        initializerCalled = false;
        java.util.ArrayList<?> list = DelegatorFactory.create(java.util.ArrayList.class, ListFactory.class, "a");
        assertFalse(initializerCalled);
        assertEquals(1, list.size());
        assertTrue(initializerCalled);
        assertEquals("a", list.get(0));
        assertEquals(DelegatorFactory.class.getClassLoader(), list.getClass().getClassLoader().getParent());
    }

    @Test
    public void testConcurrentInitialization() throws Exception {
        SlowPersonFactory.calls.set(0);
        SlowPersonFactory.started = new CountDownLatch(1);
        Person person = DelegatorFactory.create(Person.class, SlowPersonFactory.class, "Jane", "Doe");
        AtomicReference<String> first = new AtomicReference<>();
        Thread initializer = new Thread(() -> first.set(person.toString()));
        initializer.start();
        assertTrue(SlowPersonFactory.started.await(10, TimeUnit.SECONDS));
        // initialization is in progress in the other thread - this call must wait for it
        assertEquals("Jane Doe", person.toString());
        initializer.join();
        assertEquals("Jane Doe", first.get());
        assertEquals(1, SlowPersonFactory.calls.get());
    }

    @Test
    public void testFailedInitializationIsRetried() {
        FlakyPersonFactory.calls = 0;
        Person person = DelegatorFactory.create(Person.class, FlakyPersonFactory.class, "Max", "Muster");
        RuntimeException e = assertThrows(RuntimeException.class, person::toString);
        assertEquals("first call fails", e.getMessage());
        assertEquals("Max Muster", person.toString());
        assertEquals("Max Muster", person.toString());
        assertEquals(2, FlakyPersonFactory.calls);
    }

    @Test
    public void testFactoryCallsDelegateeDuringInitialization() {
        Person person = DelegatorFactory.create(Person.class, SetterPersonFactory.class, "Anna", "Berg");
        assertEquals("Anna Berg", person.toString());
    }

    @Test
    public void testDifferentConstructorParameterTypes() {
        Person byId = DelegatorFactory.create(Person.class, OverloadedPersonFactory.class, 7);
        Person byName = DelegatorFactory.create(Person.class, OverloadedPersonFactory.class, "Lee");
        assertEquals("id 7", byId.toString());
        assertEquals("name Lee", byName.toString());
        assertNotSame(byId.getClass(), byName.getClass());
    }

    public static class SlowPersonFactory {
        static final AtomicInteger calls = new AtomicInteger();
        static volatile CountDownLatch started;

        @SuppressWarnings("unused")
        public static void initialize(Person person, String firstName, String lastName) throws InterruptedException {
            calls.incrementAndGet();
            started.countDown();
            Thread.sleep(300);
            person.firstName = firstName;
            person.lastName = lastName;
        }
    }

    public static class FlakyPersonFactory {
        static int calls;

        @SuppressWarnings("unused")
        public static void initialize(Person person, String firstName, String lastName) {
            if (calls++ == 0) {
                throw new RuntimeException("first call fails");
            }
            person.firstName = firstName;
            person.lastName = lastName;
        }
    }

    public static class SetterPersonFactory {
        @SuppressWarnings("unused")
        public static void initialize(Person person, String firstName, String lastName) {
            // calls the delegator's overridden methods during initialization
            person.setFirstName(firstName);
            person.setLastName(lastName);
        }
    }

    public static class OverloadedPersonFactory {
        @SuppressWarnings("unused")
        public static void initialize(Person person, Integer id) {
            person.setFirstName("id");
            person.setLastName(String.valueOf(id));
        }

        @SuppressWarnings("unused")
        public static void initialize(Person person, String name) {
            person.setFirstName("name");
            person.setLastName(name);
        }
    }

    public static class ListFactory {
        @SuppressWarnings("unused")
        public static void initialize(java.util.ArrayList<Object> list, String element) {
            list.add(element);
            DelegatorFactoryTest.initializerCalled = true;
        }
    }

    public static class Person {
        private String firstName;
        private String lastName;

        public void setFirstName(String firstName) {
            this.firstName = firstName;
        }

        public void setLastName(String lastName) {
            this.lastName = lastName;
        }

        public String toString() {
            return firstName + " " + lastName;
        }
    }

    public static class PersonFactory {
        @SuppressWarnings("unused")
        public static void initialize(Person person, String firstName, String lastName) {
            person.firstName = firstName;
            person.lastName = lastName;
            DelegatorFactoryTest.initializerCalled = true;
        }
    }

    public static class PersonFactory2 {
        @SuppressWarnings("unused")
        public static void initialize(Person person, Integer id) {
            if (id == 1) {
                person.firstName = "John";
                person.lastName = "Smith";
            } else if (id == 2) {
                person.firstName = "Peter";
                person.lastName = "Smithers";
            } else {
                throw new RuntimeException("wrong id");
            }
            DelegatorFactoryTest.initializerCalled = true;
        }
    }
}
