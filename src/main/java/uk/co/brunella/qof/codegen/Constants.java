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
package uk.co.brunella.qof.codegen;

import org.objectweb.asm.commons.Method;
import org.objectweb.asm.Type;
import uk.co.brunella.qof.session.DefaultSessionRunner;
import uk.co.brunella.qof.session.SessionPolicy;
import uk.co.brunella.qof.session.TransactionRunnable;

/**
 * Internal - constants for ASM types, method definitions, field names and exception messages.
 */
public final class Constants {

    public static final String FIELD_NAME_DEFAULT_FETCH_SIZE = "DEFAULT_FETCH_SIZE";
    public static final String FIELD_NAME_DEFAULT_BATCH_SIZE = "DEFAULT_BATCH_SIZE";
    public static final String EXCEPTION_COLLECTIONS_DIFFERENT_SIZE = "Input collections have different size";
    public static final String EXCEPTION_EMPTY_RESULT = "Empty result set returned";
    public static final String EXCEPTION_MORE_THAN_ONE_RESULT = "More than one result in result set";
    public static final String FIELD_NAME_BATCH_SIZE = "batchSize";
    public static final String FIELD_NAME_FETCH_SIZE = "fetchSize";
    public static final String FIELD_NAME_FIRST_RESULT = "firstResult";
    public static final String FIELD_NAME_MAX_RESULTS = "maxResults";
    // types
    public static final Type TYPE_Object = Type.getType("Ljava/lang/Object;");
    public static final Type TYPE_Byte = Type.getType("Ljava/lang/Byte;");
    public static final Type TYPE_Boolean = Type.getType("Ljava/lang/Boolean;");
    public static final Type TYPE_Short = Type.getType("Ljava/lang/Short;");
    public static final Type TYPE_Integer = Type.getType("Ljava/lang/Integer;");
    public static final Type TYPE_Long = Type.getType("Ljava/lang/Long;");
    public static final Type TYPE_Float = Type.getType("Ljava/lang/Float;");
    public static final Type TYPE_Double = Type.getType("Ljava/lang/Double;");
    public static final Type TYPE_Date = Type.getType("Ljava/util/Date;");
    public static final Type TYPE_String = Type.getType("Ljava/lang/String;");
    public static final Type TYPE_Character = Type.getType("Ljava/lang/Character;");
    public static final Type TYPE_byte = Type.getType("B");
    public static final Type TYPE_boolean = Type.getType("Z");
    public static final Type TYPE_short = Type.getType("S");
    public static final Type TYPE_int = Type.getType("I");
    public static final Type TYPE_long = Type.getType("J");
    public static final Type TYPE_float = Type.getType("F");
    public static final Type TYPE_double = Type.getType("D");
    public static final Type TYPE_char = Type.getType("C");
    public static final Type TYPE_intArray = Type.getType("[I");
    public static final Type TYPE_Throwable = Type.getType("Ljava/lang/Throwable;");
    public static final Type TYPE_RuntimeException = Type.getType("Ljava/lang/RuntimeException;");
    public static final Type TYPE_SystemException = Type.getType("Luk/co/brunella/qof/session/SystemException;");
    public static final Type TYPE_Collection = Type.getType("Ljava/util/Collection;");
    public static final Type TYPE_Map = Type.getType("Ljava/util/Map;");
    public static final Type TYPE_Iterator = Type.getType("Ljava/util/Iterator;");
    public static final Type TYPE_List = Type.getType("Ljava/util/List;");
    public static final Type TYPE_ArrayList = Type.getType("Ljava/util/ArrayList;");
    public static final Type TYPE_HashSet = Type.getType("Ljava/util/HashSet;");
    public static final Type TYPE_HashMap = Type.getType("Ljava/util/HashMap;");
    public static final Type TYPE_Connection = Type.getType("Ljava/sql/Connection;");
    public static final Type TYPE_Statement = Type.getType("Ljava/sql/Statement;");
    public static final Type TYPE_PreparedStatement = Type.getType("Ljava/sql/PreparedStatement;");
    public static final Type TYPE_CallableStatement = Type.getType("Ljava/sql/CallableStatement;");
    public static final Type TYPE_ResultSet = Type.getType("Ljava/sql/ResultSet;");
    public static final Type TYPE_SQLException = Type.getType("Ljava/sql/SQLException;");
    public static final Type TYPE_sqlDate = Type.getType("Ljava/sql/Date;");
    public static final Type TYPE_sqlTime = Type.getType("Ljava/sql/Time;");
    public static final Type TYPE_sqlTimestamp = Type.getType("Ljava/sql/Timestamp;");
    public static final Type TYPE_System = Type.getType("Ljava/lang/System;");
    public static final Method SIG_init = new Method("init", "()V");
    // methods of Connection/PreparedStament/CallableStatement
    public static final Method SIG_prepareStatement = new Method("prepareStatement",
            "(Ljava/lang/String;)Ljava/sql/PreparedStatement;");
    public static final Method SIG_prepareCall = new Method("prepareCall",
            "(Ljava/lang/String;)Ljava/sql/CallableStatement;");
    public static final Method SIG_setNull = new Method("setNull", "(II)V");
    public static final Method SIG_setByte = new Method("setByte", "(IB)V");
    public static final Method SIG_getByte = new Method("getByte", "(I)B");
    public static final Method SIG_getByteNamed = new Method("getByte", "(Ljava/lang/String;)B");
    public static final Method SIG_setShort = new Method("setShort", "(IS)V");
    public static final Method SIG_getShort = new Method("getShort", "(I)S");
    public static final Method SIG_getShortNamed = new Method("getShort", "(Ljava/lang/String;)S");
    public static final Method SIG_setInt = new Method("setInt", "(II)V");
    public static final Method SIG_getInt = new Method("getInt", "(I)I");
    public static final Method SIG_getIntNamed = new Method("getInt", "(Ljava/lang/String;)I");
    public static final Method SIG_setLong = new Method("setLong", "(IJ)V");
    public static final Method SIG_getLong = new Method("getLong", "(I)J");
    public static final Method SIG_getLongNamed = new Method("getLong", "(Ljava/lang/String;)J");
    public static final Method SIG_setFloat = new Method("setFloat", "(IF)V");
    public static final Method SIG_getFloat = new Method("getFloat", "(I)F");
    public static final Method SIG_getFloatNamed = new Method("getFloat", "(Ljava/lang/String;)F");
    public static final Method SIG_setDouble = new Method("setDouble", "(ID)V");
    public static final Method SIG_getDouble = new Method("getDouble", "(I)D");
    public static final Method SIG_getDoubleNamed = new Method("getDouble", "(Ljava/lang/String;)D");
    public static final Method SIG_setBoolean = new Method("setBoolean", "(IZ)V");
    public static final Method SIG_getBoolean = new Method("getBoolean", "(I)Z");
    public static final Method SIG_getBooleanNamed = new Method("getBoolean", "(Ljava/lang/String;)Z");
    public static final Method SIG_setString = new Method("setString", "(ILjava/lang/String;)V");
    public static final Method SIG_getString = new Method("getString", "(I)Ljava/lang/String;");
    public static final Method SIG_getStringNamed = new Method("getString", "(Ljava/lang/String;)Ljava/lang/String;");
    public static final Method SIG_setDate = new Method("setDate", "(ILjava/sql/Date;)V");
    public static final Method SIG_getDate = new Method("getDate", "(I)Ljava/sql/Date;");
    public static final Method SIG_getDateNamed = new Method("getDate", "(Ljava/lang/String;)Ljava/sql/Date;");
    public static final Method SIG_setTime = new Method("setTime", "(ILjava/sql/Time;)V");
    public static final Method SIG_getTime = new Method("getTime", "(I)Ljava/sql/Time;");
    public static final Method SIG_getTimeNamed = new Method("getTime", "(Ljava/lang/String;)Ljava/sql/Time;");
    public static final Method SIG_setTimestamp = new Method("setTimestamp", "(ILjava/sql/Timestamp;)V");
    public static final Method SIG_getTimestamp = new Method("getTimestamp", "(I)Ljava/sql/Timestamp;");
    public static final Method SIG_getTimestampNamed = new Method("getTimestamp", "(Ljava/lang/String;)Ljava/sql/Timestamp;");
    public static final Method SIG_wasNull = new Method("wasNull", "()Z");
    public static final Method SIG_next = new Method("next", "()Z");
    public static final Method SIG_close = new Method("close", "()V");
    public static final Method SIG_executeQuery = new Method("executeQuery", "()Ljava/sql/ResultSet;");
    public static final Method SIG_execute = new Method("execute", "()Z");
    public static final Method SIG_executeUpdate = new Method("executeUpdate", "()I");
    public static final Method SIG_executeBatch = new Method("executeBatch", "()[I");
    public static final Method SIG_addBatch = new Method("addBatch", "()V");
    public static final Method SIG_setFetchSize = new Method("setFetchSize", "(I)V");
    public static final Method SIG_registerOutParameter = new Method("registerOutParameter", "(II)V");
    public static final Method SIG_byteValue = new Method("byteValue", "()B");
    public static final Method SIG_shortValue = new Method("shortValue", "()S");
    public static final Method SIG_intValue = new Method("intValue", "()I");
    public static final Method SIG_longValue = new Method("longValue", "()J");
    public static final Method SIG_floatValue = new Method("floatValue", "()F");
    public static final Method SIG_doubleValue = new Method("doubleValue", "()D");
    public static final Method SIG_booleanValue = new Method("booleanValue", "()Z");
    public static final Method SIG_getTimeLong = new Method("getTime", "()J");
    public static final Method SIG_Constructor_int = new Method("<init>", "(I)V");
    public static final Method SIG_size = new Method("size", "()I");
    public static final Method SIG_iterator = new Method("iterator", "()Ljava/util/Iterator;");
    public static final Method SIG_hasNext = new Method("hasNext", "()Z");
    public static final Method SIG_iterator_next = new Method("next", "()Ljava/lang/Object;");
    public static final Method SIG_add = new Method("add", "(Ljava/lang/Object;)Z");
    public static final Method SIG_put = new Method("put", "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;");
    public static final Method SIG_getConnection = new Method("getConnection", "()Ljava/sql/Connection;");
    public static final Method SIG_postGetConnection = new Method("postGetConnection", "(Ljava/sql/Connection;)V");
    public static final Method SIG_ungetConnection = new Method("ungetConnection", "(Ljava/sql/Connection;)V");
    public static final Method SIG_setConnection = new Method("setConnection", "(Ljava/sql/Connection;)V");
    public static final Method SIG_toString = new Method("toString", "()Ljava/lang/String;");
    public static final Method SIG_length = new Method("length", "()I");
    public static final Method SIG_arraycopy = new Method("arraycopy", "(Ljava/lang/Object;ILjava/lang/Object;II)V");
    public static final Method SIG_Byte_valueOf = new Method("valueOf", "(B)Ljava/lang/Byte;");
    public static final Method SIG_Short_valueOf = new Method("valueOf", "(S)Ljava/lang/Short;");
    public static final Method SIG_Integer_valueOf = new Method("valueOf", "(I)Ljava/lang/Integer;");
    public static final Method SIG_Long_valueOf = new Method("valueOf", "(J)Ljava/lang/Long;");
    public static final Method SIG_Float_valueOf = new Method("valueOf", "(F)Ljava/lang/Float;");
    public static final Method SIG_Double_valueOf = new Method("valueOf", "(D)Ljava/lang/Double;");
    public static final Method SIG_Character_valueOf = new Method("valueOf", "(C)Ljava/lang/Character;");
    public static final Method SIG_Boolean_valueOf = new Method("valueOf", "(Z)Ljava/lang/Boolean;");
    public static final Method SIG_Byte_byteValue = new Method("byteValue", "()B");
    public static final Method SIG_Short_shortValue = new Method("shortValue", "()S");
    public static final Method SIG_Integer_intValue = new Method("intValue", "()I");
    public static final Method SIG_Long_longValue = new Method("longValue", "()J");
    public static final Method SIG_Float_floatValue = new Method("floatValue", "()F");
    public static final Method SIG_Double_doubleValue = new Method("doubleValue", "()D");
    public static final Method SIG_Character_charValue = new Method("charValue", "()C");
    public static final Method SIG_Boolean_booleanValue = new Method("booleanValue", "()Z");
    public static final Method SIG_getCause = new Method("getCause", "()Ljava/lang/Throwable;");
    public static final Method SIG_getMessage = new Method("getMessage", "()Ljava/lang/String;");
    public static final Type TYPE_SessionPolicy = Type.getType(SessionPolicy.class);
    public static final Type TYPE_TransactionRunnable = Type.getType(TransactionRunnable.class);
    public static final Method SIG_TransactionRunnable_run = new Method("run", "(Ljava/sql/Connection;[Ljava/lang/Object;)Ljava/lang/Object;");
    public static final Type TYPE_DefaultSessionRunner = Type.getType(DefaultSessionRunner.class);
    public static final Method SIG_DefaultSessionRunner_execute =
            new Method("execute", "(Luk/co/brunella/qof/session/TransactionRunnable;Ljava/lang/String;Luk/co/brunella/qof/session/SessionPolicy;[Ljava/lang/Object;)Ljava/lang/Object;");
    public static final Method SIG_DefaultSessionRunner_executeBeanManaged =
            new Method("executeBeanManaged", "(Luk/co/brunella/qof/session/TransactionRunnable;Ljava/lang/String;Luk/co/brunella/qof/session/SessionPolicy;[Ljava/lang/Object;)Ljava/lang/Object;");
    public static final Method SIG_DefaultSessionRunner_executeContainerManaged =
            new Method("executeContainerManaged", "(Luk/co/brunella/qof/session/TransactionRunnable;Ljava/lang/String;Luk/co/brunella/qof/session/SessionPolicy;[Ljava/lang/Object;)Ljava/lang/Object;");

    private Constants() {
    }
}
