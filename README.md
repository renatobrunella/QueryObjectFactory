# QueryObjectFactory (QOF)

QueryObjectFactory is a lightweight JDBC library. You declare your SQL in annotations on an
interface, and at runtime QOF generates the bytecode for the implementation: the same
`PreparedStatement`/`ResultSet` code you would write by hand, with no reflection when queries run.

```java
public interface PersonQueries extends BaseQuery {

    @Query(sql = "select id {%%.id}, name {%%.name} from person where id = {%id}")
    Person getPerson(int id) throws SQLException;

    @Query(sql = "select id {%%.id}, name {%%.name} from person where name like {%pattern}")
    List<Person> findPersons(String pattern) throws SQLException;

    @Insert(sql = "insert into person (id, name) values ({%persons.id}, {%persons.name})")
    int[] insertPersons(List<Person> persons) throws SQLException;
}

PersonQueries queries = QueryObjectFactory.createQueryObject(PersonQueries.class);
queries.setConnection(connection);
Person person = queries.getPerson(42);
```

## Features

- Select, insert, update, delete and stored procedure calls (`@Query`, `@Insert`, `@Update`,
  `@Delete`, `@Call`).
- Maps parameters and results to primitives, wrappers, strings, dates, JavaBeans (including
  nested properties), constructors and static factory methods.
- Refer to method parameters by name (`{%id}`, `{%person.name}`) when compiling with
  `-parameters`, or by position (`{%1}`).
- Results as single values, `List`, `Set` or `Map`.
- Array parameters expand to `in` lists; collection parameters run as JDBC batches.
- Paging with database-specific SQL dialects (HSQLDB and Oracle included).
- Custom mapping adapters for your own types; optional adapters for yes/no booleans, enums,
  `BLOB` and `CLOB`.
- Session contexts, session runners and declarative transactions, with plain data sources or
  JNDI and container-managed transactions.
- Works in containers that share one copy of QOF between applications: generated classes and
  registrations are kept per class loader and released when the application is undeployed.

## Documentation

- **[Documentation Site](https://renatobrunella.github.io/QueryObjectFactory/):** browsable overview, User Manual, Release Notes, and Javadoc.
- **[User Manual](docs/USER_MANUAL.md):** all options, with examples.
- [Release Notes](RELEASE_NOTES.md): what's new in 2.0 and how to migrate from 1.x.
- [Javadoc](https://renatobrunella.github.io/QueryObjectFactory/apidocs/): API reference (also built locally with `mvn package` into `target/qof-<version>-javadoc.jar`).

## Requirements

- Java 17 or later (tested on 17, 21, 25 and 27).
- No runtime dependencies. ASM is bundled under a relocated package.

## Maven

```xml
<dependency>
    <groupId>uk.co.brunella.qof</groupId>
    <artifactId>qof</artifactId>
    <version>2.0.0</version>
</dependency>
```

The module name is `uk.co.brunella.qof`. To refer to parameters by name, compile your query
definitions with `-parameters` (`<parameters>true</parameters>` in the `maven-compiler-plugin`).

## Building

```
mvn clean package
```

This builds the jar, the sources jar and the javadoc jar, and runs the tests.

## License

QOF is licensed under the [GNU Lesser General Public License, version 3](https://opensource.org/licenses/lgpl-3.0.html).
