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

import java.util.HashMap;
import java.util.Map;

/**
 * Thread-safe cache of generated classes, keyed by an array of classes.
 *
 * <p>The cache entries are attached to the first key class that is not a JDK class, so they are
 * released together with the class loader of that class. If all key classes are JDK classes, the
 * entries are attached to QOF's class loader.</p>
 */
public final class ClassGenerationCache {

    /*
     * The cache for generated classes is attached to the first key class that is not a JDK class (the class the generated class
     * belongs to). The generated classes live in that class' class loader (or a child of it), so the cache
     * entries can be garbage collected together with the class loader. A map keyed by class loader would
     * keep the class loader alive because the cached classes reference it.
     */
    private static final ClassValue<Map<String, Class<?>>> cache = new ClassValue<>() {
        @Override
        protected Map<String, Class<?>> computeValue(Class<?> type) {
            return new HashMap<>();
        }
    };

    ClassGenerationCache() {
    }

    /**
     * Returns the cached class for the given key.
     *
     * <p>If no class is cached for the key, this method marks the key as pending and returns
     * {@code null}; the caller must then generate the class and call
     * {@link #putCachedClass(Class, Class[])}, passing {@code null} if generation failed. If the key
     * is pending because another thread is generating the class, this method waits until that
     * thread calls {@code putCachedClass}.</p>
     *
     * @param key key for the cached class
     * @return the cached class, or {@code null} if the caller must generate it
     */
    public static Class<?> getCachedClass(Class<?>... key) {
        Map<String, Class<?>> classCache = getClassCache(key);
        boolean interrupted = false;
        synchronized (classCache) {
            Class<?> clazz = classCache.get(createMapKey(key));
            while (clazz == GENERATION_PENDING.class) {
                try {
                    // wait till the class is generated
                    classCache.wait();
                } catch (InterruptedException e) {
                    // keep waiting - the class is needed - but restore the interrupt afterwards
                    interrupted = true;
                }
                clazz = classCache.get(createMapKey(key));
            }
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
            if (clazz == null) {
                classCache.put(createMapKey(key), GENERATION_PENDING.class);
            }
            return clazz;
        }
    }

    /**
     * Puts a class into the cache under the given key and wakes up threads waiting for it.
     * If {@code clazz} is {@code null}, the key is removed instead.
     *
     * @param clazz the class to cache, or {@code null}
     * @param key   the key
     */
    public static void putCachedClass(Class<?> clazz, Class<?>... key) {
        Map<String, Class<?>> classCache = getClassCache(key);
        synchronized (classCache) {
            if (clazz == null) {
                classCache.remove(createMapKey(key));
            } else {
                classCache.put(createMapKey(key), clazz);
            }
            classCache.notifyAll();
        }
    }

    private static String createMapKey(Class<?>... key) {
        StringBuilder sb = new StringBuilder();
        for (Class<?> clazz : key) {
            sb.append(clazz.getName());
            sb.append('%');
        }
        return sb.toString();
    }

    private static Map<String, Class<?>> getClassCache(Class<?>... key) {
        // attach the cache to the first key class that is not a JDK class (e.g. the factory of a delegator
        // for java.util.ArrayList) - the generated class lives in that class' class loader (or a child of it)
        for (Class<?> clazz : key) {
            if (clazz.getClassLoader() != null) {
                return cache.get(clazz);
            }
        }
        // only JDK classes - the generated class lives in a child of QOF's class loader
        return cache.get(ClassGenerationCache.class);
    }

    private static final class GENERATION_PENDING {
    }
}
