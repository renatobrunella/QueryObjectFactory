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
package uk.co.brunella.qof.parser;

/**
 * Parameter or result definition embedded in an SQL statement.
 */
public interface Definition {

    /**
     * Returns the mapping type ({@code string}, {@code int}, etc.), or {@code null} if no type is defined.
     *
     * @return the mapping type
     */
    String getType();

    /**
     * Returns {@code true} if the definition is a partial definition that must be combined with
     * other parts.
     *
     * @return {@code true} if the definition is partial
     */
    boolean isPartialDefinition();

    /**
     * Returns the part number of the partial definition.
     *
     * @return part number of the partial definition, or 0 if the definition is not partial
     */
    int getPartialDefinitionPart();

    /**
     * Returns the group name of the partial definition, or {@code null} if no group is defined.
     *
     * @return group name of the partial definition, or {@code null}
     */
    String getPartialDefinitionGroup();
}
