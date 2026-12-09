package uk.co.brunella.qof.codegen;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.Method;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import uk.co.brunella.qof.util.DefineClassHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class MethodGeneratorDebugInfoTest {

    private static final String CLASS_NAME = MethodGeneratorDebugInfoTest.class.getName() + "$Generated";

    /*
     * Generates:
     *
     * public class Generated {
     *     public int compute(int value, long b) {
     *         int value2 = value;
     *         int value3 = (int) b;
     *         Object unnamed = null;
     *         return value2 + value3;
     *     }
     * }
     */
    private static byte[] generateClass() {
        ClassWriter cw = new GeneratedClassWriter(MethodGeneratorDebugInfoTest.class);
        ClassGenerator ce = new ClassGenerator(cw);
        ce.beginClass(ClassGenerator.CLASS_FILE_VERSION, Opcodes.ACC_PUBLIC, CLASS_NAME, null, null, "<generated>");

        MethodGenerator init = ce.beginMethod(Opcodes.ACC_PUBLIC, new Method("<init>", "()V"), null);
        init.loadThis();
        init.invokeConstructor(Type.getType(Object.class));
        init.returnValue();
        init.endMethod();

        MethodGenerator co = ce.beginMethod(Opcodes.ACC_PUBLIC, new Method("compute", "(IJ)I"), null,
                new String[]{"value", "b"});
        // padding local so the named locals don't start right after the arguments
        Local padding = co.makeLocal(Type.LONG_TYPE);
        co.push(0L);
        co.storeLocal(padding);
        Local first = co.makeLocal("value", Type.INT_TYPE);
        Local second = co.makeLocal("value", Type.INT_TYPE);
        Local unnamed = co.makeLocal();
        co.loadArg(0);
        co.storeLocal(first);
        co.loadArg(1);
        co.cast(Type.LONG_TYPE, Type.INT_TYPE);
        co.storeLocal(second);
        co.aconstNull();
        co.storeLocal(unnamed);
        co.loadLocal(first);
        co.loadLocal(second);
        co.math(MethodGenerator.ADD, Type.INT_TYPE);
        co.returnValue();
        co.endMethod();

        ce.endClass();
        return cw.toByteArray();
    }

    private static MethodNode readMethod(byte[] byteCode, String name) {
        ClassNode classNode = new ClassNode();
        new ClassReader(byteCode).accept(classNode, 0);
        return classNode.methods.stream().filter(m -> m.name.equals(name)).findFirst().orElseThrow();
    }

    @Test
    public void testLocalVariableTable() {
        MethodNode method = readMethod(generateClass(), "compute");

        Map<String, LocalVariableNode> variables = new HashMap<>();
        for (LocalVariableNode variable : method.localVariables) {
            assertNull(variables.put(variable.name, variable), "duplicate name " + variable.name);
        }
        assertEquals(List.of("this", "value", "b", "value2", "value3").size(), variables.size());

        assertEquals(0, variables.get("this").index);
        assertEquals("L" + CLASS_NAME.replace('.', '/') + ";", variables.get("this").desc);
        assertEquals(1, variables.get("value").index);
        assertEquals("I", variables.get("value").desc);
        assertEquals(2, variables.get("b").index);
        assertEquals("J", variables.get("b").desc);
        assertEquals("I", variables.get("value2").desc);
        assertEquals("I", variables.get("value3").desc);

        // the table must use the same (remapped) slots as the generated store instructions
        List<Integer> intStores = new ArrayList<>();
        for (AbstractInsnNode insn : method.instructions) {
            if (insn.getOpcode() == Opcodes.ISTORE) {
                intStores.add(((VarInsnNode) insn).var);
            }
        }
        assertEquals(List.of(variables.get("value2").index, variables.get("value3").index), intStores);
    }

    @Test
    public void testConstructorHasOnlyThis() {
        MethodNode method = readMethod(generateClass(), "<init>");
        assertEquals(1, method.localVariables.size());
        assertEquals("this", method.localVariables.get(0).name);
    }

    @Test
    public void testGeneratedClassRuns() throws Exception {
        Class<?> clazz = DefineClassHelper.defineClass(CLASS_NAME, generateClass(), MethodGeneratorDebugInfoTest.class);
        Object instance = clazz.getConstructor().newInstance();
        java.lang.reflect.Method compute = clazz.getMethod("compute", int.class, long.class);
        assertEquals(7, compute.invoke(instance, 3, 4L));

        // parameter names are available through reflection (MethodParameters attribute)
        java.lang.reflect.Parameter[] parameters = compute.getParameters();
        assertTrue(parameters[0].isNamePresent());
        assertEquals("value", parameters[0].getName());
        assertEquals("b", parameters[1].getName());
    }

    @Test
    public void testWrongNumberOfParameterNames() {
        ClassGenerator ce = new ClassGenerator(new ClassWriter(0));
        ce.beginClass(ClassGenerator.CLASS_FILE_VERSION, Opcodes.ACC_PUBLIC, CLASS_NAME, null, null, null);
        assertThrows(IllegalArgumentException.class,
                () -> ce.beginMethod(Opcodes.ACC_PUBLIC, new Method("compute", "(IJ)I"), null, new String[]{"value"}));
    }
}
