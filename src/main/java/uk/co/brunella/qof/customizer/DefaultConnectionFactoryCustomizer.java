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
package uk.co.brunella.qof.customizer;

import org.objectweb.asm.Opcodes;
import uk.co.brunella.qof.codegen.MethodGenerator;
import uk.co.brunella.qof.codegen.ClassGenerator;
import org.objectweb.asm.Label;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import static uk.co.brunella.qof.codegen.Constants.*;

/**
 * Default {@code ConnectionFactoryCustomizer} that stores the connection in a field.
 * <p>
 * If the superclass does not implement {@code getConnection()}, this customizer adds a
 * private field that holds the connection, a {@code setConnection(Connection)} method
 * that sets it and a {@code getConnection()} method that returns it or throws an
 * {@code SQLException} if no connection was set. If the superclass implements
 * {@code getConnection()} but not {@code setConnection(Connection)}, the generated
 * {@code setConnection(Connection)} throws a {@code RuntimeException}.
 * {@code ungetConnection(Connection)} is generated as an empty method unless the
 * superclass implements it.
 *
 * @see ConnectionFactoryCustomizer
 */
public class DefaultConnectionFactoryCustomizer implements ConnectionFactoryCustomizer {

    private static final Class<?>[] CONNECTION_PARAMETER_TYPES = new Class<?>[]{java.sql.Connection.class};
    private static final String FIELD_NAME_CONNECTION = "$connection";

    public void emitFields(Class<?> queryDefinitionClass, Class<?> superClass, ClassGenerator ce) {
        if (isMethodMissing(superClass, "getConnection", null, java.sql.Connection.class)) {
            ce.declareField(Opcodes.ACC_PRIVATE, FIELD_NAME_CONNECTION, TYPE_Connection, null);
        }
    }

    public void emitGetConnection(Class<?> queryDefinitionClass, Class<?> superClass, ClassGenerator ce) {
        if (isMethodMissing(superClass, "getConnection", null, java.sql.Connection.class)) {
            MethodGenerator co = ce.beginMethod(Opcodes.ACC_PUBLIC, SIG_getConnection, null);

            // check if connection was set
            co.loadThis();
            co.getField(FIELD_NAME_CONNECTION);
            Label labelNonNull = co.newLabel();
            co.ifNonNull(labelNonNull);
            co.throwException(TYPE_SQLException, "Connection was not set");

            co.mark(labelNonNull);
            co.loadThis();
            co.getField(FIELD_NAME_CONNECTION);
            co.returnValue();
            co.endMethod();
        }
    }

    public void emitUngetConnection(Class<?> queryDefinitionClass, Class<?> superClass, ClassGenerator ce) {
        if (isMethodMissing(superClass, "ungetConnection", CONNECTION_PARAMETER_TYPES, null)) {
            // empty method
            MethodGenerator co = ce.beginMethod(Opcodes.ACC_PUBLIC, SIG_ungetConnection, null, new String[]{"connection"});
            co.returnValue();
            co.endMethod();
        }
    }

    public void emitSetConnection(Class<?> queryDefinitionClass, Class<?> superClass, ClassGenerator ce) {
        // only create the setConnection method if a getConnection method is NOT defined
        if (isMethodMissing(superClass, "getConnection", null, java.sql.Connection.class)) {
            MethodGenerator co = ce.beginMethod(Opcodes.ACC_PUBLIC, SIG_setConnection, null, new String[]{"connection"});
            co.loadThis();
            co.loadArg(0);
            co.putField(FIELD_NAME_CONNECTION);
            co.returnValue();
            co.endMethod();
        } else if (isMethodMissing(superClass, "setConnection", CONNECTION_PARAMETER_TYPES, null)) {
            MethodGenerator co = ce.beginMethod(Opcodes.ACC_PUBLIC, SIG_setConnection, null, new String[]{"connection"});
            co.throwException(TYPE_RuntimeException, "Connection cannot be set");
            co.endMethod();
        }
    }

    private boolean isMethodMissing(Class<?> superClass, String methodName, Class<?>[] parameterTypes, Class<?> returnType) {
        try {
            Method method = superClass.getMethod(methodName, parameterTypes);
            int modifiers = method.getModifiers();
            if (Modifier.isPrivate(modifiers) || Modifier.isAbstract(modifiers)) {
                return true;
            }
            if (returnType != null && method.getReturnType() != returnType) {
                return true;
            } else return returnType == null && method.getReturnType() != void.class;
        } catch (SecurityException | NoSuchMethodException ignored) {
        }
        return true;
    }
}
