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

import org.objectweb.asm.ClassWriter;

/**
 * {@link ClassWriter} for generated classes that computes stack map frames.
 *
 * <p>To compute frames, the writer loads types through the class loader of the neighbor class
 * (the class the generated class belongs to) instead of the class loader of QOF. If a type
 * cannot be loaded, for example because it is the class being generated, its common super class
 * is assumed to be {@code java.lang.Object}.</p>
 */
public class GeneratedClassWriter extends ClassWriter {

    private final ClassLoader classLoader;

    /**
     * Creates a class writer that computes the maximum stack size, the maximum number of locals
     * and the stack map frames.
     *
     * @param neighbor the class the generated class belongs to, used to resolve types
     */
    public GeneratedClassWriter(Class<?> neighbor) {
        super(ClassWriter.COMPUTE_FRAMES);
        this.classLoader = neighbor.getClassLoader();
    }

    @Override
    protected ClassLoader getClassLoader() {
        return classLoader != null ? classLoader : super.getClassLoader();
    }

    @Override
    protected String getCommonSuperClass(String type1, String type2) {
        try {
            return super.getCommonSuperClass(type1, type2);
        } catch (TypeNotPresentException e) {
            // one of the types is a class that is being generated - it can't be loaded yet
            return "java/lang/Object";
        }
    }
}
