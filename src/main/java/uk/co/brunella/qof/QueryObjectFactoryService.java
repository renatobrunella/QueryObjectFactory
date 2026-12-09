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

import uk.co.brunella.qof.adapter.DynamicMappingAdapter;
import uk.co.brunella.qof.adapter.GeneratorMappingAdapter;
import uk.co.brunella.qof.adapter.MappingAdapter;
import uk.co.brunella.qof.customizer.Customizer;
import uk.co.brunella.qof.customizer.DefaultCustomizer;
import uk.co.brunella.qof.dialect.SQLDialect;

/**
 * Service interface for using QOF through a service registry, for example in OSGi.
 * <p>
 * The methods of this interface correspond to the static methods of
 * {@code QueryObjectFactory} and have the same behaviour.
 * <p>
 * This library contains only the interface. Implementations are provided by integration
 * modules outside this library. Such an implementation typically delegates to
 * {@code QueryObjectFactory} and removes the mappers and other settings a client registered
 * when the client goes away (for example when an OSGi bundle is stopped).
 *
 * @see QueryObjectFactory
 */
public interface QueryObjectFactoryService {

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
    <T> T createQueryObject(Class<T> queryDefinitionClass);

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
    <T> T createQueryObject(Class<T> queryDefinitionClass, Object... parameters);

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
     * @since 1.0
     */
    <T, S> T createQueryObjectFromSuperClass(Class<T> queryDefinitionClass, Class<S> superClass);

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
     * @since 1.0
     */
    <T, S> T createQueryObjectFromSuperClass(Class<T> queryDefinitionClass, Class<S> superClass, Object... parameters);

    /**
     * Sets the {@code Customizer} used for code generation.
     *
     * @param customizer a customizer
     * @see Customizer
     */
    void setCustomizer(Customizer customizer);

    /**
     * Resets the {@code Customizer} used for code generation to the default customizer.
     *
     * @see Customizer
     * @see DefaultCustomizer
     */
    void setDefaultCustomizer();

    /**
     * Registers a custom mapping adapter in the mapping registry.
     *
     * @param type    mapping type name
     * @param adapter mapping adapter
     * @see GeneratorMappingAdapter
     * @see DynamicMappingAdapter
     * @see MappingAdapter
     */
    void registerMapper(String type, MappingAdapter adapter);

    /**
     * Unregisters a custom mapping adapter from the mapping registry.
     *
     * @param type mapping type name
     */
    void unregisterMapper(String type);

    /**
     * Returns {@code true} if a custom mapping adapter is registered in the mapping registry.
     *
     * @param type mapping type name
     * @return {@code true} if an adapter is registered
     */
    boolean isMapperRegistered(String type);

    /**
     * Sets the SQL dialect used to generate database specific SQL, for example for paging.
     *
     * @param dialect SQL dialect
     * @see SQLDialect
     */
    void setSQLDialect(SQLDialect dialect);

}
