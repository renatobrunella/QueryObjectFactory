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

/**
 * A range of bytecode, used to define the protected range of a try/catch block.
 *
 * <p>A block is created by {@link MethodGenerator#beginBlock()}, which marks its start, and is
 * closed with {@link #end()}.</p>
 */
public final class Block {

    private final MethodGenerator generator;
    private final Label start;
    private Label end;

    Block(MethodGenerator generator) {
        this.generator = generator;
        this.start = generator.mark();
    }

    /**
     * Marks the end of the block at the current position.
     *
     * @throws IllegalStateException if the end of the block has already been marked
     */
    public void end() {
        if (end != null) {
            throw new IllegalStateException("end of block already set");
        }
        end = generator.mark();
    }

    public Label getStart() {
        return start;
    }

    public Label getEnd() {
        return end;
    }
}
