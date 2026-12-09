/*
 * Copyright 2007 - 2026 brunella ltd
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
package uk.co.brunella.qof.codegen;

import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.Method;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Thin wrapper around an ASM {@link ClassVisitor} that keeps track of the type of the generated
 * class, its super type and its declared fields.
 */
public class ClassGenerator {

    /**
     * Class file version of the generated classes (Java 17).
     */
    public static final int CLASS_FILE_VERSION = Opcodes.V17;

    private static final Method CLASS_INITIALIZER = new Method("<clinit>", "()V");

    private final ClassVisitor cv;
    private final Map<String, FieldInfo> fields = new HashMap<>();
    private Type classType;
    private Type superType;

    public ClassGenerator(ClassVisitor cv) {
        this.cv = cv;
    }

    /**
     * Starts the class definition.
     *
     * @param version    class file version, usually {@link #CLASS_FILE_VERSION}
     * @param access     access flags
     * @param className  fully qualified class name (dot separated)
     * @param superType  super type, or {@code null} for {@code java.lang.Object}
     * @param interfaces implemented interfaces, or {@code null}
     * @param source     source file name, or {@code null}
     */
    public void beginClass(int version, int access, String className, Type superType, Type[] interfaces, String source) {
        this.classType = Type.getObjectType(className.replace('.', '/'));
        this.superType = superType != null ? superType : Type.getType(Object.class);
        cv.visit(version, access, classType.getInternalName(), null, this.superType.getInternalName(),
                internalNames(interfaces));
        if (source != null) {
            cv.visitSource(source, null);
        }
    }

    public Type getClassType() {
        return classType;
    }

    public Type getSuperType() {
        return superType;
    }

    /**
     * Declares a field. Declaring the same field more than once is allowed if the definitions are
     * identical; the field is then written only once.
     *
     * @param access access flags
     * @param name   field name
     * @param type   field type
     * @param value  constant value, or {@code null}
     * @throws IllegalArgumentException if a field with the same name but a different definition
     *                                  has already been declared
     */
    public void declareField(int access, String name, Type type, Object value) {
        FieldInfo info = new FieldInfo(access, type, value);
        FieldInfo existing = fields.putIfAbsent(name, info);
        if (existing == null) {
            cv.visitField(access, name, type.getDescriptor(), null, value).visitEnd();
        } else if (!existing.equals(info)) {
            throw new IllegalArgumentException("Field \"" + name + "\" has been declared differently");
        }
    }

    FieldInfo getFieldInfo(String name) {
        FieldInfo info = fields.get(name);
        if (info == null) {
            throw new IllegalArgumentException("Field " + name + " is not declared in " + classType.getClassName());
        }
        return info;
    }

    /**
     * Starts a new method. The returned generator must be completed with
     * {@link MethodGenerator#endMethod()}.
     *
     * @param access     access flags
     * @param method     method name and descriptor
     * @param exceptions declared exceptions, or {@code null}
     * @return method generator
     */
    public MethodGenerator beginMethod(int access, Method method, Type[] exceptions) {
        return beginMethod(access, method, exceptions, null);
    }

    /**
     * Starts a new method and records the parameter names in the debug information and in the
     * {@code MethodParameters} attribute. The returned generator must be completed with
     * {@link MethodGenerator#endMethod()}.
     *
     * @param access         access flags
     * @param method         method name and descriptor
     * @param exceptions     declared exceptions, or {@code null}
     * @param parameterNames parameter names, or {@code null} to record no names
     * @return method generator
     * @throws IllegalArgumentException if the number of parameter names does not match the
     *                                  number of method parameters
     */
    public MethodGenerator beginMethod(int access, Method method, Type[] exceptions, String[] parameterNames) {
        return new MethodGenerator(this,
                cv.visitMethod(access, method.getName(), method.getDescriptor(), null, internalNames(exceptions)),
                access, method, parameterNames);
    }

    /**
     * Starts the static initializer. The caller must emit the return instruction and call
     * {@link MethodGenerator#endMethod()}.
     *
     * @return method generator for the static initializer
     */
    public MethodGenerator beginStaticInit() {
        return beginMethod(Opcodes.ACC_STATIC, CLASS_INITIALIZER, null);
    }

    public void endClass() {
        cv.visitEnd();
    }

    private static String[] internalNames(Type[] types) {
        if (types == null) {
            return null;
        }
        String[] names = new String[types.length];
        for (int i = 0; i < types.length; i++) {
            names[i] = types[i].getInternalName();
        }
        return names;
    }

    record FieldInfo(int access, Type type, Object value) {

        boolean isStatic() {
            return (access & Opcodes.ACC_STATIC) != 0;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof FieldInfo other && access == other.access && type.equals(other.type)
                    && Objects.equals(value, other.value);
        }

        @Override
        public int hashCode() {
            return Objects.hash(access, type, value);
        }
    }
}
