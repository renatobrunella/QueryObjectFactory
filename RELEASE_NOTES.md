# Release Notes

## 2.0.0 (unreleased)

QOF 2.0.0 moves to Java 17 and replaces the unmaintained cglib library with ASM's
`asm-commons`. It also fixes a connection leak in paged queries and class loader leaks,
and adds debug information to generated classes.

This is a major release because the code generation API used by custom adapters and
customizers has changed. Users of `@Query`, `@Insert`, `@Update`, `@Delete` and `@Call`
annotations who don't implement their own `GeneratorMappingAdapter` or
`ConnectionFactoryCustomizer` don't need to change any code.

### Requirements

- **Java 17 or later** is required at runtime. Tested on Java 17, 21, 25 and 27.
- The jar declares the automatic module name `uk.co.brunella.qof` (1.x: derived as `qof`).
  On the module path, use `requires uk.co.brunella.qof;`.

### Breaking changes

#### cglib replaced by ASM `asm-commons`

The code generation classes from `net.sf.cglib.core` are replaced by classes in
`uk.co.brunella.qof.codegen`:

| 1.x (cglib)                    | 2.0                                                           |
|--------------------------------|---------------------------------------------------------------|
| `CodeEmitter`                  | `MethodGenerator` (extends ASM's `GeneratorAdapter`)          |
| `ClassEmitter`                 | `ClassGenerator`                                              |
| `Local`                        | `Local`                                                       |
| `Block`                        | `Block`                                                       |
| `Signature`                    | `org.objectweb.asm.commons.Method`                            |
| `Constants.ACC_*`              | `org.objectweb.asm.Opcodes`                                   |
| `Constants.V1_2`               | `ClassGenerator.CLASS_FILE_VERSION` (Java 17)                 |
| `CodeEmitter.ADD`, `EQ`, `NE`… | `MethodGenerator.ADD`, `EQ`, `NE`… (same values)              |

This affects these public interfaces:

- `GeneratorMappingAdapter`: all `generate…` methods now take `MethodGenerator` and `Local`.
- `ConnectionFactoryCustomizer`: all `emit…` methods now take `ClassGenerator`.

Method names follow ASM's `GeneratorAdapter` naming. The most common renames:

| cglib `CodeEmitter`               | `MethodGenerator`                       |
|-----------------------------------|-----------------------------------------|
| `load_this()`                     | `loadThis()`                            |
| `load_arg(i)` / `load_args()`     | `loadArg(i)` / `loadArgs()`             |
| `load_local(l)` / `store_local(l)`| `loadLocal(l)` / `storeLocal(l)`        |
| `make_local(type)`                | `makeLocal(type)` or `makeLocal(name, type)` |
| `make_label()`                    | `newLabel()`                            |
| `if_jump(mode, label)`            | `ifZCmp(mode, label)`                   |
| `if_icmp(mode, label)`            | `ifICmp(mode, label)`                   |
| `ifnull` / `ifnonnull`            | `ifNull` / `ifNonNull`                  |
| `invoke_interface` / `invoke_virtual` / `invoke_static` | `invokeInterface` / `invokeVirtual` / `invokeStatic` |
| `invoke_constructor`              | `invokeConstructor`                     |
| `new_instance` / `checkcast`      | `newInstance` / `checkCast`             |
| `getfield(name)` / `putfield(name)` | `getField(name)` / `putField(name)`   |
| `return_value()`                  | `returnValue()`                         |
| `throw_exception(type, msg)`      | `throwException(type, msg)`             |
| `athrow()` / `aconst_null()`      | `throwException()` / `aconstNull()`     |
| `begin_block()`                   | `beginBlock()`                          |
| `end_method()`                    | `endMethod()`                           |
| `ClassEmitter.begin_method(…)`    | `ClassGenerator.beginMethod(…)`         |
| `ClassEmitter.declare_field(…)`   | `ClassGenerator.declareField(…)`        |

Generated classes now use class file version 61 (Java 17) instead of 46 (Java 1.2):

- They contain stack map frames, which ASM computes. Custom `GeneratorMappingAdapter`s
  don't need to do anything for this.
- Static methods declared on interfaces are invoked correctly. Use
  `MethodGenerator.invokeStatic(owner, method, true)` for them in custom adapters.
- Classes with a static initializer no longer contain a `CGLIB$STATICHOOK<n>` method.
- Small negative constants use `bipush` instead of `ldc`.

As in 1.x, ASM is bundled in the QOF jar under the relocated package
`uk.co.brunella.qof.shaded.asm`. cglib is no longer bundled.

#### Protected `QueryObjectFactory` methods

The protected methods `registerMapper(ClassLoader, String, MappingAdapter)` and
`unregisterMapper(ClassLoader, String)` are now `registerMapper(Class<?> caller, …)` and
`unregisterMapper(Class<?> caller, …)`. They are only relevant for subclasses of
`QueryObjectFactory`, such as the delegators in custom adapters. Pass the class that
registers the adapter (or `null` for a global registration) instead of its class loader.

#### `DefineClassHelper.defineClass` signature

`uk.co.brunella.qof.util.DefineClassHelper.defineClass(String, byte[], ClassLoader)` is
now `defineClass(String, byte[], Class<?> neighbor)`.

The old implementation called `ClassLoader.defineClass` via reflection, which the Java
module system blocks since Java 16. Generated classes are now defined as follows:

- **Same package as the neighbor class (the normal case):** defined with
  `MethodHandles.Lookup.defineClass` in the neighbor's class loader.
- **Different package** (for example a custom `Customizer.getClassName()`, or delegators
  for `java.*` classes): defined in a child class loader of the neighbor's class loader.
  These classes can't be found by name through the parent class loader.
- Delegators for JDK classes (`DelegatorFactory.create(ArrayList.class, MyFactory.class, …)`)
  belong to the factory class and are defined in a child class loader of the factory's
  class loader. Previously the bootstrap class loader was used, which can't see the factory.

### Bug fixes

- **Connection leak in paged queries.** For query objects that implement `Paging`, the
  generated code only protected the "limit and offset" case with try/finally.
  - **Without paging** (`firstResult` and `maxResults` both 0): a failing
    `prepareStatement` didn't call `ungetConnection`.
  - **With limit only:** a failing `prepareStatement` didn't call `ungetConnection`, and
    a failing limit parameter left the statement open as well.
  - This bug was present in all 1.x versions.
- **Caller detection on Java 17+.** `CallStackIntrospector` used reflective access to
  `SecurityManager.getClassContext`, which fails on current Java versions. It now uses
  `StackWalker`. This is used when registering mappers, customizers and SQL dialects
  per class loader.
- **Class loader leaks.** Applications that use QOF from a shared class loader (for example
  a web application whose container provides QOF) could not be garbage collected after
  being undeployed. Mappers, customizers and SQL dialects registered per class loader, the
  cache of generated classes and the class loaders for generated classes are now held so
  they are released together with the application's class loader.
- **Protected constructors in abstract query classes.** The generated class copied the access
  modifiers of the superclass constructors, so query objects for abstract classes with only
  `protected` or package-private constructors could not be instantiated. Generated
  constructors are now always `public`, and private superclass constructors are skipped.
- **Delegator initialization was not thread-safe.** `DelegatorFactory` marked an object as
  initialized before calling the delegatee factory, so other threads could use a
  half-initialized object. A failed initialization was never retried either. Other threads now
  wait for the initialization to finish, and a failed initialization is retried on the next call.
- **Delegators with different constructor parameter types.** The delegator class was cached
  per delegatee and factory only, so a second `create` call with other parameter types failed.
  One class is now generated per combination of parameter types.
- **Paging with an offset only.** If `setFirstResult` was set but `setMaxResults` was not, the
  query was limited to 0 rows. All rows from the offset onwards are now returned.
- **`char` constructor parameters and session runner results.** `char` was missing from the
  boxing table: a `Character` argument didn't match a `char` constructor parameter, and a
  `@UseDefaultSessionRunner` method returning `char` produced invalid bytecode.
- **`SessionContextConnectionFactoryCustomizer` without `@UseSessionContext`.** When used by a
  custom customizer for a query definition without the annotation, it generated invalid
  bytecode. It now uses the default session context.
- **`SessionContextFactory`.** Configuring an existing context as the other kind (for example
  `setJndiDataSource` for a context created by `getContext` or `setDataSource`) failed with a
  `ClassCastException`; it now throws an `IllegalStateException` that explains the problem.
  `removeContext` is now synchronized like the other methods.
- **Interrupts.** `RetrySessionRunner` swallowed an interrupt during the delay between retries;
  it now stops retrying and restores the interrupt flag. `ClassGenerationCache` restores the
  interrupt flag after waiting for another thread to generate a class.
- **Delegator cache collisions.** Delegators for JDK classes were cached globally by class
  name, so two applications with equally named factory classes shared one delegator. They
  are now cached per factory class.

### Improvements

- **Parameter names.** SQL can refer to method parameters by name instead of position, for
  example `{%id}` or `{%person.address.city}`, when the query definition is compiled with
  `-parameters`. This worked for most names in 1.x, but is now complete and documented:
  - Single-letter names (`{%a}`) and names containing `$` are accepted. They used to fail with
    `SqlParserException`.
  - If the class was compiled without `-parameters`, the error says so. A misspelled name is
    reported with the method's parameter names. Before, both cases gave the same vague message.
  - Names work everywhere positions do: bean properties, arrays and separators, collection
    parameters, partial definitions, explicit types and in/out parameters of calls.
  - The user manual and README now use names in their examples.

- **`QueryObjectFactory.createQueryObjectFromSuperClass` is public.** It implements a query
  definition interface in a subclass of a class of your choice. It was package-private in 1.x,
  although `QueryObjectFactoryService` already offered it.

- **Debug information in generated classes.** Generated methods now include a
  `LocalVariableTable` with `this`, parameter names and local variable names
  (`connection`, `preparedStatement`, `resultSet`, `result`, …). Debuggers and decompilers
  show meaningful names.
  - Parameter names of query methods come from the query interface. They are only
    available if that code is compiled with `-parameters`; otherwise they appear as
    `arg0`, `arg1`, …
  - Parameter names are also written to the `MethodParameters` attribute, so
    `java.lang.reflect.Parameter.getName()` returns them for generated classes.
  - Custom `GeneratorMappingAdapter`s can name their locals with
    `MethodGenerator.makeLocal(name, type)`. The unnamed `makeLocal(type)` still works.
  - Line numbers are not included.
- **Class file dump.** The new system property `qof.debugLocation` writes each generated
  class to `<dir>/<package path>/<Class>.class`. The old name `cglib.debugLocation` still
  works.
  If a file can't be written, QOF prints a warning to stderr instead of failing.
  - Unlike cglib, it no longer writes `.asm` text files.

### Dependencies

| Dependency               | 1.x      | 2.0                 |
|--------------------------|----------|---------------------|
| `cglib:cglib`            | 3.2.12   | removed             |
| `org.ow2.asm:asm`        | 7.1      | 9.7.1               |
| `org.ow2.asm:asm-commons`| —        | 9.7.1 (new)         |
| `org.hsqldb:hsqldb` (test) | 2.4.1  | 2.7.4               |
| `junit:junit` (test)     | 4.12     | replaced by JUnit 5 |
| `org.junit.jupiter:junit-jupiter` (test) | — | 5.14.5 |

The QOF jar is smaller (about 470 KB, down from 660 KB).

### Build

- Compiles with `maven.compiler.release` 17; Maven plugins updated to current versions.
- Jenkins builds the release artifacts on JDK 17 (`maven:3.9-eclipse-temurin-17`) and
  also runs the tests on JDK 21 and 25.
- The build compiles without warnings with `-Xlint:all`. Javadoc no longer warns about
  missing comments.
- The tests use JUnit 5 (Jupiter).

### Publishing

Releases are published through the Sonatype Central Portal instead of OSSRH
(`oss.sonatype.org`):

- `nexus-staging-maven-plugin` and the OSSRH `distributionManagement` are replaced by
  `central-publishing-maven-plugin` 0.12.0. `mvn deploy` uploads to the Central Portal and
  publishes automatically.
- `settings.xml` needs a server with the id `central` that holds a Central Portal user
  token (generated at central.sonatype.com) instead of the `ossrh` credentials.
- `maven-gpg-plugin` 3.2.8 and `maven-release-plugin` 3.3.1. `release:perform` activates the
  `release-sign-artifacts` profile explicitly. The GPG passphrase is no longer passed on the
  command line; use `gpg-agent` or the `MAVEN_GPG_PASSPHRASE` environment variable.
