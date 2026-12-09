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

import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.GeneratorAdapter;
import org.objectweb.asm.commons.Method;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * {@link GeneratorAdapter} with additions used by the QOF code generators: typed locals,
 * access to fields of the generated class by name, try/catch blocks and calls to methods of the
 * generated class or its super class.
 *
 * <p>Debug information: when {@link #endMethod()} is called, {@code this}, the method parameters
 * (if names were passed to {@link ClassGenerator#beginMethod(int, Method, Type[], String[])}) and
 * the locals created with {@link #makeLocal(String, Type)} that have been assigned are written to
 * the {@code LocalVariableTable}.</p>
 */
public class MethodGenerator extends GeneratorAdapter {

    private static final Method DEFAULT_CONSTRUCTOR = new Method("<init>", "()V");

    private final ClassGenerator classGenerator;
    private final Method method;
    private final Label methodStart = new Label();
    private final Map<Local, LocalVariable> localVariables = new LinkedHashMap<>();
    private final Set<String> usedNames = new HashSet<>();
    private String[] parameterNames;

    MethodGenerator(ClassGenerator classGenerator, MethodVisitor mv, int access, Method method,
                    String[] parameterNames) {
        super(Opcodes.ASM9, mv, access, method.getName(), method.getDescriptor());
        this.classGenerator = classGenerator;
        this.method = method;
        if (!isStatic()) {
            usedNames.add("this");
        }
        if (parameterNames != null) {
            setParameterNames(parameterNames);
            // MethodParameters attribute - makes the names available through reflection
            for (String parameterName : this.parameterNames) {
                mv.visitParameter(parameterName, 0);
            }
        }
        // bypass LocalVariablesSorter - labels are not remapped anyway
        mv.visitLabel(methodStart);
    }

    private void setParameterNames(String[] parameterNames) {
        if (parameterNames.length != getArgumentTypes().length) {
            throw new IllegalArgumentException("Expected " + getArgumentTypes().length + " parameter names for "
                    + method + " but got " + parameterNames.length);
        }
        this.parameterNames = parameterNames.clone();
        for (int i = 0; i < parameterNames.length; i++) {
            this.parameterNames[i] = uniqueName(parameterNames[i]);
        }
    }

    public ClassGenerator getClassGenerator() {
        return classGenerator;
    }

    /**
     * Allocates a new local variable of the given type.
     *
     * @param type type of the local variable
     * @return the local
     */
    public Local makeLocal(Type type) {
        return new Local(newLocal(type), type);
    }

    /**
     * Allocates a new local variable of the given type and records it under the given
     * name in the debug information. If the name is already used in the method, a number is
     * appended to make it unique.
     *
     * @param name name of the local variable
     * @param type type of the local variable
     * @return the local
     */
    public Local makeLocal(String name, Type type) {
        Local local = makeLocal(type);
        localVariables.put(local, new LocalVariable(uniqueName(name)));
        return local;
    }

    /**
     * Allocates a new local variable of type {@code java.lang.Object}.
     *
     * @return the local
     */
    public Local makeLocal() {
        return makeLocal(Constants.TYPE_Object);
    }

    public void loadLocal(Local local) {
        loadLocal(local.getIndex(), local.getType());
    }

    public void storeLocal(Local local) {
        storeLocal(local.getIndex(), local.getType());
        LocalVariable variable = localVariables.get(local);
        if (variable != null && variable.start == null) {
            // variable scope starts after the first assignment
            variable.start = mark();
        }
    }

    public void iinc(Local local, int amount) {
        iinc(local.getIndex(), amount);
    }

    public void aconstNull() {
        visitInsn(Opcodes.ACONST_NULL);
    }

    /**
     * Starts a new block at the current position, for example the body of a try block.
     *
     * @return the block
     */
    public Block beginBlock() {
        return new Block(this);
    }

    /**
     * Loads the value of a field declared in the generated class onto the stack. For an
     * instance field, the object reference must be on top of the stack.
     *
     * @param name name of the field
     * @throws IllegalArgumentException if the field is not declared in the generated class
     */
    public void getField(String name) {
        ClassGenerator.FieldInfo info = classGenerator.getFieldInfo(name);
        if (info.isStatic()) {
            getStatic(classGenerator.getClassType(), name, info.type());
        } else {
            getField(classGenerator.getClassType(), name, info.type());
        }
    }

    /**
     * Stores the value on top of the stack in a field declared in the generated class. For an
     * instance field, the object reference must be on the stack below the value.
     *
     * @param name name of the field
     * @throws IllegalArgumentException if the field is not declared in the generated class
     */
    public void putField(String name) {
        ClassGenerator.FieldInfo info = classGenerator.getFieldInfo(name);
        if (info.isStatic()) {
            putStatic(classGenerator.getClassType(), name, info.type());
        } else {
            putField(classGenerator.getClassType(), name, info.type());
        }
    }

    /**
     * Invokes the default constructor of a type.
     *
     * @param type the type
     */
    public void invokeConstructor(Type type) {
        invokeConstructor(type, DEFAULT_CONSTRUCTOR);
    }

    /**
     * Invokes a static method of a class or interface.
     *
     * @param owner       the class or interface declaring the method
     * @param method      the method
     * @param isInterface {@code true} if the owner is an interface
     */
    public void invokeStatic(Type owner, Method method, boolean isInterface) {
        visitMethodInsn(Opcodes.INVOKESTATIC, owner.getInternalName(), method.getName(), method.getDescriptor(),
                isInterface);
    }

    /**
     * Invokes a method of the generated class.
     *
     * @param method the method
     */
    public void invokeVirtualThis(Method method) {
        invokeVirtual(classGenerator.getClassType(), method);
    }

    /**
     * Invokes the super class implementation of the method being generated.
     * {@code this} and the arguments must be on the stack.
     */
    public void invokeSuper() {
        visitMethodInsn(Opcodes.INVOKESPECIAL, classGenerator.getSuperType().getInternalName(),
                method.getName(), method.getDescriptor(), false);
    }

    /**
     * Writes the debug information and ends the method.
     */
    @Override
    public void endMethod() {
        if ((getAccess() & Opcodes.ACC_ABSTRACT) == 0) {
            Label methodEnd = mark();
            // write directly to the delegate - indexes are already final, LocalVariablesSorter must not remap them
            int index = 0;
            if (!isStatic()) {
                mv.visitLocalVariable("this", classGenerator.getClassType().getDescriptor(), null,
                        methodStart, methodEnd, index++);
            }
            Type[] argumentTypes = getArgumentTypes();
            for (int i = 0; i < argumentTypes.length; i++) {
                if (parameterNames != null) {
                    mv.visitLocalVariable(parameterNames[i], argumentTypes[i].getDescriptor(), null,
                            methodStart, methodEnd, index);
                }
                index += argumentTypes[i].getSize();
            }
            for (Map.Entry<Local, LocalVariable> entry : localVariables.entrySet()) {
                Local local = entry.getKey();
                LocalVariable variable = entry.getValue();
                if (variable.start != null) {
                    mv.visitLocalVariable(variable.name, local.getType().getDescriptor(), null,
                            variable.start, methodEnd, local.getIndex());
                }
            }
        }
        super.endMethod();
    }

    private boolean isStatic() {
        return (getAccess() & Opcodes.ACC_STATIC) != 0;
    }

    private String uniqueName(String name) {
        String unique = name;
        for (int i = 2; !usedNames.add(unique); i++) {
            unique = name + i;
        }
        return unique;
    }

    private static final class LocalVariable {
        private final String name;
        private Label start;

        LocalVariable(String name) {
            this.name = name;
        }
    }
}
