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

import uk.co.brunella.qof.exception.SqlParserException;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


/**
 * Parser that extracts the parameter and result definitions embedded in an SQL statement.
 *
 * <p>The definitions are removed from the statement; parameter definitions (and result
 * definitions of callable statements) are replaced with {@code ?} placeholders.</p>
 *
 * <p>Parameter definitions have the following form:</p>
 * <p>{@code {%#}} or {@code {type %#}} or {@code {%#.field}} or {@code {type %#.field}}</p>
 * <ul>
 * <li>{@code #} is the index (1..n) or the name of the Java method parameter. Names require
 * classes compiled with the {@code -parameters} option.</li>
 * <li>{@code field} is the name of a field in the mapped Java Bean object. Fields can be chained
 * up to 5 levels, for example {@code {%#.field1.field2}}.</li>
 * <li>{@code type} is the optional name of a mapper ({@code int}, {@code string}, etc.).</li>
 * <li>For array parameters, a separator can be defined between {@code #} characters, for example
 * {@code where name like {%1#or name like#}}. The default separator is a comma.</li>
 * </ul>
 *
 * <p>Result definitions have the following form:</p>
 * <p>{@code {%%}} or {@code {type %%}} or {@code {%%.field}} or {@code {type %%.field}} or
 * {@code {%%*}} or {@code {type %%#}}</p>
 * <ul>
 * <li>{@code field} is the name of a field in the mapped Java Bean object.</li>
 * <li>{@code type} is the optional name of a mapper ({@code int}, {@code string}, etc.).</li>
 * <li>{@code {%%*}} denotes the map key if the method returns a {@code Map}.</li>
 * <li>{@code {%%#}} denotes a constructor parameter, where {@code #} is the index of the
 * parameter (1..n).</li>
 * </ul>
 *
 * <p>In/out definitions for stored procedure calls have the following form:</p>
 * <p>{@code {result definition,parameter definition}} or {@code {parameter definition,result definition}},
 * for example {@code {%%,%1}} or {@code {int %%.id,int %2}}.</p>
 *
 * <p>To define a partial definition, append {@code @#} to the definition, where {@code #} is the part
 * number. Partial definitions are used by custom mapping adapters when more than one column or parameter
 * maps to the same Java object. If the same SQL statement contains more than one partial definition
 * of the same type, append a group name in square brackets, {@code [group]}, to each definition.</p>
 *
 * <p> Examples:
 * <blockquote><pre>
 * select id {int %%.id,%%*}, name {string %%.name} from person where id = {int %1}
 *
 * insert into person (id, name) values ({%1}, {%2})
 *
 * update person set name = {%2} where id = {%1}
 *
 * delete from person where id = {%1}
 *
 * { {%%} = call numberOfPersons({%1}) }
 *
 * { call inout({%1,%%}) }
 *
 * insert into person (id, first_name, last_name) values ({%1}, {name%2@1}, {name%2@2})
 *
 * select width {measurement%%.width@1[width]}, unit_of_measurement_width {measurement%%.width@2[width]},
 *   height {measurement%%.height@1[height]}, unit_of_measurement_height {measurement%%.height@2[height]},
 *   length {measurement%%.length@1[length]}, unit_of_measurement_length {measurement%%.length@2[length]}
 * from product
 * </pre></blockquote>
 */
public class SqlParser {

    // used to replace strings in the SQL
    private static final char REPLACEMENT_CHAR = 0xac; // '¬'
    private static final Pattern RESULT_DEF_PATTERN =
            Pattern.compile("\\{([\\w\\-]+)?%%((\\d+)|\\*|\\.(\\w+))?(@\\d+)?(\\[[\\w]+])?}");
    private static final Pattern PARAMETER_DEF_PATTERN =
            Pattern.compile("\\{([\\w\\-]+)?%(\\d+|[a-zA-Z_$][\\w$]*)((\\.\\w+)(\\.\\w+)?(\\.\\w+)?(\\.\\w+)?(\\.\\w+)?)?(@\\d+)?(\\[[\\w]+])?(#.*#)?}");
    private List<ParameterDefinition> parameterDefs;
    private List<ResultDefinition> resultDefs;
    private List<Integer> openCurlyBrackets;
    private List<Integer> closeCurlyBrackets;
    private int sqlLength;
    private String sql;
    private int sqlIndex = 0;

    /**
     * Creates a parser and parses the given SQL statement.
     *
     * @param sql                 an SQL statement
     * @param isCallableStatement {@code true} if the SQL statement is a stored procedure call
     * @throws SqlParserException if the statement contains an invalid definition
     * @throws uk.co.brunella.qof.exception.ValidationException if the statement contains duplicate
     *                                                          partial definitions
     */
    public SqlParser(String sql, boolean isCallableStatement) {
        parameterDefs = new ArrayList<>();
        resultDefs = new ArrayList<>();
        openCurlyBrackets = new ArrayList<>();
        closeCurlyBrackets = new ArrayList<>();
        sqlLength = sql.length();

        if (sql.indexOf('{') >= 0) {
            this.sql = parse(sql, isCallableStatement);
        } else {
            this.sql = sql;
        }
    }

    /**
     * Returns the extracted parameter definitions.
     *
     * @return extracted parameter definitions
     */
    public ParameterDefinition[] getParameterDefinitions() {
        return parameterDefs.toArray(new ParameterDefinition[0]);
    }

    /**
     * Returns the extracted result definitions.
     *
     * @return extracted result definitions
     */
    public ResultDefinition[] getResultDefinitions() {
        return resultDefs.toArray(new ResultDefinition[0]);
    }

    /**
     * Returns the parsed SQL statement without parameter and result definitions.
     *
     * @return parsed SQL statement without parameter and result definitions
     */
    public String getSql() {
        return sql;
    }

    private String parse(String sql, boolean isCallableStatement) {
        findCurlyBrackets(sql);
        int curlyBracketIndex = 0;

        sql = sql.trim();
        boolean callableInCurlyBrackets = false;
        if (isCallableStatement && sql.charAt(0) == '{' && sql.charAt(sql.length() - 1) == '}') {
            callableInCurlyBrackets = true;
            sql = sql.substring(1, sql.length() - 1);
            openCurlyBrackets.remove(0);
            closeCurlyBrackets.remove(closeCurlyBrackets.size() - 1);
        }

        List<String> saveStrings = new ArrayList<>();
        sql = extractStrings(sql, saveStrings);

        String[] tokenList = sql.split("\\s+");

        String preToken = "";
        StringBuffer sbSql = new StringBuffer();
        sqlIndex = 1;
        for (String token : tokenList) {
            if (token.length() == 0) {
                sbSql.append(' ');
                continue;
            }
            // increment sqlIndex for each '?'
            for (int i = 0; i < token.length(); i++) {
                if (token.charAt(i) == '?') {
                    sqlIndex++;
                }
            }
            if (token.charAt(0) == '{') {
                int indexComma = token.indexOf(',');
                if (indexComma > 0) {
                    String leftToken = token.substring(0, indexComma) + "}";
                    String rightToken = "{" + token.substring(indexComma + 1);
                    if (isCallableStatement) {
                        if (leftToken.contains("%%") && !rightToken.contains("%%") ||
                                !leftToken.contains("%%") && rightToken.contains("%%")) {
                            parseDefinition(leftToken, preToken, sbSql, true, false, curlyBracketIndex);
                            parseDefinition(rightToken, preToken, sbSql, true, true, curlyBracketIndex);
                        } else {
                            int start = openCurlyBrackets.get(curlyBracketIndex);
                            int end = curlyBracketIndex < closeCurlyBrackets.size() ? closeCurlyBrackets.get(curlyBracketIndex) : sqlLength - 1;
                            throw new SqlParserException("Only one parameter and result definition are allowed: " + token, start, end - start + 1);
                        }
                    } else {
                        if (leftToken.contains("%%*")) {
                            parseDefinition(rightToken, preToken, sbSql, false, true, curlyBracketIndex);
                            parseDefinition(leftToken, preToken, sbSql, false, false, curlyBracketIndex);
                        } else if (rightToken.contains("%%*")) {
                            parseDefinition(leftToken, preToken, sbSql, false, true, curlyBracketIndex);
                            parseDefinition(rightToken, preToken, sbSql, false, false, curlyBracketIndex);
                        } else {
                            int start = openCurlyBrackets.get(curlyBracketIndex);
                            int end = curlyBracketIndex < closeCurlyBrackets.size() ? closeCurlyBrackets.get(curlyBracketIndex) : sqlLength - 1;
                            throw new SqlParserException("One of the definitions must be a map key definition: " + token, start, end - start + 1);
                        }
                    }
                } else {
                    parseDefinition(token, preToken, sbSql, isCallableStatement, true, curlyBracketIndex);
                }
                curlyBracketIndex++;
            } else {
                sbSql.append(token).append(' ');
            }
            if (token.charAt(0) != '{') {
                preToken = token;
            }
        }
        sql = mergeStrings(sbSql.toString(), saveStrings);

        if (callableInCurlyBrackets) {
            sql = "{ " + sql + " }";
        }
        @SuppressWarnings("unchecked") List<ResultDefinition> combinedResults =
                (List<ResultDefinition>) PartialDefinitionCombiner.combine(resultDefs);
        resultDefs = combinedResults;

        @SuppressWarnings("unchecked") List<ParameterDefinition> combinedParameters =
                (List<ParameterDefinition>) PartialDefinitionCombiner.combine(parameterDefs);
        parameterDefs = combinedParameters;

        if (openCurlyBrackets.size() != closeCurlyBrackets.size()) {
            throw new SqlParserException("Number of opening and closing curly brackets does not match", 0, sqlLength);
        }

        return sql;
    }

    private void parseDefinition(String token, String preToken, StringBuffer sbSql, boolean isCallableStatement,
                                 boolean insertQuestionMark, int curlyBracketIndex) {
        int index = token.indexOf('%');
        if (index + 1 < token.length() && token.charAt(index + 1) == '%') {
            // result definition
            if (!isCallableStatement) {
                // extract the column name from the previous token
                int wordIndex = preToken.length() - 1;
                while (wordIndex >= 0) {
                    char c = preToken.charAt(wordIndex);
                    if (!Character.isLetterOrDigit(c) && c != '_') {
                        break;
                    }
                    wordIndex--;
                }
                String column = preToken.substring(wordIndex + 1);
                resultDefs.add(parseResultDefinition(token, column, 0, curlyBracketIndex));
            } else {
                resultDefs.add(parseResultDefinition(token, null, sqlIndex, curlyBracketIndex));
            }
            if (insertQuestionMark && isCallableStatement) {
                sqlIndex++;
                sbSql.append("? ");
            }
        } else {
            // parameter definition
            parameterDefs.add(parseParameterDefinition(token, curlyBracketIndex));
            if (insertQuestionMark) {
                sqlIndex++;
                sbSql.append("? ");
            }
        }
    }

    private ResultDefinition parseResultDefinition(String definition, String columnName, int sqlIndex, int curlyBracketIndex) {
        String mappingType;
        String field;
        int constructorParameter = 0;
        boolean isMapKey;
        int partialDefinitionPart = 0;
        String partialDefinitionGroup;

        Matcher matcher = RESULT_DEF_PATTERN.matcher(definition);
        if (matcher.find() && matcher.group().equals(definition)) {
            mappingType = matcher.group(1);
            isMapKey = "*".equals(matcher.group(2));
            if (matcher.group(3) != null) {
                constructorParameter = Integer.valueOf(matcher.group(3));
            }
            field = matcher.group(4);
            if (matcher.group(5) != null) {
                partialDefinitionPart = Integer.valueOf(matcher.group(5).substring(1));
            }
            partialDefinitionGroup = matcher.group(6);

            ResultDefinitionImpl resultDef = new ResultDefinitionImpl();
            resultDef.setType(mappingType);
            if (columnName != null) {
                resultDef.setColumns(new String[]{columnName});
            } else {
                resultDef.setIndexes(new int[]{sqlIndex});
            }
            resultDef.setField(field);
            resultDef.setConstructorParameter(constructorParameter);
            resultDef.setIsMapKey(isMapKey);
            resultDef.setPartialDefinitionPart(partialDefinitionPart);
            resultDef.setPartialDefinitionGroup(partialDefinitionGroup);
            resultDef.setStartPosition(openCurlyBrackets.get(curlyBracketIndex));
            resultDef.setEndPosition(closeCurlyBrackets.get(curlyBracketIndex));
            return resultDef;
        } else {
            int start = openCurlyBrackets.get(curlyBracketIndex);
            int end = curlyBracketIndex < closeCurlyBrackets.size() ? closeCurlyBrackets.get(curlyBracketIndex) : sqlLength - 1;
            throw new SqlParserException("Cannot parse definition: " + definition, start, end - start + 1);
        }
    }

    private ParameterDefinition parseParameterDefinition(String definition, int curlyBracketIndex) {
        int parameterIndex;
        String parameterName;
        String mappingType;
        int partialDefinitionPart = 0;
        String partialDefinitionGroup;
        String parameterSeparator;

        Matcher matcher = PARAMETER_DEF_PATTERN.matcher(definition);
        if (matcher.find() && matcher.group().equals(definition)) {
            mappingType = matcher.group(1);
            String indexOrName = matcher.group(2);
            try {
                parameterIndex = Integer.valueOf(indexOrName);
                parameterName = null;
            } catch (NumberFormatException e) {
                parameterIndex = -1;
                parameterName = indexOrName;
            }
            String[] fields;
            fields = extractFields(matcher);
            if (matcher.group(9) != null) {
                partialDefinitionPart = Integer.valueOf(matcher.group(9).substring(1));
            }
            partialDefinitionGroup = matcher.group(10);
            parameterSeparator = matcher.group(11);
            if (parameterSeparator != null) {
                // space were replaced by REPLACEMENT_CHAR
                parameterSeparator = parameterSeparator.replace(REPLACEMENT_CHAR, ' ');
                parameterSeparator = parameterSeparator.replace('#', ' ');
            }

            ParameterDefinitionImpl parameterDef = new ParameterDefinitionImpl();
            parameterDef.setType(mappingType);
            parameterDef.setParameter(parameterIndex);
            parameterDef.setParameterName(parameterName);
            parameterDef.setFields(fields);
            parameterDef.setIndexes(new int[]{sqlIndex});
            parameterDef.setPartialDefinitionPart(partialDefinitionPart);
            parameterDef.setPartialDefinitionGroup(partialDefinitionGroup);
            parameterDef.setParameterSeparator(parameterSeparator);
            parameterDef.setStartPosition(openCurlyBrackets.get(curlyBracketIndex));
            parameterDef.setEndPosition(closeCurlyBrackets.get(curlyBracketIndex));
            return parameterDef;
        } else {
            int start = openCurlyBrackets.get(curlyBracketIndex);
            int end = curlyBracketIndex < closeCurlyBrackets.size() ? closeCurlyBrackets.get(curlyBracketIndex) : sqlLength - 1;
            throw new SqlParserException("Cannot parse definition: " + definition, start, end - start + 1);
        }
    }

    private String[] extractFields(Matcher matcher) {
        String field1;
        String field2;
        String field3;
        String field4;
        String field5;
        String[] fields;
        field1 = matcher.group(4);
        field2 = matcher.group(5);
        field3 = matcher.group(6);
        field4 = matcher.group(7);
        field5 = matcher.group(8);
        if (field5 == null) {
            if (field4 == null) {
                if (field3 == null) {
                    if (field2 == null) {
                        if (field1 == null) {
                            fields = null;
                        } else {
                            fields = new String[]{field1.substring(1)};
                        }
                    } else {
                        fields = new String[]{field1.substring(1), field2.substring(1)};
                    }
                } else {
                    fields = new String[]{field1.substring(1), field2.substring(1), field3.substring(1)};
                }
            } else {
                fields = new String[]{field1.substring(1), field2.substring(1), field3.substring(1), field4.substring(1)};
            }
        } else {
            fields = new String[]{field1.substring(1), field2.substring(1), field3.substring(1), field4.substring(1), field5.substring(1)};
        }
        return fields;
    }

    private String mergeStrings(String sql, List<String> stringList) {
        StringBuilder sb = new StringBuilder();
        int index = 0;

        for (int i = 0; i < sql.length(); i++) {
            char c = sql.charAt(i);
            if (c == REPLACEMENT_CHAR) {
                sb.append(stringList.get(index++));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private String extractStrings(String sql, List<String> stringList) {
        char quoteChar = '\0';
        boolean inHash = false;
        StringBuilder sb = new StringBuilder();
        StringBuilder sbString = null;

        int i = 0;
        while (i < sql.length()) {
            char c = sql.charAt(i++);
            if (quoteChar == '\0') {
                if (c == '"' || c == '\'') {
                    // begin of string
                    quoteChar = c;
                    sbString = new StringBuilder();
                    sbString.append(c);
                } else {
                    if (c == '{') {
                        quoteChar = c;
                        sb.append(' ');
                    }
                    sb.append(c);
                }
            } else {
                if (quoteChar == '{') {
                    // remove white space from {...} unless it is between #...#
                    if (c == '#') {
                        // toggle inHash
                        inHash = !inHash;
                    }
                    if (c != ' ' && c != '\t' && c != '\n' && c != '\r') {
                        sb.append(c);
                    } else if (inHash) {
                        sb.append(REPLACEMENT_CHAR);
                    }
                    if (c == '}') {
                        quoteChar = '\0';
                        sb.append(' ');
                    }
                } else if (quoteChar == c) {
                    // end of string
                    quoteChar = '\0';
                    sbString.append(c);
                    stringList.add(sbString.toString());
                    sb.append(REPLACEMENT_CHAR);
                } else {
                    sbString.append(c);
                }
            }
        }
        return sb.toString();
    }

    private void findCurlyBrackets(String sql) {
        char quoteChar = '\0';

        int position = 0;
        while (position < sql.length()) {
            char c = sql.charAt(position);
            if (quoteChar == '\0') {
                if (c == '"' || c == '\'') {
                    // begin of string
                    quoteChar = c;
                } else {
                    if (c == '{') {
                        openCurlyBrackets.add(position);
                    } else if (c == '}') {
                        closeCurlyBrackets.add(position);
                    }
                }
            } else {
                if (quoteChar == c) {
                    // end of string
                    quoteChar = '\0';
                }
            }
            position++;
        }
    }
}
