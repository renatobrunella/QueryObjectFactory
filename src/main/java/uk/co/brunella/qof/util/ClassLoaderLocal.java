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
package uk.co.brunella.qof.util;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/**
 * Holds one value per class loader without keeping the class loader alive.
 *
 * <p>Values registered by an application typically reference the application's class loader
 * (for example, a custom adapter or customizer is an instance of an application class). Keeping such
 * values in a map keyed by the class loader, even a {@code WeakHashMap}, prevents the class
 * loader from being garbage collected after the application is undeployed.</p>
 *
 * <p>Instead, the value is attached to a class defined by that class loader (the "anchor") using a
 * {@link ClassValue}. The value is then only reachable through the class loader itself, so the class
 * loader, its classes and the value can be collected together. The anchor is the first class passed
 * for a class loader, usually the caller of the public registration methods.</p>
 *
 * <p>The {@code null} class loader, a {@code null} anchor and an anchor loaded by the bootstrap class
 * loader all address the global value.</p>
 *
 * @param <T> type of the value
 */
public final class ClassLoaderLocal<T> {

    private final Map<ClassLoader, WeakReference<Class<?>>> anchors = new WeakHashMap<>();
    private final ClassValue<Holder<T>> values = new ClassValue<>() {
        @Override
        protected Holder<T> computeValue(Class<?> type) {
            return new Holder<>();
        }
    };
    private final Holder<T> global = new Holder<>();

    /**
     * Returns the value for a class loader.
     *
     * @param classLoader class loader, or {@code null} for the global value
     * @return the value, or {@code null} if none is set
     */
    public synchronized T get(ClassLoader classLoader) {
        Holder<T> holder = findHolder(classLoader);
        return holder == null ? null : holder.value;
    }

    /**
     * Sets the value for the class loader of a class.
     *
     * @param anchor class whose class loader the value belongs to, or {@code null} for the global value
     * @param value  the value, or {@code null} to remove it
     */
    public synchronized void set(Class<?> anchor, T value) {
        getHolder(anchor).value = value;
    }

    /**
     * Returns the value for the class loader of a class, creating it with {@code supplier} if none is set.
     *
     * @param anchor   class whose class loader the value belongs to, or {@code null} for the global value
     * @param supplier creates the value if none is set
     * @return the value
     */
    public synchronized T computeIfAbsent(Class<?> anchor, Supplier<? extends T> supplier) {
        Holder<T> holder = getHolder(anchor);
        if (holder.value == null) {
            holder.value = supplier.get();
        }
        return holder.value;
    }

    /**
     * Removes the value for a class loader.
     *
     * @param classLoader class loader, or {@code null} for the global value
     */
    public synchronized void remove(ClassLoader classLoader) {
        Holder<T> holder = findHolder(classLoader);
        if (holder != null) {
            holder.value = null;
        }
    }

    private Holder<T> findHolder(ClassLoader classLoader) {
        if (classLoader == null) {
            return global;
        }
        WeakReference<Class<?>> reference = anchors.get(classLoader);
        Class<?> anchor = reference == null ? null : reference.get();
        return anchor == null ? null : values.get(anchor);
    }

    private Holder<T> getHolder(Class<?> anchor) {
        if (anchor == null || anchor.getClassLoader() == null) {
            return global;
        }
        ClassLoader classLoader = anchor.getClassLoader();
        WeakReference<Class<?>> reference = anchors.get(classLoader);
        Class<?> existing = reference == null ? null : reference.get();
        if (existing == null) {
            // the anchor stays alive as long as its class loader - a weak reference is sufficient
            anchors.put(classLoader, new WeakReference<>(anchor));
            existing = anchor;
        }
        return values.get(existing);
    }

    private static final class Holder<T> {
        private T value;
    }
}
