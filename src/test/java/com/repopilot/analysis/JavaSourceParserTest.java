package com.repopilot.analysis;

import com.repopilot.analysis.model.FieldInfo;
import com.repopilot.analysis.model.MethodInfo;
import com.repopilot.analysis.model.ParsedJavaFile;
import com.repopilot.analysis.model.TypeInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JavaSourceParserTest {

    private JavaSourceParser parser;

    @BeforeEach
    void setUp() {
        parser = new JavaSourceParser();
    }

    @Test
    void shouldParseStandardJavaClass() {
        String source = """
                package com.example.demo;

                import java.util.*;
                import org.springframework.stereotype.Service;

                @Service
                public class UserService extends BaseService implements Auditable {

                    private final String name;
                    private int x, y;

                    public UserService(String name) {
                        this.name = name;
                    }

                    @Override
                    public String greet(String user, int count) {
                        return "Hello " + user;
                    }
                }
                """;

        ParsedJavaFile result = parser.parse(source);

        assertTrue(result.parseSuccess());
        assertTrue(result.parseErrors().isEmpty());
        assertEquals("com.example.demo", result.packageName());
        assertEquals(2, result.imports().size());
        assertTrue(result.imports().contains("java.util.*"));
        assertTrue(result.imports().contains("org.springframework.stereotype.Service"));

        assertEquals(1, result.types().size());
        TypeInfo type = result.types().get(0);
        assertEquals("UserService", type.name());
        assertEquals("CLASS", type.kind());
        assertTrue(type.modifiers().contains("public"));
        assertTrue(type.annotations().contains("Service"));
        assertTrue(type.extendedTypes().contains("BaseService"));
        assertTrue(type.implementedTypes().contains("Auditable"));
        assertTrue(type.startLine() > 0 && type.endLine() >= type.startLine());

        // 3 fields total: name, x, y (x and y declared on one line)
        assertEquals(3, type.fields().size());
        FieldInfo nameField = type.fields().get(0);
        assertEquals("name", nameField.name());
        assertEquals("String", nameField.type());
        assertTrue(nameField.modifiers().contains("private"));
        assertTrue(nameField.modifiers().contains("final"));

        // 1 constructor
        assertEquals(1, type.constructors().size());
        assertEquals("UserService", type.constructors().get(0).name());
        assertEquals(1, type.constructors().get(0).parameters().size());

        // 1 method
        assertEquals(1, type.methods().size());
        MethodInfo method = type.methods().get(0);
        assertEquals("greet", method.name());
        assertEquals("String", method.returnType());
        assertEquals(2, method.parameters().size());
        assertEquals("user", method.parameters().get(0).name());
        assertEquals("int", method.parameters().get(1).type());
        assertTrue(method.annotations().contains("Override"));
    }

    @Test
    void shouldParseJava21RecordAndSwitchExpression() {
        String source = """
                package com.example.java21;

                public record Point(int x, int y) implements Comparable<Point> {
                    public String describe(Object obj) {
                        return switch (obj) {
                            case String s -> "String: " + s;
                            case Integer i -> "Int: " + i;
                            default -> "Other";
                        };
                    }

                    @Override
                    public int compareTo(Point other) {
                        return Integer.compare(this.x, other.x);
                    }
                }
                """;

        ParsedJavaFile result = parser.parse(source);

        assertTrue(result.parseSuccess());
        assertEquals(1, result.types().size());
        TypeInfo recordType = result.types().get(0);
        assertEquals("Point", recordType.name());
        assertEquals("RECORD", recordType.kind());
        assertTrue(recordType.implementedTypes().contains("Comparable"));
        assertEquals(2, recordType.methods().size());
    }

    @Test
    void shouldParseInterfaceAndEnum() {
        String source = """
                public interface Repository {
                    void save();
                }

                enum Status {
                    ACTIVE, INACTIVE
                }
                """;

        ParsedJavaFile result = parser.parse(source);

        assertTrue(result.parseSuccess());
        assertEquals(2, result.types().size());
        assertEquals("INTERFACE", result.types().get(0).kind());
        assertEquals("ENUM", result.types().get(1).kind());
    }

    @Test
    void shouldHandleMalformedJavaGracefully() {
        String brokenSource = """
                public class Broken {
                    public void test( {
                        int a = ;
                }
                """;

        ParsedJavaFile result = parser.parse(brokenSource);

        assertFalse(result.parseSuccess());
        assertFalse(result.parseErrors().isEmpty());
        assertTrue(result.types().isEmpty());
    }

    @Test
    void shouldHandleNullAndBlankInput() {
        ParsedJavaFile nullResult = parser.parse(null);
        assertFalse(nullResult.parseSuccess());
        assertFalse(nullResult.parseErrors().isEmpty());

        ParsedJavaFile blankResult = parser.parse("   \n\t  ");
        assertFalse(blankResult.parseSuccess());
        assertFalse(blankResult.parseErrors().isEmpty());
    }
}