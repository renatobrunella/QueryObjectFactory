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
import org.objectweb.asm.commons.Method;
import uk.co.brunella.qof.codegen.MethodGenerator;
import uk.co.brunella.qof.codegen.ClassGenerator;
import org.objectweb.asm.Type;
import uk.co.brunella.qof.session.SessionContextFactory;
import uk.co.brunella.qof.session.SessionContext;
import uk.co.brunella.qof.session.UseSessionContext;

import static uk.co.brunella.qof.codegen.Constants.*;

/**
 * {@code ConnectionFactoryCustomizer} that obtains the connection from a session context.
 * <p>
 * The generated {@code getConnection()} method returns
 * {@code SessionContextFactory.getContext(name).getConnection()}, where {@code name} is
 * the session context name given in the {@code UseSessionContext} annotation of the query
 * definition class, or {@link SessionContext#DEFAULT_CONTEXT_NAME} if the class has no such
 * annotation. {@code setConnection(Connection)} throws a {@code RuntimeException}
 * and {@code ungetConnection(Connection)} does nothing.
 * <p>
 * The default customizer uses this customizer for query definitions annotated with
 * {@code UseSessionContext}.
 *
 * @see SessionContextFactory
 * @see UseSessionContext
 */
public class SessionContextConnectionFactoryCustomizer implements ConnectionFactoryCustomizer {

    private static final Type TYPE_SessionContextFactory = Type.getType("Luk/co/brunella/qof/session/SessionContextFactory;");
    private static final Type TYPE_SessionContext = Type.getType("Luk/co/brunella/qof/session/SessionContext;");
    private static final Method SIG_getContextWithName = new Method("getContext", "(Ljava/lang/String;)Luk/co/brunella/qof/session/SessionContext;");

    public void emitFields(Class<?> queryDefinitionClass, Class<?> superClass, ClassGenerator ce) {
        // no fields needed
    }

    public void emitGetConnection(Class<?> queryDefinitionClass, Class<?> superClass, ClassGenerator ce) {
        // without @UseSessionContext the default session context is used, as with @UseSessionContext()
        UseSessionContext sessionContextAnnotation = queryDefinitionClass.getAnnotation(UseSessionContext.class);
        String contextName = sessionContextAnnotation != null
                ? sessionContextAnnotation.name() : SessionContext.DEFAULT_CONTEXT_NAME;
        MethodGenerator co = ce.beginMethod(Opcodes.ACC_PUBLIC, SIG_getConnection, null);
        co.push(contextName);
        co.invokeStatic(TYPE_SessionContextFactory, SIG_getContextWithName);
        co.invokeInterface(TYPE_SessionContext, SIG_getConnection);
        co.returnValue();
        co.endMethod();
    }

    public void emitUngetConnection(Class<?> queryDefinitionClass, Class<?> superClass, ClassGenerator ce) {
        // empty method
        MethodGenerator co = ce.beginMethod(Opcodes.ACC_PUBLIC, SIG_ungetConnection, null, new String[]{"connection"});
        co.returnValue();
        co.endMethod();
    }

    public void emitSetConnection(Class<?> queryDefinitionClass, Class<?> superClass, ClassGenerator ce) {
        MethodGenerator co = ce.beginMethod(Opcodes.ACC_PUBLIC, SIG_setConnection, null, new String[]{"connection"});
        co.throwException(TYPE_RuntimeException, "Connection cannot be set");
        co.endMethod();
    }

}
