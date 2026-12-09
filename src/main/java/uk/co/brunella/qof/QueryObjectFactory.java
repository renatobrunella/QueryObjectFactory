/*
 * Copyright 2007 - 2010 brunella ltd
 *
 * Licensed under the LGPL Version 3 (the "License");
 * you may not use this file except in compliance with the License.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF
 * THE POSSIBILITY OF SUCH DAMAGE.
 */
package uk.co.brunella.qof;

import uk.co.brunella.qof.adapter.CommonAdapterRegistrar;
import uk.co.brunella.qof.adapter.DynamicMappingAdapter;
import uk.co.brunella.qof.adapter.GeneratorMappingAdapter;
import uk.co.brunella.qof.adapter.MappingAdapter;
import uk.co.brunella.qof.codegen.AnnotationMapperFactory;
import uk.co.brunella.qof.codegen.QueryObjectGenerator;
import uk.co.brunella.qof.codegen.enhancer.QueryObjectEnhancer;
import uk.co.brunella.qof.customizer.Customizer;
import uk.co.brunella.qof.customizer.DefaultCustomizer;
import uk.co.brunella.qof.dialect.DefaultDialect;
import uk.co.brunella.qof.dialect.SQLDialect;
import uk.co.brunella.qof.mapping.Mapper;
import uk.co.brunella.qof.mapping.MappingFactory;
import uk.co.brunella.qof.util.CallStackIntrospector;
import uk.co.brunella.qof.util.ClassLoaderLocal;
import uk.co.brunella.qof.util.ClassGenerationCache;
import uk.co.brunella.qof.util.ObjectInstantiator;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * Creates query object implementations from query definition interfaces or classes.
 * It provides only static methods.
 *
 * <p> A query definition interface or class declares abstract methods whose annotations
 * specify the SQL statement and how its parameters and results map to Java primitive
 * types or Java beans.</p>
 *
 * <blockquote><pre>
 *     public class Person {
 *         int id;
 *         String name;
 *
 *         public int getId() {
 *             return id;
 *         }
 *         public void setId(int id) {
 *             this.id = id;
 *         }
 *         ...
 *     }
 *
 *     public interface PersonQueries extends BaseQuery {
 *         &#64;Query(sql = "select id {%%.id}, name {%%.name} from person where id = {%1}")
 *         Person getPerson(int id);
 *         ...
 *     }
 *
 *     Connection connection = ... // get the database connection from somewhere
 *     PersonQueries personQueries = <b>QueryObjectFactory.createQueryObject(PersonQueries.class);</b>
 *     personQueries.setConnection(connection);
 *     Person person = personQueries.getPerson(123);
 * </pre></blockquote>
 *
 * <p> Generated query object classes implement {@code BaseQuery}, which provides methods
 * to set the connection, the fetch size and the batch size.</p>
 *
 * <p> Generated query object classes are cached per class loader. Class generation is
 * thread-safe: if two threads create the same query object at the same time, one thread
 * generates the class while the other waits for the generation to complete and then
 * instantiates the cached class.</p>
 *
 * <p> The generation process can be customized with a {@code Customizer}, and paging
 * support requires an {@code SQLDialect}. Customizers and SQL dialects are registered
 * for the class loader of the calling class and apply to query definitions loaded by
 * that class loader.</p>
 *
 * @see BaseQuery
 * @see Query
 * @see Insert
 * @see Update
 * @see Delete
 * @see Call
 */
public class QueryObjectFactory {

    private static final Customizer DEFAULT_CUSTOMIZER = new DefaultCustomizer();
    private static final SQLDialect DEFAULT_SQL_DIALECT = new DefaultDialect();
    private static final ClassLoaderLocal<Customizer> customizers = new ClassLoaderLocal<>();
    private static final ClassLoaderLocal<SQLDialect> sqlDialects = new ClassLoaderLocal<>();

    static {
        CommonAdapterRegistrar.registerCommonAdapters();
    }

    protected QueryObjectFactory() {
    }

    /**
     * Creates a query object class defined by a query definition and returns a new instance.
     *
     * <p> If the query definition is a class, the generated query object class is a subclass
     * of it. The query definition class can be abstract or concrete but must not be final.
     * The query object class provides a constructor for each constructor of the query
     * definition class, but only the no-argument constructor is used to instantiate the
     * query object.
     *
     * <p> If the query definition is an interface, the superclass is {@code Object}.
     *
     * @param queryDefinitionClass query definition class or interface
     * @param <T>                  query definition type
     * @return an instance that implements the abstract methods declared in {@code queryDefinitionClass}
     * @see QueryObjectFactory#createQueryObject(Class, Object...)
     * @see QueryObjectFactory#createQueryObjectFromSuperClass(Class, Class)
     * @see QueryObjectFactory#createQueryObjectFromSuperClass(Class, Class, Object...)
     * @since 1.0
     */
    public static <T> T createQueryObject(Class<T> queryDefinitionClass) {
        return createQueryObject(queryDefinitionClass, new Object[]{});
    }

    /**
     * Creates a query object class defined by a query definition and returns a new instance.
     *
     * <p> If the query definition is a class, the generated query object class is a subclass
     * of it. The query definition class can be abstract or concrete but must not be final.
     * The query object class provides a constructor for each constructor of the query
     * definition class, and the query object is instantiated with the first constructor
     * whose parameter types match the types of {@code parameters} ({@code null} matches
     * any type). If no parameters are given, the no-argument constructor is used.
     *
     * <p> If the query definition is an interface, the superclass is {@code Object}.
     *
     * <p> To pass a single {@code null} argument, use {@code new Object[] {null}}.
     *
     * @param queryDefinitionClass query definition class or interface
     * @param parameters           arguments passed to the constructor
     * @param <T>                  query definition type
     * @return an instance that implements the abstract methods declared in {@code queryDefinitionClass}
     * @see QueryObjectFactory#createQueryObject(Class)
     * @see QueryObjectFactory#createQueryObjectFromSuperClass(Class, Class)
     * @see QueryObjectFactory#createQueryObjectFromSuperClass(Class, Class, Object...)
     * @since 1.0
     */
    public static <T> T createQueryObject(Class<T> queryDefinitionClass, Object... parameters) {
        if (queryDefinitionClass.isInterface()) {
            return createQueryObjectFromSuperClass(queryDefinitionClass, Object.class, parameters);
        } else {
            return createQueryObjectFromSuperClass(queryDefinitionClass, queryDefinitionClass, parameters);
        }
    }

    /**
     * Creates a query object class defined by a query definition and a superclass and returns a new instance.
     *
     * <p> The generated query object class is a subclass of {@code superClass}, which can
     * be abstract or concrete but must not be final. The query object class provides a
     * constructor for each constructor of {@code superClass}, but only the no-argument
     * constructor is used to instantiate the query object.
     *
     * <p> {@code queryDefinitionClass} must be an interface (or the same class as
     * {@code superClass}); otherwise a {@code RuntimeException} is thrown.
     *
     * @param queryDefinitionClass query definition interface
     * @param superClass           the class the query object class extends
     * @param <T>                  query definition type
     * @param <S>                  superclass type
     * @return an instance that implements the abstract methods declared in {@code queryDefinitionClass}
     * @see QueryObjectFactory#createQueryObject(Class)
     * @see QueryObjectFactory#createQueryObject(Class, Object...)
     * @see QueryObjectFactory#createQueryObjectFromSuperClass(Class, Class, Object...)
     * @since 2.0 (public; package-private in 1.x)
     */
    public static <T, S> T createQueryObjectFromSuperClass(Class<T> queryDefinitionClass, Class<S> superClass) {
        return createQueryObjectFromSuperClass(queryDefinitionClass, superClass, new Object[]{});
    }

    /**
     * Creates a query object class defined by a query definition and a superclass and returns a new instance.
     *
     * <p> The generated query object class is a subclass of {@code superClass}, which can
     * be abstract or concrete but must not be final. The query object class provides a
     * constructor for each constructor of {@code superClass}, and the query object is
     * instantiated with the first constructor whose parameter types match the types of
     * {@code parameters} ({@code null} matches any type). If no parameters are given, the
     * no-argument constructor is used.
     *
     * <p> To pass a single {@code null} argument, use {@code new Object[] {null}}.
     *
     * <p> {@code queryDefinitionClass} must be an interface (or the same class as
     * {@code superClass}); otherwise a {@code RuntimeException} is thrown.
     *
     * @param queryDefinitionClass query definition interface
     * @param superClass           the class the query object class extends
     * @param parameters           arguments passed to the constructor
     * @param <T>                  query definition type
     * @param <S>                  superclass type
     * @return an instance that implements the abstract methods declared in {@code queryDefinitionClass}
     * @see QueryObjectFactory#createQueryObject(Class)
     * @see QueryObjectFactory#createQueryObject(Class, Object...)
     * @see QueryObjectFactory#createQueryObjectFromSuperClass(Class, Class)
     * @since 2.0 (public; package-private in 1.x)
     */
    public static <T, S> T createQueryObjectFromSuperClass(Class<T> queryDefinitionClass, Class<S> superClass,
                                                    Object... parameters) {
        if ((queryDefinitionClass != superClass) && !queryDefinitionClass.isInterface()) {
            throw new RuntimeException("Invalid class hierarchy");
        }
        @SuppressWarnings("unchecked") Class<T> clazz = (Class<T>) ClassGenerationCache.getCachedClass(queryDefinitionClass);
        if (clazz == null) {
            try {
                List<Mapper> mappers = new ArrayList<>();
                // get all public methods
                for (Method method : queryDefinitionClass.getMethods()) {
                    Mapper mapper = AnnotationMapperFactory.create(queryDefinitionClass, method);
                    if (mapper != null) {
                        mappers.add(mapper);
                    }
                }
                // get all protected methods
                for (Method method : queryDefinitionClass.getDeclaredMethods()) {
                    if (Modifier.isProtected(method.getModifiers())) {
                        Mapper mapper = AnnotationMapperFactory.create(queryDefinitionClass, method);
                        if (mapper != null) {
                            mappers.add(mapper);
                        }
                    }
                }
                ClassLoader classLoader = queryDefinitionClass.getClassLoader();
                Customizer customizer = customizers.get(classLoader);
                if (customizer == null) {
                    customizer = DEFAULT_CUSTOMIZER;
                }
                SQLDialect sqlDialect = sqlDialects.get(classLoader);
                if (sqlDialect == null) {
                    sqlDialect = DEFAULT_SQL_DIALECT;
                }
                clazz = new QueryObjectGenerator(customizer, sqlDialect).create(queryDefinitionClass, mappers, superClass);

                clazz = new QueryObjectEnhancer().enhance(queryDefinitionClass, clazz);
                // put the newly created class
                ClassGenerationCache.putCachedClass(clazz, queryDefinitionClass);
            } catch (RuntimeException e) {
                ClassGenerationCache.putCachedClass(null, queryDefinitionClass);
                throw e;
            }
        }
        return ObjectInstantiator.newInstance(clazz, parameters);
    }

    /**
     * Sets the {@code Customizer} used for code generation.
     *
     * <p> The customizer is registered for the class loader of the calling class and is
     * used for query definitions loaded by that class loader. Query object classes that
     * have already been generated are not affected.
     *
     * @param customizer a customizer or {@code null} to use the default customizer
     * @see Customizer
     */
    public static void setCustomizer(Customizer customizer) {
        customizers.set(CallStackIntrospector.getCaller(), customizer);
    }

    /**
     * Resets the {@code Customizer} for the class loader of the calling class to the default customizer.
     *
     * @see Customizer
     * @see DefaultCustomizer
     */
    public static void setDefaultCustomizer() {
        customizers.set(CallStackIntrospector.getCaller(), null);
    }

    /**
     * Registers a custom mapping adapter in the mapping registry.
     *
     * <p> The adapter is registered for the class loader of the calling class.
     *
     * @param type    mapping type name
     * @param adapter mapping adapter
     * @throws uk.co.brunella.qof.exception.ValidationException if an adapter is already
     *                                                          registered for {@code type}
     * @see GeneratorMappingAdapter
     * @see DynamicMappingAdapter
     * @see MappingAdapter
     */
    public static void registerMapper(String type, MappingAdapter adapter) {
        registerMapper(CallStackIntrospector.getCaller(), type, adapter);
    }

    /**
     * Registers a custom mapping adapter for the class loader of a class.
     *
     * @param caller  class whose class loader the adapter is registered for, or {@code null} to register it globally
     * @param type    mapping type name
     * @param adapter mapping adapter
     */
    protected static synchronized void registerMapper(Class<?> caller, String type, MappingAdapter adapter) {
        MappingFactory.registerMapper(caller, type, adapter);
    }

    /**
     * Unregisters a custom mapping adapter that was registered for the class loader of the calling class.
     *
     * @param type mapping type name
     */
    public static void unregisterMapper(String type) {
        unregisterMapper(CallStackIntrospector.getCaller(), type);
    }

    /**
     * Unregisters a custom mapping adapter for the class loader of a class.
     *
     * @param caller class whose class loader the adapter was registered for, or {@code null} for global adapters
     * @param type   mapping type name
     */
    protected static synchronized void unregisterMapper(Class<?> caller, String type) {
        MappingFactory.unregisterMapper(caller == null ? null : caller.getClassLoader(), type);
    }

    /**
     * Returns {@code true} if a custom mapping adapter is registered for the class loader of the calling class.
     *
     * <p> Globally registered adapters are not taken into account.
     *
     * @param type mapping type name
     * @return {@code true} if an adapter is registered
     */
    public static boolean isMapperRegistered(String type) {
        ClassLoader classLoader = CallStackIntrospector.getCaller().getClassLoader();
        return isMapperRegistered(classLoader, type);
    }

    private static synchronized boolean isMapperRegistered(ClassLoader classLoader, String type) {
        return MappingFactory.isMapperRegistered(classLoader, type);
    }

    /**
     * Sets the SQL dialect used to generate database specific SQL, for example for paging.
     *
     * <p> The dialect is registered for the class loader of the calling class and is used
     * for query definitions loaded by that class loader. Query object classes that have
     * already been generated are not affected.
     *
     * @param dialect SQL dialect or {@code null} to use the default dialect
     * @see SQLDialect
     */
    public static void setSQLDialect(SQLDialect dialect) {
        sqlDialects.set(CallStackIntrospector.getCaller(), dialect);
    }
}
