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

import java.lang.StackWalker.StackFrame;

/**
 * Utility class to retrieve call stack information.
 */
public class CallStackIntrospector {

    private static final StackWalker STACK_WALKER = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);

    /**
     * Returns the declaring classes of the frames on the current call stack, innermost frame first.
     *
     * @return array of classes
     */
    static Class<?>[] getCallStack() {
        return STACK_WALKER.walk(frames -> frames.map(StackFrame::getDeclaringClass).toArray(Class<?>[]::new));
    }

    /**
     * Returns the class that called the method from which {@code getCaller()} is invoked.
     *
     * <p>For example, if {@code A.foo()} calls {@code B.bar()} and {@code B.bar()} calls
     * {@code getCaller()}, this method returns {@code A}.</p>
     *
     * @return the caller class, or {@code null} if the call stack is not deep enough
     */
    public static Class<?> getCaller() {
        return getCaller(1);
    }

    /**
     * Returns the class at the given level of the call stack.
     *
     * @param level stack level, where 0 is the class that calls this method
     * @return the class at the given level, or {@code null} if the level is outside the call stack
     */
    static Class<?> getCaller(int level) {
        Class<?>[] callStack = getCallStack();
        int baseLevel = findBaseLevel(callStack);
        if (baseLevel + level + 1 < 0 || baseLevel + level + 1 >= callStack.length) {
            return null;
        } else {
            return callStack[baseLevel + level + 1];
        }
    }

    private static int findBaseLevel(Class<?>[] callStack) {
        for (int i = callStack.length - 1; i >= 0; i--) {
            if (callStack[i] == CallStackIntrospector.class) {
                return i;
            }
        }
        return -1;
    }
}
