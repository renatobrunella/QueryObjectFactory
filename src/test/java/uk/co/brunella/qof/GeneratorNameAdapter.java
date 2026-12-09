package uk.co.brunella.qof;

import org.objectweb.asm.commons.Method;
import uk.co.brunella.qof.codegen.MethodGenerator;
import uk.co.brunella.qof.codegen.Local;
import org.objectweb.asm.Label;
import org.objectweb.asm.Type;
import uk.co.brunella.qof.adapter.GeneratorMappingAdapter;
import uk.co.brunella.qof.mapping.ParameterMapping;
import uk.co.brunella.qof.mapping.ResultMapping;

import java.util.HashSet;
import java.util.Set;

import static uk.co.brunella.qof.codegen.Constants.*;


public class GeneratorNameAdapter implements GeneratorMappingAdapter {

    private final static Type TYPE_Name = Type.getType(Name.class);
    private final static Method SIG_Name_Constructor = new Method("<init>", "(Ljava/lang/String;Ljava/lang/String;)V");
    private final static Method SIG_getFirstName = new Method("getFirstName", "()Ljava/lang/String;");
    private final static Method SIG_getLastName = new Method("getLastName", "()Ljava/lang/String;");
    private final static int[] types = new int[]{java.sql.Types.VARCHAR, java.sql.Types.VARCHAR};

    public Set<Class<?>> getTypes() {
        Set<Class<?>> types = new HashSet<>();
        types.add(Name.class);
        return types;
    }

    public void generateFromResult(ResultMapping resultMapping, MethodGenerator co, Local result, int[] indexes) {
        co.newInstance(TYPE_Name);
        co.dup();
        co.loadLocal(result);
        co.push(indexes[0]);
        co.invokeInterface(result.getType(), SIG_getString);
        co.loadLocal(result);
        co.push(indexes[1]);
        co.invokeInterface(result.getType(), SIG_getString);
        co.invokeConstructor(TYPE_Name, SIG_Name_Constructor);
    }

    public void generateFromResultSet(ResultMapping resultMapping, MethodGenerator co, Local resultSet, String[] columns) {
        co.newInstance(TYPE_Name);
        co.dup();
        co.loadLocal(resultSet);
        co.push(columns[0]);
        co.invokeInterface(TYPE_ResultSet, SIG_getStringNamed);
        co.loadLocal(resultSet);
        co.push(columns[1]);
        co.invokeInterface(TYPE_ResultSet, SIG_getStringNamed);
        co.invokeConstructor(TYPE_Name, SIG_Name_Constructor);
    }

    public void generateToPreparedStatement(ParameterMapping parameterMapping, MethodGenerator co, Local preparedStatement, int[] indexes, Local indexOffset) {
        // value is on the stack
        Label labelNull = co.newLabel();
        Label labelEnd = co.newLabel();
        Local value = co.makeLocal(TYPE_Name);
        co.checkCast(TYPE_Name);
        co.dup();
        co.storeLocal(value);
        co.ifNull(labelNull);

        co.loadLocal(preparedStatement);
        co.dup();
        co.push(indexes[0]);
        if (indexOffset != null) {
            co.loadLocal(indexOffset);
            co.math(MethodGenerator.ADD, TYPE_int);
        }
        co.loadLocal(value);
        co.invokeVirtual(TYPE_Name, SIG_getFirstName);
        co.invokeInterface(TYPE_PreparedStatement, SIG_setString);

        co.push(indexes[1]);
        if (indexOffset != null) {
            co.loadLocal(indexOffset);
            co.math(MethodGenerator.ADD, TYPE_int);
        }
        co.loadLocal(value);
        co.invokeVirtual(TYPE_Name, SIG_getLastName);
        co.invokeInterface(TYPE_PreparedStatement, SIG_setString);

        co.goTo(labelEnd);

        co.mark(labelNull);
        co.loadLocal(preparedStatement);
        co.dup();
        co.push(indexes[0]);
        if (indexOffset != null) {
            co.loadLocal(indexOffset);
            co.math(MethodGenerator.ADD, TYPE_int);
        }
        co.push(java.sql.Types.VARCHAR);
        co.invokeInterface(TYPE_PreparedStatement, SIG_setNull);

        co.push(indexes[1]);
        if (indexOffset != null) {
            co.loadLocal(indexOffset);
            co.math(MethodGenerator.ADD, TYPE_int);
        }
        co.push(java.sql.Types.VARCHAR);
        co.invokeInterface(TYPE_PreparedStatement, SIG_setNull);

        co.mark(labelEnd);
    }

    public void generateRegisterOutputParameters(ResultMapping resultMapping, MethodGenerator co, Local callableStatement,
                                                 int[] indexes) {
        co.loadLocal(callableStatement);
        co.push(indexes[0]);
        co.push(java.sql.Types.VARCHAR);
        co.invokeInterface(TYPE_CallableStatement, SIG_registerOutParameter);
        co.loadLocal(callableStatement);
        co.push(indexes[1]);
        co.push(java.sql.Types.VARCHAR);
        co.invokeInterface(TYPE_CallableStatement, SIG_registerOutParameter);
    }

    public int getNumberOfColumns() {
        return 2;
    }

    public int[] preferredSqlTypes() {
        return types;
    }
}
