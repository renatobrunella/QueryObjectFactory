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

import uk.co.brunella.qof.exception.ValidationException;

import java.lang.reflect.*;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Utility methods for reflection.
 */
public final class ReflectionUtils {

    private static final Map<Class<?>, Class<?>> BOXED_CLASSES;
    private static final Map<Class<?>, Class<?>> UNBOXED_CLASSES;

    static {
        BOXED_CLASSES = new HashMap<>(16);
        BOXED_CLASSES.put(Byte.class, Byte.TYPE);
        BOXED_CLASSES.put(Short.class, Short.TYPE);
        BOXED_CLASSES.put(Integer.class, Integer.TYPE);
        BOXED_CLASSES.put(Long.class, Long.TYPE);
        BOXED_CLASSES.put(Boolean.class, Boolean.TYPE);
        BOXED_CLASSES.put(Float.class, Float.TYPE);
        BOXED_CLASSES.put(Double.class, Double.TYPE);
        BOXED_CLASSES.put(Character.class, Character.TYPE);
        BOXED_CLASSES.put(Void.class, Void.TYPE);

        UNBOXED_CLASSES = new HashMap<>(16);
        for (Class<?> boxed : BOXED_CLASSES.keySet()) {
            UNBOXED_CLASSES.put(BOXED_CLASSES.get(boxed), boxed);
        }
    }

    private ReflectionUtils() {
    }

    /**
     * Returns the chain of getter methods for a chain of field names, starting at the given class.
     *
     * <p>Each getter is looked up in the return type of the previous getter. Getters are public
     * {@code getXxx()} methods, or {@code isXxx()} methods returning {@code boolean} or {@code Boolean}.</p>
     *
     * @param startType  the class in which to look up the first getter
     * @param fieldNames field names
     * @return getter methods for the fields, or {@code null} if a getter is missing
     */
    public static Method[] findGetters(Class<?> startType, String[] fieldNames) {
        Class<?> type = startType;
        Method[] getters = new Method[fieldNames.length];
        for (int i = 0; i < fieldNames.length; i++) {
            Method method = findGetter(type, fieldNames[i]);
            if (method == null) {
                // missing getter
                return null;
            }
            type = method.getReturnType();
            getters[i] = method;
        }
        return getters;
    }

    /**
     * Returns the getter method for a field name in the given class.
     *
     * @param type      the class
     * @param fieldName field name
     * @return getter method for the field, or {@code null} if there is none
     */
    private static Method findGetter(Class<?> type, String fieldName) {
        try {
            return type.getMethod(createGetterName(fieldName), (Class[]) null);
        } catch (SecurityException | NoSuchMethodException ignored) {
        }
        try {
            Method method = type.getMethod(createIsGetterName(fieldName), (Class[]) null);
            if (method.getReturnType() == Boolean.class || method.getReturnType() == Boolean.TYPE) {
                return method;
            }
        } catch (SecurityException | NoSuchMethodException ignored) {
        }
        return null;
    }

    /**
     * Returns the setter method for a field name in the given class.
     *
     * <p>Methods declared by the class are searched first, then all public methods. The first method
     * named {@code setXxx} is returned, regardless of its parameters.</p>
     *
     * @param type      the class
     * @param fieldName field name
     * @return setter method for the field, or {@code null} if there is none
     */
    public static Method findSetter(Class<?> type, String fieldName) {
        String setterName = createSetterName(fieldName);
        Method[] methods = type.getDeclaredMethods();
        for (Method method : methods) {
            if (method.getName().equals(setterName)) {
                return method;
            }
        }
        methods = type.getMethods();
        for (Method method : methods) {
            if (method.getName().equals(setterName)) {
                return method;
            }
        }
        return null;
    }

    /**
     * Returns the public setter method for a field name in the given class whose parameter type is
     * one of the given types.
     *
     * @param type          the class
     * @param fieldName     field name
     * @param mappableTypes set of all mappable types, or {@code null} to accept any parameter type
     *                      (see {@link #findSetter(Class, String)})
     * @return setter method for the field, or {@code null} if there is none
     */
    public static Method findSetter(Class<?> type, String fieldName, Set<Class<?>> mappableTypes) {
        if (mappableTypes == null) {
            return findSetter(type, fieldName);
        }
        String setterName = createSetterName(fieldName);
        for (Class<?> mappableType : mappableTypes) {
            try {
                return type.getMethod(setterName, mappableType);
            } catch (SecurityException | NoSuchMethodException ignored) {
            }
        }
        return null;
    }

    private static String createGetterName(String fieldName) {
        return "get" + fieldName.substring(0, 1).toUpperCase() + fieldName.substring(1);
    }

    private static String createIsGetterName(String fieldName) {
        return "is" + fieldName.substring(0, 1).toUpperCase() + fieldName.substring(1);
    }

    private static String createSetterName(String fieldName) {
        return "set" + fieldName.substring(0, 1).toUpperCase() + fieldName.substring(1);
    }

    /**
     * Returns the raw type of a parameterized collection or map type.
     *
     * @param type the type
     * @return the raw collection or map type, or {@code null} if {@code type} is not a parameterized
     * collection or map type
     */
    public static Class<?> getCollectionType(Type type) {
        if (type instanceof ParameterizedType) {
            Class<?> rawType = (Class<?>) ((ParameterizedType) type).getRawType();
            if ((Collection.class.isAssignableFrom(rawType) ||
                    Map.class.isAssignableFrom(rawType)) && type != void.class) {
                return rawType;
            }
        }
        return null;
    }

    /**
     * Returns the component type of an array type.
     *
     * @param type the type
     * @return the array component type, or {@code null} if {@code type} is not an array type or its
     * component type is not a class
     */
    public static Class<?> getArrayComponentType(Type type) {
        if (type instanceof Class<?>) {
            Class<?> clazz = (Class<?>) type;
            if (clazz.isArray()) {
                return clazz.getComponentType();
            }
        } else if (type instanceof GenericArrayType) {
            Type componentType = ((GenericArrayType) type).getGenericComponentType();
            if (componentType instanceof Class<?>) {
                return (Class<?>) componentType;
            }
        }
        return null;
    }

    /**
     * Returns the element type of a parameterized collection type, or the value type of a
     * parameterized map type.
     *
     * <p>For example, if {@code type} is {@code List<String>}, this method returns {@code String}.
     * If {@code type} is {@code Map<Integer, String>}, it returns {@code String}.</p>
     *
     * @param type the parameterized type
     * @return the element or value type
     * @throws ValidationException if {@code type} is not parameterized or has more than two type arguments
     */
    public static Class<?> getCollectionParameterizedType(Type type) {
        if (type instanceof ParameterizedType) {
            ParameterizedType parameterizedType = (ParameterizedType) type;
            int numTypeArguments = parameterizedType.getActualTypeArguments().length;
            if (numTypeArguments == 1) {
                return (Class<?>) parameterizedType.getActualTypeArguments()[0];
            } else if (numTypeArguments == 2) {
                return (Class<?>) parameterizedType.getActualTypeArguments()[1];
            } else {
                throw new ValidationException("Collection parameterized type must be one for " + type);
            }
        } else {
            throw new ValidationException("Collection " + type + " must be parameterized");
        }
    }

    /**
     * Returns the key type of a parameterized map type.
     *
     * <p>For example, if {@code type} is {@code Map<Integer, String>}, this method returns {@code Integer}.</p>
     *
     * @param type the parameterized type
     * @return the key type, or {@code null} if {@code type} is not a parameterized type with two type arguments
     */
    public static Class<?> getCollectionParameterizedKeyType(Type type) {
        if (type instanceof ParameterizedType) {
            ParameterizedType parameterizedType = (ParameterizedType) type;
            if (parameterizedType.getActualTypeArguments().length != 2) {
                return null;
            }
            return (Class<?>) parameterizedType.getActualTypeArguments()[0];
        } else {
            return null;
        }
    }

    /**
     * Returns the primitive type for a wrapper type.
     * Other types are returned unchanged.
     *
     * @param type the type
     * @return unboxed type
     */
    static Class<?> unbox(Class<?> type) {
        Class<?> returnClass = BOXED_CLASSES.get(type);
        return returnClass == null ? type : returnClass;
    }

    /**
     * Returns the wrapper type for a primitive type.
     * Other types are returned unchanged.
     *
     * @param type the type
     * @return boxed type
     */
    public static Class<?> box(Class<?> type) {
        Class<?> returnClass = UNBOXED_CLASSES.get(type);
        return returnClass == null ? type : returnClass;
    }

    /**
     * Returns an ASM {@code org.objectweb.asm.commons.Method} for a reflective {@code Method}.
     *
     * @param method the method
     * @return the method name and descriptor
     */
    public static org.objectweb.asm.commons.Method getMethodSignature(Method method) {
        return new org.objectweb.asm.commons.Method(method.getName(), org.objectweb.asm.Type.getType(method.getReturnType()),
                getTypes(method.getParameterTypes()));
    }

    /**
     * Returns an ASM {@code org.objectweb.asm.commons.Method} for a reflective {@code Constructor}.
     *
     * @param constructor the constructor
     * @return the constructor name ({@code <init>}) and descriptor
     */
    public static org.objectweb.asm.commons.Method getConstructorSignature(Constructor<?> constructor) {
        return new org.objectweb.asm.commons.Method("<init>", org.objectweb.asm.Type.VOID_TYPE,
                getTypes(constructor.getParameterTypes()));
    }

    /**
     * Returns the parameter names of a method or constructor. The names are only meaningful
     * if the class was compiled with {@code -parameters}; otherwise they are
     * {@code arg0}, {@code arg1}, ...
     *
     * @param executable method or constructor
     * @return parameter names, or {@code null} if the reflected parameters do not match the parameter count
     */
    public static String[] getParameterNames(Executable executable) {
        Parameter[] parameters = executable.getParameters();
        if (parameters.length != executable.getParameterCount()) {
            return null;
        }
        String[] names = new String[parameters.length];
        for (int i = 0; i < parameters.length; i++) {
            names[i] = parameters[i].getName();
        }
        return names;
    }

    private static org.objectweb.asm.Type[] getTypes(Class<?>[] parameterTypes) {
        org.objectweb.asm.Type[] paramTypes = new org.objectweb.asm.Type[parameterTypes.length];
        for (int i = 0; i < parameterTypes.length; i++) {
            paramTypes[i] = org.objectweb.asm.Type.getType(parameterTypes[i]);
        }
        return paramTypes;
    }

}
