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
package uk.co.brunella.qof.util;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Helper class that defines generated classes at runtime.
 *
 * <p>If the generated class is in the same package as its neighbor class, it is defined with
 * {@link MethodHandles.Lookup#defineClass(byte[])} in the neighbor's class loader and runtime package.
 * Otherwise, or if the neighbor's package is not open to QOF, it is defined in a child class loader of
 * the neighbor's class loader. One child class loader is created per neighbor class; neighbors loaded by
 * the bootstrap class loader share a child of QOF's class loader. This avoids reflective access to
 * {@code ClassLoader.defineClass}, which the module system blocks since Java 16.</p>
 *
 * <p>If the system property {@code qof.debugLocation} (or {@code cglib.debugLocation}, kept for
 * backward compatibility) is set, the bytecode of each generated class is also written to that directory.</p>
 */
public final class DefineClassHelper {

    private static final String DEBUG_LOCATION =
            System.getProperty("qof.debugLocation", System.getProperty("cglib.debugLocation"));

    /**
     * Returns the directory that generated classes are written to.
     *
     * @return the value of the system property {@code qof.debugLocation} or
     * {@code cglib.debugLocation}, or {@code null} if neither is set
     */
    public static String getDebugLocation() {
        return DEBUG_LOCATION;
    }

    /*
     * Child class loaders for generated classes that can't be defined in the neighbor's package, attached to the
     * neighbor class. A map keyed by class loader would keep the parent class loader alive (the child class loader
     * references its parent), with ClassValue the child is only reachable through the neighbor class.
     */
    private static final ClassValue<GeneratedClassLoader> GENERATED_CLASS_LOADERS = new ClassValue<>() {
        @Override
        protected GeneratedClassLoader computeValue(Class<?> type) {
            return new GeneratedClassLoader(type.getClassLoader());
        }
    };

    private DefineClassHelper() {
    }

    /**
     * Defines a generated class and returns its {@code Class} object.
     *
     * @param <T>       type of the class
     * @param className fully qualified binary name of the generated class
     * @param byteCode  the bytecode of the class
     * @param neighbor  an existing class that the generated class belongs to; its class loader
     *                  (and its package, if it is the same) is used to define the new class
     * @return the newly defined class
     * @throws Exception if the class cannot be defined
     */
    public static <T> Class<T> defineClass(String className, byte[] byteCode, Class<?> neighbor) throws Exception {
        if (DEBUG_LOCATION != null) {
            writeClassFile(className, byteCode);
        }
        Class<?> definedClass = null;
        if (neighbor.getPackageName().equals(packageName(className)) && !neighbor.isPrimitive() && !neighbor.isArray()) {
            try {
                definedClass = MethodHandles.privateLookupIn(neighbor, MethodHandles.lookup()).defineClass(byteCode);
            } catch (IllegalAccessException e) {
                // package not open to us (e.g. a named module or java.*) - fall back to a child class loader
            }
        }
        if (definedClass == null) {
            // classes of the bootstrap class loader get a child of QOF's class loader
            Class<?> owner = neighbor.getClassLoader() != null ? neighbor : DefineClassHelper.class;
            definedClass = GENERATED_CLASS_LOADERS.get(owner).define(className, byteCode);
        }
        @SuppressWarnings("unchecked") Class<T> result = (Class<T>) definedClass;
        return result;
    }

    private static void writeClassFile(String className, byte[] byteCode) {
        Path file = Path.of(DEBUG_LOCATION, className.replace('.', '/') + ".class");
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, byteCode);
        } catch (IOException e) {
            System.err.println("Could not write generated class file " + file + ": " + e);
        }
    }

    private static String packageName(String className) {
        int index = className.lastIndexOf('.');
        return index < 0 ? "" : className.substring(0, index);
    }

    private static final class GeneratedClassLoader extends ClassLoader {

        static {
            registerAsParallelCapable();
        }

        GeneratedClassLoader(ClassLoader parent) {
            super(parent);
        }

        Class<?> define(String className, byte[] byteCode) {
            return defineClass(className, byteCode, 0, byteCode.length, DefineClassHelper.class.getProtectionDomain());
        }
    }
}
