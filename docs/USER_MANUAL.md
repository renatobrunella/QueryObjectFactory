# QueryObjectFactory User Manual

This manual describes QueryObjectFactory (QOF) 2.0. It covers every option for defining
queries, mapping parameters and results, connections, paging, custom mapping adapters,
customizers, and sessions with transactions.

## Contents

1. [Getting started](#1-getting-started)
2. [Query definitions](#2-query-definitions)
3. [Annotations](#3-annotations)
4. [Definition syntax](#4-definition-syntax)
5. [Parameters](#5-parameters)
6. [Results](#6-results)
7. [Stored procedures and functions](#7-stored-procedures-and-functions)
8. [Connections](#8-connections)
9. [Fetch size and batch size](#9-fetch-size-and-batch-size)
10. [Paging and SQL dialects](#10-paging-and-sql-dialects)
11. [Mapping adapters](#11-mapping-adapters)
12. [Customizers](#12-customizers)
13. [Sessions and transactions](#13-sessions-and-transactions)
14. [Class loaders and generated classes](#14-class-loaders-and-generated-classes)
15. [Debugging](#15-debugging)
16. [Reference](#16-reference)

---

## 1. Getting started

### Requirements

- Java 17 or later.
- A JDBC driver for your database.

QOF bundles its only dependency (ASM) under a relocated package, so it adds nothing to your
class path.

### Maven

```xml
<dependency>
    <groupId>uk.co.brunella.qof</groupId>
    <artifactId>qof</artifactId>
    <version>2.0.0</version>
</dependency>
```

Compile your query definitions with the javac option `-parameters`, so that SQL can refer to
method parameters by name (see [Names or positions](#names-or-positions)):

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <configuration>
        <parameters>true</parameters>
    </configuration>
</plugin>
```

In Gradle: `tasks.withType(JavaCompile) { options.compilerArgs << '-parameters' }`.

On the module path, the module name is `uk.co.brunella.qof`:

```java
module my.app {
    requires java.sql;
    requires uk.co.brunella.qof;
}
```

### A first query object

```java
public class Person {
    private int id;
    private String name;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}

public interface PersonQueries extends BaseQuery {

    @Query(sql = "select id {%%.id}, name {%%.name} from person where id = {%id}")
    Person getPerson(int id) throws SQLException;

    @Insert(sql = "insert into person (id, name) values ({%person.id}, {%person.name})")
    void insertPerson(Person person) throws SQLException;
}

PersonQueries queries = QueryObjectFactory.createQueryObject(PersonQueries.class);
queries.setConnection(connection);
Person person = queries.getPerson(123);
```

At runtime, QOF generates a class that implements `PersonQueries` and returns an instance of
it. The generated code is the JDBC code you would otherwise write by hand: it prepares the
statement, sets the parameters, reads the result set and closes everything.

---

## 2. Query definitions

A *query definition* is an interface or an abstract class that declares annotated methods.

### Interfaces

The interface should extend `BaseQuery`. Every generated query object implements it, so
extending it gives you the connection, fetch size and batch size methods. Query methods should
declare `throws SQLException`.

```java
public interface PersonQueries extends BaseQuery {
    @Query(sql = "select name {%%} from person where id = {%id}")
    String getName(int id) throws SQLException;
}
```

### Abstract classes

An abstract class can mix generated methods with your own code. Annotated methods must be
`abstract` and either `public` or `protected`. The class must not be `final`.

```java
public abstract class PersonDao implements BaseQuery {

    @Query(sql = "select name {%%} from person where id = {%id}")
    protected abstract String selectName(int id) throws SQLException;

    public String getDisplayName(int id) throws SQLException {
        String name = selectName(id);
        return name == null ? "<unknown>" : name;
    }
}
```

The generated class has a constructor for each constructor of the abstract class. Arguments
passed to `createQueryObject` select the constructor:

```java
PersonDao dao = QueryObjectFactory.createQueryObject(PersonDao.class, "some", 42);
```

QOF uses the first constructor whose parameter types match the arguments. A `null` argument
matches any parameter type, and a primitive parameter matches its wrapper type. To pass a single `null` argument, use `new Object[] {null}`.

### Creating query objects

| Method | Description |
|--------|-------------|
| `QueryObjectFactory.createQueryObject(Class<T>)` | Creates an instance using the no-argument constructor. |
| `QueryObjectFactory.createQueryObject(Class<T>, Object...)` | Creates an instance using the matching constructor. |
| `QueryObjectFactory.createQueryObjectFromSuperClass(Class<T>, Class<S>, Object...)` | Implements a query definition interface in a subclass of another class (see below). |

`createQueryObjectFromSuperClass` keeps the query definition an interface, but the generated class
extends a superclass of your choice, for example a base class that provides `getConnection()`:

```java
PersonQueries queries = QueryObjectFactory.createQueryObjectFromSuperClass(
        PersonQueries.class, DataSourceDao.class, dataSource);
DataSourceDao dao = (DataSourceDao) queries;
```

The superclass must not be final. The arguments select one of its constructors.

The generated class is created once per query definition and cached. Creating further query
objects is cheap. Query objects are not thread-safe, because each holds its own connection,
fetch size and batch size. Use one query object per thread, or one per unit of work.

---

## 3. Annotations

| Annotation | Purpose | Allowed return types |
|------------|---------|----------------------|
| `@Query` | select statements | single value, bean, `List`, `Set`, `Map` (see [Results](#6-results)) |
| `@Insert` | insert statements | `void`, `int`; with collection parameters `void`, `int[]` |
| `@Update` | update statements | `void`, `int`; with collection parameters `void`, `int[]` |
| `@Delete` | delete statements | `void`, `int`; with collection parameters `void`, `int[]` |
| `@Call` | stored procedures and functions | `void`, single value, bean |

The `int` and `int[]` return values of insert, update and delete methods are the update counts.

### `@Query` attributes

| Attribute | Default | Description |
|-----------|---------|-------------|
| `sql` | (required) | SQL with embedded definitions. |
| `factoryClass` | `Object.class` (none) | Class declaring a public static factory method that creates result objects. |
| `factoryMethod` | `""` | Name of the static factory method in `factoryClass`. |
| `collectionClass` | `Object.class` (customizer's choice) | Concrete collection class for `List`, `Set` or `Map` results. It must not be an interface or abstract, and it must be assignable to the return type. |
| `collectionInitialCapacity` | `0` (default capacity) | Initial capacity of the result collection. A value other than 0 requires a constructor that takes an `int`. |

### `@Call` attributes

| Attribute | Default | Description |
|-----------|---------|-------------|
| `sql` | (required) | JDBC call escape syntax with embedded definitions. |
| `factoryClass` | `Object.class` | As for `@Query`. |
| `factoryMethod` | `""` | As for `@Query`. |

`@Insert`, `@Update` and `@Delete` have only `sql`.

---

## 4. Definition syntax

Definitions are written in curly braces inside the SQL. QOF removes them before passing the
statement to JDBC:

- A parameter definition becomes a `?` placeholder.
- A result definition is removed (for callable statements, it becomes a `?`).

```
select id {%%.id}, name {%%.name} from person where id = {%id}
```

is executed as

```
select id, name from person where id = ?
```

### Parameter definitions

| Form | Meaning |
|------|---------|
| `{%name}` | Method parameter called `name`. |
| `{%1}` | Method parameter 1 (parameters are numbered from 1). |
| `{%person.field}` | Property `field` of the bean parameter `person`, read with `getField()`. |
| `{%person.a.b.c}` | Nested properties, up to 5 levels: `getA().getB().getC()`. |
| `{type%name}` | Explicit mapping type, for example `{string%name}` or `{yesno%active}`. |
| `{%names#sep#}` | Separator for array parameters (see [In lists](#arrays-in-lists)). The default is `,`. |

Wherever a parameter name can be used, a position works too: `{%1.field}`, `{string%2}`, and so on.

#### Names or positions

Parameter names make the SQL easier to read, and they don't break when parameters are
reordered. They require the query definition to be compiled with `-parameters` (see
[Maven](#maven)); otherwise Java doesn't keep the names. Without `-parameters`, creating the query
object fails with a `ValidationException` that says so. Use positions (`{%1}`) for code you can't
compile with `-parameters`. You can mix both styles, even within one statement.

```java
@Query(sql = "select id {%%.id}, name {%%.name} from person where city = {%city} and age >= {%minAge}")
List<Person> find(String city, int minAge) throws SQLException;

// the same with positions
@Query(sql = "select id {%%.id}, name {%%.name} from person where city = {%1} and age >= {%2}")
List<Person> find(String city, int minAge) throws SQLException;
```

A misspelled name is reported when the query object is created, together with the method's
parameter names.

### Result definitions

| Form | Meaning |
|------|---------|
| `{%%}` | The column maps to the method's return value (or the collection element). |
| `{%%.field}` | The column maps to property `field` of the result bean, set with `setField(...)`. |
| `{%%*}` | The column is the key of a returned `Map`. |
| `{type%%1}` | The column is constructor parameter 1 of the result object (or factory method argument 1). The type is required. |
| `{type%%}` | Explicit mapping type, for example `{int%%}` or `{yesno%%.active}`. |

Several definitions for the same column are separated by commas. For example, `{%%.id,%%*}`
sets the `id` property and also uses the column as the map key.

### Mapping types

If you omit the type, QOF derives it from the Java type. Specify a type when the Java type is
ambiguous (for example a constructor parameter), or to use a custom adapter.

| Type name | Java types |
|-----------|-----------|
| `string` | `String` |
| `char` | `char`, `Character` |
| `boolean` | `boolean`, `Boolean` |
| `byte` | `byte`, `Byte` |
| `short` | `short`, `Short` |
| `int`, `integer` | `int`, `Integer` |
| `long` | `long`, `Long` |
| `float` | `float`, `Float` |
| `double` | `double`, `Double` |
| `date` | `java.util.Date` as SQL `DATE` |
| `time` | `java.util.Date` as SQL `TIME` |
| `timestamp` | `java.util.Date` as SQL `TIMESTAMP` |

All three date types handle `java.util.Date`, so always name the one you want:
`{timestamp%since}`, `{date%%.birthday}`.

Custom and optional adapters add more type names (see [Mapping adapters](#11-mapping-adapters)).

### Partial definitions

A Java object can span more than one column or parameter, for example a name stored as first
and last name. Append `@part` (numbered from 1) to each definition. The adapter receives all
parts together.

```
insert into person (id, first_name, last_name) values ({%id}, {name%fullName@1}, {name%fullName@2})
```

If one statement has several partial definitions of the same type, add a group name in square
brackets to tell them apart:

```
select width {measurement%%.width@1[width]}, width_unit {measurement%%.width@2[width]},
       height {measurement%%.height@1[height]}, height_unit {measurement%%.height@2[height]}
from product
```

---

## 5. Parameters

### Simple values and beans

```java
@Query(sql = "select name {%%} from person where id = {%id} and status = {%status}")
List<String> find(int id, String status) throws SQLException;

@Update(sql = "update person set name = {%person.name} where id = {%person.id}")
int update(Person person) throws SQLException;

@Query(sql = "select id {%%} from person where city = {%template.address.city}")
List<Integer> findByCity(Person template) throws SQLException;
```

`null` values are passed as SQL `NULL`.

### Arrays: in lists

An array parameter expands to one placeholder per element. This is the way to write `in`
clauses:

```java
@Query(sql = "select name {%%} from person where id in ({%ids})")
List<String> findByIds(int[] ids) throws SQLException;

@Query(sql = "select value {%%} from test where x in ({%beans.id})")
List<String> findByBeans(TestBean[] beans) throws SQLException;
```

With `ids = {1, 2, 3}`, the statement becomes `... where id in (?,?,?)`.

To repeat a longer expression instead of a single placeholder, give a separator between `#`
characters:

```java
@Query(sql = "select name {%%} from person where (name like {%patterns# or name like #})")
List<String> findByPatterns(String[] patterns) throws SQLException;
// ... where (name like ? or name like ? or name like ?)
```

### Collections: one statement per element

A `List` or `Set` parameter on an insert, update, delete or call method runs the statement once
for each element. JDBC batches are used (see [Batch size](#9-fetch-size-and-batch-size)).

```java
@Insert(sql = "insert into person (id, name) values ({%persons.id}, {%persons.name})")
int[] insertPersons(List<Person> persons) throws SQLException;

@Insert(sql = "insert into person (id, name) values ({%ids}, {%names})")
void insertPersons(List<Integer> ids, List<String> names) throws SQLException;
```

If more than one parameter is a collection, the collections are iterated in parallel. Arrays
and collections can be combined: the array becomes an in list in each execution.

```java
@Update(sql = "update test set value = {%values} where id in ({%ids})")
void updateCollection(List<String> values, int[] ids) throws SQLException;
```

---

## 6. Results

### Single values and beans

```java
@Query(sql = "select count(*) {%%} from person")
int count() throws SQLException;

@Query(sql = "select name {%%} from person where id = {%id}")
String getName(int id) throws SQLException;

@Query(sql = "select id {%%.id}, name {%%.name} from person where id = {%id}")
Person getPerson(int id) throws SQLException;
```

How a method with a single-value return type handles the result set:

| Result set | Primitive return type (`int`, …) | Object return type (`Integer`, `String`, bean, …) |
|------------|----------------------------------|-----------------------------------------------------|
| no rows | `SQLException("Empty result set returned")` | `null` |
| one row | the value | the value |
| more than one row | `SQLException("More than one result in result set")` | same exception |

Bean classes need a public no-argument constructor (unless you use constructor mappings or a
factory method) and public setters for the mapped properties.

### Collections

```java
@Query(sql = "select id {%%.id}, name {%%.name} from person order by name")
List<Person> listPersons() throws SQLException;

@Query(sql = "select distinct city {%%} from address")
Set<String> listCities() throws SQLException;

@Query(sql = "select id {%%.id,%%*}, name {%%.name} from person")
Map<Integer, Person> mapPersons() throws SQLException;

@Query(sql = "select id {%%*}, name {%%} from person")
Map<Integer, String> mapNames() throws SQLException;
```

- **Collection classes:** by default, `ArrayList`, `HashSet` and `HashMap`. To change them, use
  `collectionClass` per method or a [customizer](#12-customizers) globally:

  ```java
  @Query(sql = "select name {%%} from person order by name",
         collectionClass = LinkedList.class, collectionInitialCapacity = 0)
  List<String> names() throws SQLException;
  ```

- **Map keys:** the key type must be a simple value type or a type handled by a custom mapping
  adapter.

### Constructor mappings

Use `{type%%n}` to pass columns to a constructor instead of setters. Constructor and setter
mappings can be combined.

```java
public class Person {
    public Person(int id, String name) { ... }
    public void setEmail(String email) { ... }
}

@Query(sql = "select id {int%%1}, name {string%%2}, email {%%.email} from person")
List<Person> listPersons() throws SQLException;
```

### Static factory methods

`factoryClass` and `factoryMethod` create result objects with a public static method instead of
a constructor. Constructor mappings become the method's arguments. The factory class can be a
class or an interface.

```java
public class PersonFactory {
    public static Person create(int id, String name) { ... }
}

@Query(sql = "select id {int%%1}, name {string%%2} from person",
       factoryClass = PersonFactory.class, factoryMethod = "create")
List<Person> listPersons() throws SQLException;
```

---

## 7. Stored procedures and functions

`@Call` uses the JDBC escape syntax. Result definitions in a call become output parameters.

```java
// function result
@Call(sql = "{ {%%} = call number_of_persons({%city}) }")
int numberOfPersons(String city) throws SQLException;

// procedure with input parameters only
@Call(sql = "{ call archive_person({%id}) }")
void archive(int id) throws SQLException;

// output parameters mapped to a bean
@Call(sql = "{ call get_person({%id}, {%%.name}, {%%.email}) }")
Person getPerson(int id) throws SQLException;

// in/out parameter: parameter and result definition in one pair of braces
@Call(sql = "{ call increment({%value,%%}) }")
int increment(int value) throws SQLException;
```

An in/out definition is `{parameter definition,result definition}` or
`{result definition,parameter definition}`, for example `{%value,%%}` or `{int %%.id,int %id}`.

---

## 8. Connections

### Setting a connection

By default, the generated query object stores the connection passed to `setConnection`:

```java
queries.setConnection(connection);
```

Calling a query method without a connection throws `SQLException("Connection was not set")`. QOF never closes the
connection; that is your responsibility. QOF closes every statement and result set it opens,
including when an exception occurs.

### Providing connections yourself

An abstract-class query definition can implement the connection methods itself, for example to
take connections from a pool:

```java
public abstract class PersonDao implements BaseQuery {

    private final DataSource dataSource;

    protected PersonDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public Connection getConnection() {
        try {
            return dataSource.getConnection();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public void ungetConnection(Connection connection) {
        try {
            connection.close();
        } catch (SQLException ignored) {
        }
    }

    @Query(sql = "select name {%%} from person where id = {%id}")
    public abstract String getName(int id) throws SQLException;
}
```

How the connection methods behave:

- Each query method calls `getConnection()` before the statement and `ungetConnection(connection)`
  afterwards, including when an exception occurs.
- If the class implements `getConnection()` but not `setConnection`, the generated
  `setConnection` throws a `RuntimeException`.
- If `ungetConnection` isn't implemented, the generated one does nothing.

### `postGetConnection` hook

If an abstract-class query definition declares a method
`protected void postGetConnection(Connection connection)`, each query method calls it right
after obtaining the connection. One use is preparing the connection, for example setting the
schema.

### Session contexts

`@UseSessionContext` makes the query object take its connection from a session context. See
[Sessions and transactions](#13-sessions-and-transactions).

---

## 9. Fetch size and batch size

| Setting | Methods | Default | Effect |
|---------|---------|---------|--------|
| Fetch size | `getFetchSize()`, `setFetchSize(int)` | 100 | Passed to `Statement.setFetchSize` for select queries. |
| Batch size | `getBatchSize()`, `setBatchSize(int)` | 100 | Number of statements per JDBC batch for methods with collection parameters. 0 or less disables batching. |

A query definition can change the defaults with constants:

```java
public interface PersonQueries extends BaseQuery {
    int DEFAULT_FETCH_SIZE = 500;
    int DEFAULT_BATCH_SIZE = 1000;
    ...
}
```

---

## 10. Paging and SQL dialects

A query definition that also extends `Paging` gets paging for its query methods. Paging needs an
SQL dialect, which you set before creating the query object:

```java
public interface PersonQueries extends BaseQuery, Paging {
    @Query(sql = "select id {%%.id}, name {%%.name} from person order by name")
    List<Person> listPersons() throws SQLException;
}

QueryObjectFactory.setSQLDialect(new OracleDialect());
PersonQueries queries = QueryObjectFactory.createQueryObject(PersonQueries.class);
queries.setConnection(connection);

queries.setFirstResult(10);     // zero-based offset
queries.setMaxResults(20);      // page size
List<Person> page = queries.listPersons();   // rows 11 to 30
```

How the paging settings behave:

- They apply to the next query method call only. Both values are reset to 0 afterwards.
- With both values 0, the query runs without paging.
- With only `setFirstResult`, all rows from that offset onwards are returned.
- Use an `order by` clause so that pages are well-defined.

### Built-in dialects

| Dialect | Database | Technique |
|---------|----------|-----------|
| `HSQLDbDialect` | HSQLDB | `select top ?` / `select limit ? ?` |
| `OracleDialect` | Oracle | `rownum` |
| `DefaultDialect` | (default) | Supports no paging. Creating a query object that extends `Paging` fails. |

For another database, implement `uk.co.brunella.qof.dialect.SQLDialect`. It has four methods:

| Method | Description |
|--------|-------------|
| `getLimitString(String sql, boolean hasOffset)` | Rewrites the SQL to add the limit and offset placeholders. |
| `limitParametersBeforeQueryParameters()` | `true` if the paging placeholders come before the query's own placeholders. |
| `limitOffsetFirst()` | `true` if the offset placeholder comes before the limit placeholder. |
| `limitAddOffset()` | `true` if the limit value must be `offset + maxResults` (an end row number rather than a count). |

Like customizers, dialects are registered for the class loader of the caller (see
[Class loaders](#14-class-loaders-and-generated-classes)).

---

## 11. Mapping adapters

Mapping adapters convert between JDBC columns or parameters and Java types. They are
registered under a type name, which is then used in definitions such as `{yesno%%.active}`.

### Built-in optional adapters

These adapters are part of QOF but must be registered before use.

| Adapter | Registration | Type name | Maps |
|---------|--------------|-----------|------|
| `BooleanAdapter` | `BooleanAdapter.registerYesNo()` | `yesno` | `"Y"`/`"N"` ⇄ `boolean`/`Boolean` (case-insensitive, `NULL` allowed) |
| `BooleanAdapter` | `BooleanAdapter.register(name, trueString, falseString, caseSensitive, allowNull)` | your choice | Any pair of strings ⇄ `boolean`/`Boolean`. A `null` false string maps `false` to SQL `NULL`. |
| `EnumerationAdapter` | `EnumerationAdapter.register()` | `enum` | `VARCHAR` ⇄ enum, using `name()` and `valueOf(String)` |
| `EnumerationAdapter` | `EnumerationAdapter.register(name, toStringMethod, fromStringMethod)` | your choice | `VARCHAR` ⇄ enum, using the given instance method and static method |
| `BlobAdapter` | `BlobAdapter.register()` | `blob` | `BLOB` ⇄ `byte[]` |
| `ClobAdapter` | `ClobAdapter.register()` | `clob` | `CLOB` ⇄ `String` |
| all four | `CommonAdapterRegistrar.registerCommonAdapters()` | `blob`, `clob`, `enum`, `yesno` | |

```java
CommonAdapterRegistrar.registerCommonAdapters();

public interface ProductQueries extends BaseQuery {
    @Query(sql = "select id {%%.id}, active {yesno%%.active}, color {enum%%.color} from product")
    List<Product> listProducts() throws SQLException;

    @Insert(sql = "insert into document (id, content) values ({%id}, {clob%content})")
    void insertDocument(int id, String content) throws SQLException;
}
```

### Registration scope

- **Global:** the no-argument `register()` methods and `CommonAdapterRegistrar` register
  adapters globally. They are visible to every query definition.
- **Per class loader:** `QueryObjectFactory.registerMapper(name, adapter)` and the `register`
  methods that take a type name register for the caller's class loader. They are visible only to
  query definitions loaded by that class loader.

Two applications in one container can therefore register different adapters under the same name.

| Method | Description |
|--------|-------------|
| `QueryObjectFactory.registerMapper(String type, MappingAdapter adapter)` | Registers an adapter. Fails with `ValidationException` if the type name is already registered in this scope. |
| `QueryObjectFactory.unregisterMapper(String type)` | Removes an adapter registered by this class loader. |
| `QueryObjectFactory.isMapperRegistered(String type)` | Checks the caller's class loader only (not global adapters). |

Register adapters before creating the query objects that use them. Changes don't affect query
object classes that already exist.

### Writing a dynamic mapping adapter

A `DynamicMappingAdapter` is an object that the generated code calls at runtime. It is the
easiest kind of adapter to write.

```java
public class NameAdapter implements DynamicMappingAdapter {

    public Set<Class<?>> getTypes() {
        return Set.of(Name.class);          // Java types this adapter handles
    }

    public int getNumberOfColumns() {
        return 2;                           // columns/parameters per value (see partial definitions)
    }

    public Object get(ResultSet rs, int[] indexes) throws SQLException {
        return new Name(rs.getString(indexes[0]), rs.getString(indexes[1]));
    }

    public Object get(ResultSet rs, String[] columns) throws SQLException {
        return new Name(rs.getString(columns[0]), rs.getString(columns[1]));
    }

    public Object get(CallableStatement cs, int[] indexes) throws SQLException {
        return new Name(cs.getString(indexes[0]), cs.getString(indexes[1]));
    }

    public void set(PreparedStatement ps, Object value, int[] indexes) throws SQLException {
        Name name = (Name) value;
        ps.setString(indexes[0], name == null ? null : name.getFirst());
        ps.setString(indexes[1], name == null ? null : name.getLast());
    }

    public void registerOutputParameter(CallableStatement cs, int[] indexes) throws SQLException {
        cs.registerOutParameter(indexes[0], Types.VARCHAR);
        cs.registerOutParameter(indexes[1], Types.VARCHAR);
    }
}

QueryObjectFactory.registerMapper("name", new NameAdapter());

@Query(sql = "select first_name {name%%.name@1}, last_name {name%%.name@2} from person")
List<Person> listPersons() throws SQLException;
```

### Writing a generator mapping adapter

A `GeneratorMappingAdapter` emits bytecode directly into the generated method, so there is no
call overhead at runtime. It works with QOF's ASM-based code generation API,
`uk.co.brunella.qof.codegen.MethodGenerator` and `Local`. Use the built-in adapters
(`BooleanAdapter`, `ClobAdapter`) as templates.

---

## 12. Customizers

A `Customizer` controls how query object classes are generated. Set one before creating query
objects:

```java
QueryObjectFactory.setCustomizer(new MyCustomizer());
QueryObjectFactory.setDefaultCustomizer();   // back to the default
```

| Method | Default (`DefaultCustomizer`) | Description |
|--------|-------------------------------|-------------|
| `getListType()` | `ArrayList` | Implementation class for `List` results. |
| `getSetType()` | `HashSet` | Implementation class for `Set` results. |
| `getMapType()` | `HashMap` | Implementation class for `Map` results. |
| `getClassName(Class<?>)` | `<definition class name>$Impl` | Name of the generated class. |
| `getConnectionFactoryCustomizer(Class<?>)` | Session context customizer if `@UseSessionContext` is present, otherwise one that stores the connection in a field | Generates `getConnection`, `setConnection` and `ungetConnection`. |

The `Type` used by customizers and generator mapping adapters is ASM's `Type`. In the published
jar, ASM is relocated, so import `uk.co.brunella.qof.shaded.asm.Type`. The easiest way to write a
customizer is to extend `DefaultCustomizer` and override what you need:

```java
public class LinkedListCustomizer extends DefaultCustomizer {
    @Override
    public Type getListType() {
        return Type.getType(LinkedList.class);
    }
}
```

What the generated class name changes:

- **Same package as the query definition:** the class is defined in the query definition's
  class loader and can access package-private members.
- **Another package:** the class goes into a child class loader of the query definition's class
  loader. It can then access only public members.

Customizers are registered for the caller's class loader and only affect query object classes
generated after the call.

---

## 13. Sessions and transactions

The `uk.co.brunella.qof.session` package manages connections and transactions per thread. It
works with a plain `DataSource` or a JNDI data source in an application server.

### Session contexts

A session context provides a session for each thread. Each session has one connection and one
transaction. Contexts are identified by name; the methods without a name use the default
context.

```java
// configure once at startup
SessionContextFactory.setDataSource("PERSON_CONTEXT", dataSource);

// use
SessionContext ctx = SessionContextFactory.getContext("PERSON_CONTEXT");
ctx.startSession();
try {
    ctx.getUserTransaction().begin();
    Connection connection = ctx.getConnection();
    // ... work with the connection or with query objects
    ctx.getUserTransaction().commit();
} catch (Exception e) {
    ctx.getUserTransaction().rollback();
    throw e;
} finally {
    ctx.stopSession();
}
```

Configuration methods on `SessionContextFactory` (each also exists without the context name, for
the default context):

| Method | Description |
|--------|-------------|
| `setDataSource(name, DataSource)` | Uses a data source; commit and rollback happen on the JDBC connection. |
| `setJndiDataSource(name, jndiName, jndiProperties, TransactionManagementType)` | Looks the data source up in JNDI whenever a session starts. `BEAN`: QOF commits and rolls back. `CONTAINER`: the container does. `NONE` is treated as `BEAN`. |
| `setSessionConnectionHandler(name, handler)` | Customizes how connections are obtained and released. `null` restores the default handler. |
| `setAutoCommitPolicy(name, boolean)` | Whether auto-commit is switched off on new connections. Ignored with a custom connection handler and for container-managed transactions. |
| `getContext(name)` | Returns the context, creating it on first use. |
| `removeContext(name)` | Removes the context. |

### Query objects with session contexts

`@UseSessionContext` on a query definition makes `getConnection()` return the connection of the
current thread's session in the named context:

```java
@UseSessionContext(name = "PERSON_CONTEXT")
public interface PersonQueries extends BaseQuery {
    @Query(sql = "select id {%%.id}, name {%%.name} from person where id = {%id}")
    Person getPerson(int id) throws SQLException;
}
```

You don't call `setConnection` on such a query object. Its methods must run inside a session.

### Session runners

Session runners run code in a session: they start (or join) the session, run your code, commit
on success, and roll back on failure.

```java
// PersonQueries is annotated with @UseSessionContext(name = "PERSON_CONTEXT") and declares
// int[] updatePersons(List<Person> persons)
TransactionRunnable<Integer> runnable = (connection, arguments) -> {
    PersonQueries queries = QueryObjectFactory.createQueryObject(PersonQueries.class);
    @SuppressWarnings("unchecked")
    List<Person> persons = (List<Person>) arguments[0];
    return queries.updatePersons(persons).length;
};

// static helpers
Integer count = DefaultSessionRunner.execute(runnable, "PERSON_CONTEXT", personList);

// or as an object
Integer count2 = new DefaultSessionRunner<>(runnable, "PERSON_CONTEXT").execute(personList);

// retry up to 3 times, waiting 500 ms before each retry
Integer count3 = new RetrySessionRunner<>(runnable, "PERSON_CONTEXT", 3, 500L).execute(personList);
```

How failures are handled:

- An exception thrown by the runnable rolls the transaction back and is rethrown, wrapped in a
  `SystemException`.
- If the transaction was marked rollback-only, it is rolled back, but the result is still
  returned.
- `RetrySessionRunner` retries attempts that fail with a `SystemException` and rethrows the last
  exception.

`DefaultSessionRunner` has static `execute`, `executeBeanManaged` and `executeContainerManaged`
methods. Each accepts an optional context name and an optional `SessionPolicy`.

### `@UseDefaultSessionRunner`

Annotate a query method with `@UseDefaultSessionRunner` to run each call in a session
automatically. The query definition must also have `@UseSessionContext`.

```java
@UseSessionContext(name = "PERSON_CONTEXT")
public interface PersonQueries extends BaseQuery {

    @UseDefaultSessionRunner
    @Query(sql = "select id {%%.id}, name {%%.name} from person where id = {%id}")
    Person getPerson(int id) throws SQLException;

    @UseDefaultSessionRunner(sessionPolicy = SessionPolicy.MUST_START_NEW_SESSION,
                             transactionManagementType = TransactionManagementType.BEAN)
    @Update(sql = "update person set name = {%name} where id = {%id}")
    int rename(int id, String name) throws SQLException;
}
```

| Attribute | Default | Values |
|-----------|---------|--------|
| `sessionPolicy` | `CAN_JOIN_EXISTING_SESSION` | see below |
| `transactionManagementType` | `NONE` | `NONE` (the context's default), `BEAN`, `CONTAINER` |

### Session policies

| Policy | Behaviour |
|--------|-----------|
| `CAN_JOIN_EXISTING_SESSION` | Joins the thread's running session, or starts a new one. |
| `MUST_START_NEW_SESSION` | Starts a new session; `IllegalStateException` if one is running. |
| `MUST_JOIN_EXISTING_SESSION` | Joins the running session; `IllegalStateException` if none is running. |

In a joined session, only the participant that started the session ends the transaction:

- `begin` and `commit` have no effect for the other participants.
- `rollback` marks the transaction rollback-only.
- The connection is closed when the participant that started the session stops it.

---

## 14. Class loaders and generated classes

QOF works in containers where several applications share one copy of QOF:

- **Where generated classes go:** a generated class is defined in the class loader of its query
  definition. If the customizer chooses another package, it goes into a child class loader.
- **Per-class-loader settings:** customizers, SQL dialects and adapters registered with type
  names apply only to the class loader of the code that registers them.
- **Releasing state:** QOF holds no strong references to application classes. When an
  application is undeployed, its class loader, its generated classes and its registrations can be
  garbage-collected.

Generated classes are cached per query definition. Class generation is thread-safe: if two
threads request the same query object class at the same time, one generates it and the other
waits.

---

## 15. Debugging

### Dumping generated classes

Set the system property `qof.debugLocation` to a directory, and QOF writes every generated class
there as `<package path>/<Class>.class`. It also writes a `.map` file describing the mappings of
each query object. The old property name `cglib.debugLocation` also works.

```
java -Dqof.debugLocation=/tmp/qof-classes ...
```

The class files can be inspected with `javap -c -p` or decompiled with a Java decompiler.

### Debug information

Generated methods contain parameter and local variable names (`connection`,
`preparedStatement`, `resultSet`, …), so debuggers and decompilers show meaningful names.
Parameter names are also available through reflection (`java.lang.reflect.Parameter`). Line
numbers are not included.

Parameter names of query methods come from the query definition. They are available only if it
is compiled with `-parameters`; otherwise they appear as `arg0`, `arg1`, …. `-parameters` is also
required for parameter references by name (`{%name}`).

### Common errors

| Error | Cause |
|-------|-------|
| `SqlParserException` when creating a query object | Invalid definition syntax in the SQL. |
| `ValidationException` when creating a query object | A definition doesn't match the method, for example an unknown parameter name, a missing setter or an unsupported return type. |
| `ValidationException: … parameter names are not available …` | The SQL uses parameter names, but the query definition wasn't compiled with `-parameters`. |
| `SQLException: Connection was not set` | A query method was called before `setConnection`. |
| `RuntimeException: Not supported` when creating a query object | The query definition extends `Paging`, but no SQL dialect was set. |
| `SQLException: Empty result set returned` | No row for a method with a primitive return type. Use the wrapper type to get `null`. |
| `SQLException: More than one result in result set` | Several rows for a method with a single-value return type. |

---

## 16. Reference

### System properties

| Property | Description |
|----------|-------------|
| `qof.debugLocation` | Directory to write generated classes to. |
| `cglib.debugLocation` | Old name for `qof.debugLocation`. |

### Static configuration methods

| Method | Scope |
|--------|-------|
| `QueryObjectFactory.setCustomizer(Customizer)` / `setDefaultCustomizer()` | caller's class loader |
| `QueryObjectFactory.setSQLDialect(SQLDialect)` | caller's class loader |
| `QueryObjectFactory.registerMapper(String, MappingAdapter)` / `unregisterMapper(String)` | caller's class loader |
| `BooleanAdapter.registerYesNo()`, `EnumerationAdapter.register()`, `BlobAdapter.register()`, `ClobAdapter.register()`, `CommonAdapterRegistrar.registerCommonAdapters()` | global |
| `BooleanAdapter.register(...)`, `EnumerationAdapter.register(name, ...)`, `BlobAdapter.register(name)`, `ClobAdapter.register(name)` | caller's class loader |
| `SessionContextFactory.*` | global, by context name |

### Packages

| Package | Contents |
|---------|----------|
| `uk.co.brunella.qof` | `QueryObjectFactory`, `BaseQuery`, `Paging`, annotations |
| `uk.co.brunella.qof.adapter` | mapping adapter interfaces and built-in adapters |
| `uk.co.brunella.qof.customizer` | customizers |
| `uk.co.brunella.qof.dialect` | SQL dialects |
| `uk.co.brunella.qof.session` | session contexts, session runners, transactions |
| `uk.co.brunella.qof.exception` | `SqlParserException`, `ValidationException` |
| `uk.co.brunella.qof.codegen` | code generation API for generator mapping adapters |

The Javadoc has the full API documentation.
