package com.repopilot.analysis;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.AnnotationDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.nodeTypes.NodeWithAnnotations;
import com.github.javaparser.ast.nodeTypes.NodeWithModifiers;
import com.repopilot.analysis.model.ConstructorInfo;
import com.repopilot.analysis.model.FieldInfo;
import com.repopilot.analysis.model.MethodInfo;
import com.repopilot.analysis.model.ParameterInfo;
import com.repopilot.analysis.model.ParsedJavaFile;
import com.repopilot.analysis.model.TypeInfo;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class JavaSourceParser {

    private final ParserConfiguration parserConfiguration;

    public JavaSourceParser() {
        this.parserConfiguration = new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21);
    }

    public ParsedJavaFile parse(String sourceCode) {
        if (sourceCode == null || sourceCode.isBlank()) {
            return ParsedJavaFile.failed(List.of("Source code is null or blank"));
        }

        // Create a fresh JavaParser per call since JavaParser instances are not thread-safe
        JavaParser javaParser = new JavaParser(parserConfiguration);
        ParseResult<CompilationUnit> result = javaParser.parse(sourceCode);

        List<String> errors = result.getProblems().stream()
                .map(problem -> problem.getVerboseMessage())
                .toList();

        if (!result.isSuccessful() || result.getResult().isEmpty()) {
            return ParsedJavaFile.failed(errors.isEmpty() ? List.of("Unknown parse error") : errors);
        }

        CompilationUnit cu = result.getResult().get();

        String packageName = cu.getPackageDeclaration()
                .map(pd -> pd.getNameAsString())
                .orElse("");

        List<String> imports = cu.getImports().stream()
                .map(imp -> imp.getNameAsString() + (imp.isAsterisk() ? ".*" : ""))
                .toList();

        List<TypeInfo> types = cu.getTypes().stream()
                .map(this::extractTypeInfo)
                .toList();

        return new ParsedJavaFile(packageName, imports, types, true, errors);
    }

    private TypeInfo extractTypeInfo(TypeDeclaration<?> typeDecl) {
        String kind = resolveKind(typeDecl);
        List<String> extendedTypes = new ArrayList<>();
        List<String> implementedTypes = new ArrayList<>();

        if (typeDecl instanceof ClassOrInterfaceDeclaration cid) {
            cid.getExtendedTypes().forEach(t -> extendedTypes.add(t.getNameAsString()));
            cid.getImplementedTypes().forEach(t -> implementedTypes.add(t.getNameAsString()));
        } else if (typeDecl instanceof RecordDeclaration rd) {
            rd.getImplementedTypes().forEach(t -> implementedTypes.add(t.getNameAsString()));
        } else if (typeDecl instanceof EnumDeclaration ed) {
            ed.getImplementedTypes().forEach(t -> implementedTypes.add(t.getNameAsString()));
        }

        List<FieldInfo> fields = extractFields(typeDecl.getFields());
        List<ConstructorInfo> constructors = typeDecl.getConstructors().stream()
                .map(this::extractConstructor)
                .toList();
        List<MethodInfo> methods = typeDecl.getMethods().stream()
                .map(this::extractMethod)
                .toList();

        return new TypeInfo(
                typeDecl.getNameAsString(),
                kind,
                extractModifiers(typeDecl),
                extractAnnotations(typeDecl),
                extendedTypes,
                implementedTypes,
                fields,
                constructors,
                methods,
                getStartLine(typeDecl),
                getEndLine(typeDecl)
        );
    }

    private String resolveKind(TypeDeclaration<?> typeDecl) {
        if (typeDecl instanceof ClassOrInterfaceDeclaration cid) {
            return cid.isInterface() ? "INTERFACE" : "CLASS";
        }
        if (typeDecl instanceof RecordDeclaration) {
            return "RECORD";
        }
        if (typeDecl instanceof EnumDeclaration) {
            return "ENUM";
        }
        if (typeDecl instanceof AnnotationDeclaration) {
            return "ANNOTATION";
        }
        return "UNKNOWN";
    }

    private List<FieldInfo> extractFields(List<FieldDeclaration> fieldDeclarations) {
        List<FieldInfo> fields = new ArrayList<>();
        for (FieldDeclaration fd : fieldDeclarations) {
            List<String> modifiers = extractModifiers(fd);
            List<String> annotations = extractAnnotations(fd);
            int line = getStartLine(fd);

            fd.getVariables().forEach(var -> fields.add(new FieldInfo(
                    var.getNameAsString(),
                    var.getTypeAsString(),
                    modifiers,
                    annotations,
                    line
            )));
        }
        return fields;
    }

    private ConstructorInfo extractConstructor(ConstructorDeclaration cd) {
        List<ParameterInfo> params = cd.getParameters().stream()
                .map(p -> new ParameterInfo(p.getNameAsString(), p.getTypeAsString()))
                .toList();

        return new ConstructorInfo(
                cd.getNameAsString(),
                params,
                extractModifiers(cd),
                extractAnnotations(cd),
                getStartLine(cd),
                getEndLine(cd)
        );
    }

    private MethodInfo extractMethod(MethodDeclaration md) {
        List<ParameterInfo> params = md.getParameters().stream()
                .map(p -> new ParameterInfo(p.getNameAsString(), p.getTypeAsString()))
                .toList();

        return new MethodInfo(
                md.getNameAsString(),
                md.getTypeAsString(),
                params,
                extractModifiers(md),
                extractAnnotations(md),
                getStartLine(md),
                getEndLine(md)
        );
    }

    private List<String> extractModifiers(NodeWithModifiers<?> node) {
        return node.getModifiers().stream()
                .map(m -> m.getKeyword().asString())
                .toList();
    }

    private List<String> extractAnnotations(NodeWithAnnotations<?> node) {
        return node.getAnnotations().stream()
                .map(a -> a.getNameAsString())
                .toList();
    }

    private int getStartLine(Node node) {
        return node.getBegin().map(pos -> pos.line).orElse(-1);
    }

    private int getEndLine(Node node) {
        return node.getEnd().map(pos -> pos.line).orElse(-1);
    }
}
