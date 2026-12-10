# Debugging Log

## Issue 001 — Maven Dependency Injection Error

**Error:** Guice/MissingImplementation — No implementation for ArtifactHandlerManager was bound.

**Probable cause:** Compatibility issue between IntelliJ's Maven integration and the selected Maven distribution.

**Suggested resolution:** Switch to bundled Maven and reload the Maven project.

**Learning:** Build-tool compatibility can cause project initialization failures even when the application source code is correct.

**Status:** Verify successful Maven synchronization.

















# Day 2 — Debugging Log

## Issue 002 — Missing Spring Bean: Dependency Injection Failure

### Problem

The Spring Boot application failed to start after implementing RepositoryController and GitHubService.

### Error Message

```
APPLICATION FAILED TO START

Parameter 0 of constructor in
com.repopilot.repository.controller.RepositoryController
required a bean of type
com.repopilot.repository.service.GitHubService
that could not be found.

Process finished with exit code 1
```

### Root Cause

GitHubService was not registered as a Spring-managed bean because the @Service annotation was missing.

Although the Java class existed, the Spring IoC container was unaware that it needed to create and manage an instance of that class.

As a result, Spring could not satisfy the constructor dependency of RepositoryController.

### Resolution

Imported the Spring Service annotation:

```java
import org.springframework.stereotype.Service;
```

Registered GitHubService as a Spring component:

```java
@Service
public class GitHubService {
    // Service implementation
}
```

Restarted the Spring Boot application.

### Concepts Learned

- Inversion of Control (IoC)
- Dependency Injection
- Spring IoC Container
- Spring Bean registration
- Component scanning
- Constructor-based dependency injection
- Component stereotype annotations

### Engineering Lesson

Creating a Java class does not automatically make it a Spring-managed component. Dependencies must be registered with the Spring container before they can be injected into other components.

When encountering dependency injection failures, verify component annotations, package structure and bean registration before modifying business logic.

**Status:** Resolved.

---

## Issue 003 — HTTP 404: Repository Endpoint Not Found

### Problem

The repository metadata endpoint returned HTTP 404 Not Found despite sending a valid POST request through Postman.

### Expected Endpoint

```
POST /api/v1/repositories
```

### Investigation

The following possible causes were investigated:

- Incorrect HTTP request method.
- Invalid Postman request URL.
- Application startup failure.
- Missing Spring controller registration.
- Incorrect package structure.
- Server port configuration.
- Incorrect endpoint mapping.

### Root Cause

A typographical error was present in the @RequestMapping annotation of RepositoryController.

**Incorrect implementation:**

```java
@RequestMapping("/api/v1/repisitories")
```

**Correct implementation:**

```java
@RequestMapping("/api/v1/repositories")
```

Spring registered the controller using the incorrectly spelled endpoint. Consequently, incoming requests to the expected endpoint could not be matched.

### Resolution

1. Corrected the spelling in @RequestMapping.
2. Restarted the Spring Boot application.
3. Resubmitted the POST request through Postman.
4. Verified HTTP 200 OK and successful repository metadata retrieval.

### Concepts Learned

- Spring MVC request mapping
- DispatcherServlet
- REST endpoint registration
- HTTP 404 Not Found
- Controller annotations
- Request routing

### Engineering Lesson

Always verify simple causes before investigating complex infrastructure problems.

A single incorrect character in an endpoint mapping can make an otherwise correctly implemented API inaccessible.

Enable request-mapping logs when necessary:

```properties
logging.level.org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping=TRACE
```

This helps inspect endpoints registered during application startup.

**Status:** Resolved.

---

## Issue 004 — Local Server Connectivity and Port Verification

### Problem

During investigation of the HTTP 404 error, the application appeared inaccessible through the browser.

The browser displayed:

```
This site can't be reached
```

It was necessary to determine whether the application had started successfully and whether the expected port was listening.

### Investigation

The development server port was changed from 8080 to 8081.

```properties
server.port=8081
```

PowerShell was used to inspect active network connections.

```powershell
netstat -ano | findstr :8081
```

The command returned:

```
TCP  0.0.0.0:8081  0.0.0.0:0  LISTENING  24436
TCP  [::]:8081     [::]:0     LISTENING  24436
```

This confirmed that a process with PID 24436 was listening on port 8081.

Several TCP connections were also displayed in the TIME_WAIT state.

### Direct HTTP Verification

The application was tested independently of the browser and Postman using curl.

```powershell
curl.exe -i http://127.0.0.1:8081/api/v1/health
```

The server returned:

```
HTTP/1.1 200
Content-Type: text/plain;charset=UTF-8
Content-Length: 23
```

This confirmed that the backend health endpoint was accessible.

### Understanding the Network States

| State | Meaning |
|---|---|
| LISTENING | A process is accepting incoming connections |
| TIME_WAIT | A recently closed TCP connection remains temporarily tracked |
| ESTABLISHED | An active TCP connection exists |

TIME_WAIT is normal TCP behaviour and does not independently indicate an application failure.

### Resolution

Verified that the server was accessible on port 8081 through the loopback IPv4 address.

Continued API testing using:

```
http://127.0.0.1:8081
```

The original reason for the browser connectivity problem was not conclusively established.

### Concepts Learned

- TCP connections
- Server ports
- Process identifiers (PID)
- IPv4 and IPv6
- Loopback addresses
- localhost and 127.0.0.1
- Network diagnostics
- HTTP communication
- Command-line API testing

### Engineering Lesson

When an API appears unavailable, independently verify each layer:

1. Application startup.
2. Process availability.
3. Server port.
4. TCP connectivity.
5. HTTP response.
6. Endpoint mapping.
7. Business logic.

This layered debugging approach prevents unnecessary modifications to application code.

**Status:** Backend connectivity verified.

---

## Issue 005 — Invalid Repository URL Returned HTTP 500

### Problem

Submitting a GitHub repository URL with an invalid domain returned HTTP 500 Internal Server Error instead of HTTP 400 Bad Request.

### Test Input

```json
{
    "url": "https://google.com/user/project"
}
```

### Expected Behaviour

The application should reject the invalid domain and return a structured HTTP 400 response.

### Actual Behaviour

```
500 Internal Server Error
```

### Investigation

RepositoryUrlParser was designed to throw IllegalArgumentException whenever the provided hostname was not github.com.

The GlobalExceptionHandler was intended to intercept this exception and convert it into an appropriate HTTP response.

The following components were inspected:

- RepositoryUrlParser
- GlobalExceptionHandler
- ErrorResponse
- @RestControllerAdvice annotation
- @ExceptionHandler annotation
- Spring component scanning

### Resolution

Verified the global exception handler configuration:

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleInvalidUrl(
            IllegalArgumentException ex) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Invalid GitHub repository URL"
        );
    }
}
```

Restarted the application and repeated the invalid-domain test.

The application successfully returned HTTP 400 Bad Request.

The exact original configuration mistake was not conclusively recorded.

### Concepts Learned

- Exception propagation
- Centralized exception handling
- @RestControllerAdvice
- @ExceptionHandler
- ResponseEntity
- HTTP status classification
- Client-side errors versus server-side errors
- Structured API error responses

### Engineering Lesson

Invalid user input should not be classified as an internal server failure.

A reliable REST API must communicate errors accurately so that consumers can distinguish incorrect requests from application failures.

Additionally, exception handlers should be tested with negative scenarios, not only successful requests.

### Future Improvement

Replace the broad IllegalArgumentException mapping with a domain-specific exception such as InvalidRepositoryUrlException.

This would prevent unrelated IllegalArgumentExceptions from being incorrectly reported as invalid repository URLs.

**Status:** Resolved.

---

## Day 2 — Debugging Tools Used

| Tool | Purpose |
|---|---|
| IntelliJ Console | Application startup and exception analysis |
| Postman | Manual REST API testing |
| PowerShell | System and network diagnostics |
| netstat | Port and TCP connection inspection |
| curl | Independent HTTP endpoint verification |
| JUnit | Automated component testing |
| Spring Boot Logs | Application lifecycle and component inspection |

---

## Day 2 — Regression Testing

After resolving the implementation issues, the following scenarios were verified:

| Test Scenario | Expected Status | Actual Status | Result |
|---|---|---|---|
| Valid repository | 200 | 200 | Passed |
| Invalid domain | 400 | 400 | Passed |
| Empty URL | 400 | 400 | Passed |
| Nonexistent repository | 404 | 404 | Passed |
| Missing repository name | 400 | 400 | Passed |

### Test Summary

- Unit tests passed: 5/5
- API tests passed: 5/5
- Total verified test scenarios: 10
- Known unresolved issues blocking the current milestone: 0

---

## Day 2 — Key Engineering Takeaways

1. Read and understand exception messages before modifying code.
2. Verify Spring Bean registration when dependency injection fails.
3. Check endpoint spelling before investigating infrastructure.
4. Confirm application availability using independent diagnostic tools.
5. Understand the distinction between TCP connectivity and HTTP routing.
6. Return appropriate HTTP status codes for different failure conditions.
7. Centralize exception handling to improve API consistency.
8. Perform both positive and negative testing.
9. Run regression tests after implementing fixes.
10. Document confirmed root causes separately from suspected causes.

---

**Day:** 2/30

**Milestone:** GitHub REST API Integration

**Debugging investigations:** 4

**Blocking issues remaining:** 0

**Overall status:** Successfully completed.



















# Day 3 — Debugging and Technical Issue Resolution Log

**Project:** RepoPilot AI  
**Development Phase:** Repository Ingestion and Source Code Retrieval  
**Completion Date:** December 10, 2026  
**Final Build Status:** BUILD SUCCESS  
**Automated Test Status:** 22/22 Passed  
**Final API Status:** All six endpoints reported operational

---

## 1. Debugging Overview

Day 3 introduced several significant additions to the RepoPilot AI backend, including recursive Git tree retrieval, source file filtering, repository-wide resource validation, Git Blob retrieval, Base64 decoding, and bulk source code ingestion.

As the number of interacting classes, service methods, DTOs, utility components, and REST endpoints increased, several compilation, configuration, integration, and runtime issues were encountered.

The debugging process involved:

- IntelliJ IDEA compilation diagnostics.
- Java source code inspection.
- Spring Boot application startup logs.
- Exception stack trace analysis.
- Postman request and response inspection.
- HTTP status code analysis.
- Service-layer dependency verification.
- Java method signature verification.
- Package and import verification.
- Automated unit testing.
- Maven build lifecycle execution.
- Regression testing.

The purpose of this document is to record the technical problems encountered, explain their underlying causes, document their resolutions, and establish preventive engineering practices for future development.

All blocking issues were resolved before the final successful Maven test execution.

---

# ISSUE-006 — Unresolved Repository Tree Retrieval Method

## Issue Classification

| Attribute | Value |
|---|---|
| Category | Compilation Error |
| Component | RepositoryController / GitHubService |
| Severity | High |
| Development Stage | Recursive Repository Tree Retrieval |
| Status | Resolved |

## Problem Description

During the implementation of the recursive repository tree retrieval endpoint, IntelliJ reported that the `getRepositoryTree()` method could not be resolved inside `GitHubService`.

### Observed Error

```text
Cannot resolve method 'getRepositoryTree' in 'GitHubService'
```

The controller attempted to delegate repository tree retrieval to the service layer:

```java
return gitHubService.getRepositoryTree(request.url());
```

However, Java could not locate a compatible method declaration within the service class.

## Expected Behavior

The controller should successfully invoke a public service method accepting a repository URL and returning a `GitTreeResponse` object.

## Root Cause Analysis

The controller referenced a method that was missing or did not match the expected declaration in the service implementation at the time of compilation.

Java resolves method calls using the receiving object's type, method name, and compatible parameter types.

Creating a controller endpoint does not automatically create the corresponding service method.

The precise reason the declaration was initially absent was not independently established, but the unresolved method dependency was identified.

## Resolution

The required method was implemented inside `GitHubService`:

```java
public GitTreeResponse getRepositoryTree(String url) {

    RepositoryResponse metadata = getRepository(url);

    String owner = metadata.owner().login();
    String repository = metadata.name();
    String branch = metadata.defaultBranch();

    return restClient.get()
            .uri(
                    "/repos/{owner}/{repo}/git/trees/{branch}?recursive=1",
                    owner,
                    repository,
                    branch
            )
            .retrieve()
            .body(GitTreeResponse.class);
}
```

The controller and service method signatures were aligned.

## Verification

- The unresolved method error was removed.
- The application compiled successfully during subsequent testing.
- Repository tree retrieval became operational.

## Technical Lessons

- Controller methods must delegate to existing service methods.
- Java method resolution occurs during compilation.
- Method names and parameter types must match compatible declarations.
- New service methods must be placed inside the appropriate class.
- Existing service methods must be preserved when introducing new functionality.

## Preventive Measures

- Implement service functionality before exposing controller endpoints.
- Verify method signatures immediately after introducing new dependencies.
- Use IntelliJ's method navigation functionality.
- Recompile after completing each logical implementation stage.

---

# ISSUE-007 — Unresolved Owner Record Accessor

## Issue Classification

| Attribute | Value |
|---|---|
| Category | Compilation Error |
| Component | RepositoryResponse DTO |
| Severity | High |
| Development Stage | Repository Metadata Processing |
| Status | Resolved |

## Problem Description

While extracting the repository owner from the metadata response, IntelliJ reported an unresolved `login()` method.

### Observed Error

```text
Cannot resolve method 'login()'
```

The affected expression was:

```java
String owner = metadata.owner().login();
```

## Expected Behavior

The nested `Owner` object should expose the GitHub account login through a Java record accessor.

## Root Cause Analysis

Java records automatically generate accessor methods based on their declared component names.

For example:

```java
public record Owner(String login) {}
```

automatically generates:

```java
login()
```

If the record component is named differently, the generated accessor will also have a different name.

The unresolved accessor indicated a mismatch between the service's expected DTO structure and the actual record declaration.

The original mismatched declaration was not preserved in the debugging evidence.

## Resolution

The nested `Owner` record was aligned with the GitHub JSON response structure:

```java
@JsonIgnoreProperties(ignoreUnknown = true)
public record Owner(String login) {
}
```

The corresponding metadata extraction remained:

```java
String owner = metadata.owner().login();
```

## Verification

Subsequent successful Git tree retrieval confirmed that owner information could be obtained from the metadata DTO.

## Technical Lessons

- Java records automatically generate accessor methods.
- Record accessors differ from conventional JavaBean getter naming.
- Nested JSON objects require compatible nested Java data structures.
- DTO declarations directly influence how service-layer code accesses returned information.

## Preventive Measures

- Verify DTO component names before using generated accessors.
- Inspect the expected external JSON structure.
- Keep DTO naming consistent throughout the application.
- Use IntelliJ autocomplete when accessing record components.

---

# ISSUE-008 — Unresolved Default Branch Accessor

## Issue Classification

| Attribute | Value |
|---|---|
| Category | Compilation Error |
| Component | RepositoryResponse DTO |
| Severity | High |
| Development Stage | Dynamic Branch Resolution |
| Status | Resolved |

## Problem Description

The repository tree retrieval method required the repository's default branch.

However, IntelliJ reported that the `defaultBranch()` method could not be resolved.

### Observed Error

```text
Cannot resolve method 'defaultBranch()'
```

The affected code was:

```java
String branch = metadata.defaultBranch();
```

## Root Cause Analysis

GitHub represents the default branch using the JSON property:

```json
{
    "default_branch": "main"
}
```

Java conventions normally use camelCase identifiers:

```java
defaultBranch
```

A distinction exists between the external JSON property name and the Java record component name.

Jackson's `@JsonProperty` annotation establishes JSON mapping, while Java generates accessors from the actual record component declaration.

Using an inconsistent Java component name would prevent the expected accessor from being generated.

## Resolution

The DTO was aligned with the intended Java naming convention:

```java
@JsonProperty("default_branch")
String defaultBranch
```

This allows Jackson to map the external JSON field correctly while preserving the Java accessor:

```java
metadata.defaultBranch();
```

## Verification

The repository tree endpoint subsequently became operational.

The application successfully used repository metadata to identify the branch required for recursive tree retrieval.

## Technical Lessons

- JSON property names and Java field names do not need to be identical.
- Jackson annotations map external JSON names to Java components.
- Record accessor names depend on Java component declarations.
- External API integration requires careful data contract alignment.

## Preventive Measures

- Follow consistent Java naming conventions.
- Explicitly map snake_case JSON properties where required.
- Verify generated DTO accessors before implementing dependent service methods.
- Avoid hardcoding repository branch names to bypass DTO problems.

---

# ISSUE-009 — HTTP 405 Method Not Allowed

## Issue Classification

| Attribute | Value |
|---|---|
| Category | REST API Request Error |
| Component | RepositoryController / Postman |
| Severity | Medium |
| Development Stage | Repository Tree and File Endpoint Testing |
| Status | Resolved |

## Problem Description

During endpoint testing, the application returned:

```text
405 Method Not Allowed
```

The repository controller exposed its repository operations using POST mappings.

## Expected Behavior

A correctly configured POST request should reach the corresponding controller method and return the requested repository information.

## Root Cause Analysis

HTTP 405 indicates that the requested resource does not support the HTTP method used by the client.

The likely cause was a mismatch between the HTTP method selected in Postman and the controller's registered mapping.

For example, sending GET to a POST-only endpoint:

```http
GET /api/v1/repositories/files
```

does not match:

```java
@PostMapping("/files")
```

The exact original Postman method was not retained in the available debugging record.

## Resolution

The request configuration was corrected to match the controller mapping.

### Correct Request

```http
POST /api/v1/repositories/files
Content-Type: application/json
```

### Request Body

```json
{
    "url": "https://github.com/Sa-sketch-max/RepoPilotAI"
}
```

The controller mapping was also checked:

```java
@PostMapping("/files")
public List<GitTreeEntry> getEligibleFiles(
        @Valid @RequestBody RepositoryRequest request) {

    return gitHubService.getEligibleFiles(request.url());
}
```

## Verification

The endpoint subsequently returned:

```text
200 OK
```

This confirmed successful request routing and execution.

## Technical Lessons

HTTP request routing depends on multiple conditions, including:

- Request path.
- HTTP method.
- Registered controller mappings.
- Additional mapping conditions, when configured.

A valid URL alone does not guarantee that a request will match a controller method.

## Preventive Measures

- Maintain an up-to-date API endpoint reference.
- Verify the HTTP method before testing.
- Save correctly configured requests in a Postman collection.
- Distinguish HTTP 404 from HTTP 405 during debugging.

---

# ISSUE-010 — RepositoryFileFilter Class Could Not Be Resolved

## Issue Classification

| Attribute | Value |
|---|---|
| Category | Compilation / Class Resolution Error |
| Component | RepositoryFileFilterTest |
| Severity | High |
| Development Stage | Source File Filtering Unit Testing |
| Status | Resolved |

## Problem Description

While creating the file filtering unit tests, IntelliJ reported that the filtering utility could not be resolved.

### Observed Error

```text
Cannot resolve symbol 'RepositoryFileFilter'
```

The affected test statements included:

```java
assertTrue(RepositoryFileFilter.isEligible(entry));
```

and:

```java
assertFalse(RepositoryFileFilter.isEligible(entry));
```

## Root Cause Analysis

The test class required access to the production filtering utility.

A missing class, incorrect package declaration, incompatible class name, or absent import can cause this type of compilation error.

The filtering utility was reported missing or unavailable under the expected name during the debugging process.

## Investigation

The expected project structure was reviewed.

### Production Class

```text
src/main/java/com/repopilot/repository/util/
    RepositoryFileFilter.java
```

### Test Class

```text
src/test/java/com/repopilot/repository/util/
    RepositoryFileFilterTest.java
```

Both classes were expected to declare:

```java
package com.repopilot.repository.util;
```

## Resolution

The required production filtering utility was established under the correct class name and package:

```java
public class RepositoryFileFilter {

    public static boolean isEligible(GitTreeEntry entry) {
        // Source file eligibility rules
    }
}
```

The complete filtering implementation included object type checks, Git mode validation, file size restrictions, excluded directories, supported extensions, environment filename filtering, and Dockerfile support.

## Verification

All ten file filtering unit tests executed successfully.

```text
Tests run: 10
Failures: 0
Errors: 0
```

The final Maven test suite independently confirmed these results.

## Technical Lessons

- Production code and test code belong in different Maven source directories.
- Test classes must reference existing production classes.
- Java package names are case-sensitive.
- Classes within the same package do not require imports for one another.
- Unit tests cannot execute until their dependencies compile successfully.

## Preventive Measures

- Create production classes before writing dependent tests.
- Verify the declared package against the directory structure.
- Use consistent class naming conventions.
- Avoid creating duplicate utility classes to resolve import problems.

---

# ISSUE-011 — Missing Eligible File Retrieval Method

## Issue Classification

| Attribute | Value |
|---|---|
| Category | Compilation / Service Dependency Error |
| Component | GitHubService |
| Severity | High |
| Development Stage | Single Source File Retrieval |
| Status | Resolved |

## Problem Description

While implementing single-file source retrieval, the service attempted to call:

```java
List<GitTreeEntry> files = getEligibleFiles(url);
```

However, the required method was missing or unavailable inside the service class.

## Root Cause Analysis

Single source retrieval depends on the previously established file filtering workflow.

Without `getEligibleFiles()`, the application cannot obtain the filtered repository entries required to locate the requested source file.

The problem represented a broken internal method dependency rather than a GitHub API communication failure.

The earlier implementation had introduced the required method, but it was not available in the service when the dependent functionality was being added.

## Resolution

The missing service operation was restored:

```java
public List<GitTreeEntry> getEligibleFiles(String url) {

    GitTreeResponse response = getRepositoryTree(url);

    if (response == null || response.tree() == null) {
        throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Invalid GitHub tree response"
        );
    }

    if (response.truncated()) {
        throw new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_CONTENT,
                "Repository tree is incomplete"
        );
    }

    return response.tree()
            .stream()
            .filter(RepositoryFileFilter::isEligible)
            .toList();
}
```

The method retrieves the recursive tree, validates its completeness, applies the filtering utility, and returns eligible entries.

The example above uses the newer HTTP 422 constant. The final build still reported unspecified deprecated API usage inside GitHubService.

## Restored Method Dependency Chain

```text
getSourceFile()
        |
        v
getEligibleFiles()
        |
        v
getRepositoryTree()
        |
        v
getRepository()
        |
        v
RepositoryUrlParser.parse()
```

## Verification

The service compiled successfully after subsequent corrections.

The `/files` and `/source` endpoints were later reported operational during regression testing.

## Technical Lessons

- Higher-level service methods depend on lower-level operations.
- Removing a reusable service method can break multiple features.
- Existing functionality must be preserved during incremental development.
- Method dependency chains should be understood before refactoring.

## Preventive Measures

- Maintain a clear inventory of service methods.
- Inspect usages before deleting or replacing methods.
- Add functionality incrementally.
- Use Git diffs to identify accidentally removed code.
- Run regression tests after modifying shared service methods.

---

# ISSUE-012 — Missing Return Statement and Incorrect Conditional Scope

## Issue Classification

| Attribute | Value |
|---|---|
| Category | Java Compilation Error |
| Component | GitHubService |
| Severity | Critical |
| Development Stage | Git Blob Retrieval and Base64 Decoding |
| Status | Resolved |

## Problem Description

During the implementation of the `getSourceFile()` method, IntelliJ reported a missing return statement.

### Observed Error

```text
Missing return statement
```

Additional diagnostics indicated that decoded values or source content variables were not being used as expected.

The method was declared with the following return type:

```java
public SourceFileResponse getSourceFile(
        String url, String path)
```

Therefore, every normally completing execution path was required to return a compatible response object.

## Initial Investigation

The end of the method already contained:

```java
return new SourceFileResponse(
        file.path(),
        file.sha(),
        file.size(),
        sourceCode
);
```

This indicated that the problem was not simply the absence of a return statement.

The surrounding control flow and curly brace placement required investigation.

The complete `GitHubService.java` implementation was then inspected.

## Confirmed Root Cause

A closing curly brace was missing immediately after the invalid GitHub blob response validation block.

### Incorrect Implementation

```java
if (blob == null
        || blob.content() == null
        || !"base64".equalsIgnoreCase(blob.encoding())) {

    throw new ResponseStatusException(
            HttpStatus.BAD_GATEWAY,
            "Invalid GitHub blob response"
    );

    byte[] decodedBytes;

    // Base64 decoding logic

    // UTF-8 conversion logic

    return new SourceFileResponse(
            file.path(),
            file.sha(),
            file.size(),
            sourceCode
    );
}
```

The entire decoding and response construction process was accidentally placed inside the invalid-response conditional block.

This produced two separate control-flow problems.

### Execution Path A — Invalid Blob

```text
Blob response is invalid
        |
        v
Enter conditional block
        |
        v
Throw ResponseStatusException
        |
        v
Remaining statements cannot execute
```

Because the exception was thrown unconditionally inside the block, subsequent decoding statements in that block were unreachable.

### Execution Path B — Valid Blob

```text
Blob response is valid
        |
        v
Skip conditional block
        |
        v
Skip decoding logic
        |
        v
Skip response construction
        |
        v
Reach end of non-void method without returning
```

The compiler correctly detected that the valid-blob execution path did not return a value.

## Resolution

The conditional block was closed immediately after the exception statement.

### Corrected Implementation

```java
if (blob == null
        || blob.content() == null
        || !"base64".equalsIgnoreCase(blob.encoding())) {

    throw new ResponseStatusException(
            HttpStatus.BAD_GATEWAY,
            "Invalid GitHub blob response"
    );
}

byte[] decodedBytes;

try {

    decodedBytes = Base64.getDecoder().decode(
            blob.content()
                    .replace("\n", "")
                    .replace("\r", "")
    );

} catch (IllegalArgumentException e) {

    throw new ResponseStatusException(
            HttpStatus.BAD_GATEWAY,
            "Invalid Base64 content"
    );
}

if (decodedBytes.length != file.size()) {

    throw new ResponseStatusException(
            HttpStatus.BAD_GATEWAY,
            "Unexpected file size"
    );
}

String sourceCode = new String(
        decodedBytes,
        StandardCharsets.UTF_8
);

return new SourceFileResponse(
        file.path(),
        file.sha(),
        file.size(),
        sourceCode
);
```

The corrected implementation ensures that invalid data terminates processing through an exception, while valid data proceeds through decoding and response construction.

## Corrected Control Flow

```text
Retrieve Git Blob
        |
        v
Validate response
        |
        +---- Invalid ----> Throw HTTP 502 exception
        |
        v
Decode Base64
        |
        +---- Failure ----> Throw HTTP 502 exception
        |
        v
Validate decoded size
        |
        +---- Mismatch ---> Throw HTTP 502 exception
        |
        v
Convert bytes into UTF-8 text
        |
        v
Return SourceFileResponse
```

## Verification

The Java compilation error was resolved.

The application advanced beyond compilation into Spring Boot startup, where a separate controller mapping issue was discovered.

After resolving that subsequent issue, actual file retrieval succeeded.

## Technical Lessons

This issue provided practical understanding of:

- Java block scope.
- Conditional control flow.
- Unreachable statements.
- Return statement requirements.
- Exception propagation.
- Fail-fast validation.
- Compiler control-flow analysis.

A single misplaced curly brace can fundamentally alter the execution behavior of an otherwise correct algorithm.

## Preventive Measures

- Use consistent indentation.
- Close validation blocks immediately after their intended statements.
- Reformat code using IntelliJ's `Ctrl + Alt + L` shortcut.
- Examine all execution paths of non-void methods.
- Use IntelliJ brace matching to inspect nested blocks.
- Prefer small methods when implementing complex processing workflows.

---

# ISSUE-013 — Ambiguous Spring MVC Request Mapping

## Issue Classification

| Attribute | Value |
|---|---|
| Category | Application Startup Failure |
| Component | RepositoryController / Spring MVC |
| Severity | Critical |
| Development Stage | Single Source Retrieval Endpoint |
| Status | Resolved |

## Problem Description

After resolving the Java compilation issues, the Spring Boot application failed during application context initialization.

The application initialized its database infrastructure but subsequently shut down.

### Observed Startup Error

```text
BeanCreationException:

Error creating bean with name
'requestMappingHandlerMapping'

Ambiguous mapping.

Cannot map 'repositoryController' method

RepositoryController#getSourceFile(SourceFileRequest)

to {POST [/api/v1/repositories]}

There is already 'repositoryController' bean method

RepositoryController#importRepository(RepositoryRequest)

mapped.
```

### Final Process Status

```text
Application run failed

Process finished with exit code 1
```

## Initial Observations

Before the failure occurred, the application successfully initialized:

- Hibernate.
- JPA EntityManagerFactory.
- HikariCP datasource infrastructure.

Following the failure, Spring closed the application context, terminated the datasource, and stopped Tomcat.

The presence of database shutdown messages could initially suggest a database failure.

However, the underlying exception explicitly identified ambiguous request mapping as the actual startup failure.

## Confirmed Root Cause

Two controller methods were registered with the same HTTP method and URL path.

### Conflicting Endpoint Registrations

| Controller Method | HTTP Method | Registered Path |
|---|---|---|
| importRepository() | POST | /api/v1/repositories |
| getSourceFile() | POST | /api/v1/repositories |

Both methods were effectively registered against the controller's base request mapping.

The likely implementation mistake was a missing `/source` path in the method-level `@PostMapping` annotation.

### Problematic Annotation Pattern

```java
@RestController
@RequestMapping("/api/v1/repositories")
public class RepositoryController {

    @PostMapping
    public RepositoryResponse importRepository(...) {
        // Metadata retrieval
    }

    @PostMapping
    public SourceFileResponse getSourceFile(...) {
        // Source retrieval
    }
}
```

Although the Java method names and parameter types were different, their HTTP request mapping conditions were identical.

## Spring MVC Internal Behavior

During application startup, Spring scans controller beans and discovers methods annotated with request mapping annotations.

The `RequestMappingHandlerMapping` component registers these methods in its internal mapping registry.

For each mapping, Spring evaluates whether an equivalent mapping has already been registered.

When two methods attempt to register the same mapping conditions, Spring rejects the ambiguous configuration.

This prevents incoming requests from being routed unpredictably.

### Failure Sequence

```text
SpringApplication.run()
        |
        v
Create ApplicationContext
        |
        v
Discover controller beans
        |
        v
Initialize RequestMappingHandlerMapping
        |
        v
Register importRepository()
        |
        v
Attempt to register getSourceFile()
        |
        v
Duplicate mapping detected
        |
        v
IllegalStateException
        |
        v
BeanCreationException
        |
        v
Cancel ApplicationContext initialization
        |
        v
Close JPA and HikariCP
        |
        v
Stop Tomcat
```

## Resolution

The single-file retrieval method was assigned its dedicated endpoint:

```java
@PostMapping("/source")
public SourceFileResponse getSourceFile(
        @Valid @RequestBody SourceFileRequest request) {

    return gitHubService.getSourceFile(
            request.url(),
            request.path()
    );
}
```

## Corrected Endpoint Mapping

| Method | Endpoint |
|---|---|
| importRepository() | POST /api/v1/repositories |
| getRepositoryTree() | POST /api/v1/repositories/tree |
| getEligibleFiles() | POST /api/v1/repositories/files |
| getSourceFile() | POST /api/v1/repositories/source |

Each operation now has a distinct HTTP mapping.

## Verification

The Spring Boot application subsequently started successfully.

The source retrieval endpoint returned readable contents from the repository's `pom.xml` file.

### Verified Response Metadata

```json
{
    "path": "pom.xml",
    "sha": "c730b131fcd6e4e5287a516ca2b2a69398efda60",
    "size": 3462,
    "content": "..."
}
```

The content field contained the decoded Maven XML configuration.

## Technical Lessons

- Spring MVC distinguishes endpoints through request mapping conditions.
- Java method names do not automatically become URL paths.
- Different request DTO types alone do not distinguish identical HTTP mappings.
- Spring validates controller mappings during application startup.
- Invalid application configuration can prevent the entire application context from initializing.
- Shutdown messages following a startup failure are often consequences rather than root causes.

## Preventive Measures

- Maintain unique endpoint mappings.
- Verify class-level and method-level path combinations.
- Keep an API contract reference.
- Restart the application after adding new controller endpoints.
- Read the first meaningful exception and its deepest relevant cause.
- Avoid modifying database configuration when the stack trace identifies an unrelated controller issue.

---

# ISSUE-014 — Missing RepositoryLimits Utility Reference

## Issue Classification

| Attribute | Value |
|---|---|
| Category | Compilation / Class Resolution Error |
| Component | GitHubService / RepositoryLimits |
| Severity | High |
| Development Stage | Bulk Source Retrieval |
| Status | Resolved |

## Problem Description

During the implementation of bulk repository ingestion, IntelliJ reported an unresolved reference to `RepositoryLimits`.

The affected statement was:

```java
RepositoryLimits.validate(files);
```

## Expected Behavior

Before downloading multiple source files, the application should validate the combined file count and source content size.

## Root Cause Analysis

The bulk ingestion service referenced a resource validation utility that had not yet been made available under the expected class name or package.

The exact initial distinction between a missing class and missing import was not established.

Without this dependency, the service could not compile.

## Resolution

The required utility was established in:

```text
com.repopilot.repository.util.RepositoryLimits
```

### Resource Validation Implementation

```java
public class RepositoryLimits {

    private static final int MAX_FILES = 200;

    private static final long MAX_TOTAL_SIZE =
            10L * 1024 * 1024;

    public static void validate(List<GitTreeEntry> files) {

        if (files.size() > MAX_FILES) {

            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "Repository exceeds maximum file count"
            );
        }

        long totalSize = files.stream()
                .mapToLong(GitTreeEntry::size)
                .sum();

        if (totalSize > MAX_TOTAL_SIZE) {

            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "Repository exceeds maximum total source size"
            );
        }
    }
}
```

The appropriate import was added to `GitHubService`:

```java
import com.repopilot.repository.util.RepositoryLimits;
```

Aggregate validation was then performed before the bulk downloading loop.

## Verification

The dedicated resource limit test suite successfully executed all six test cases.

| Scenario | Result |
|---|---|
| Valid repository | Passed |
| Exactly 200 files | Passed |
| 201 files | Passed |
| Exactly 10 MiB | Passed |
| More than 10 MiB | Passed |
| Empty file collection | Passed |

The final Maven build confirmed:

```text
Tests run: 6
Failures: 0
Errors: 0
```

## Technical Lessons

- Resource limits must be applied before expensive processing begins.
- Independent validation utilities simplify testing.
- Aggregate restrictions differ from individual file restrictions.
- Boundary testing is essential for verifying numerical constraints.
- Missing dependencies must be resolved before testing higher-level workflows.

## Preventive Measures

- Implement utility dependencies before integrating them into service methods.
- Verify imports immediately after adding references.
- Maintain explicit resource restrictions.
- Test values at and immediately beyond configured boundaries.
- Introduce configurable limits in future development.

---

# ISSUE-015 — Missing Shared Source Download Method

## Issue Classification

| Attribute | Value |
|---|---|
| Category | Compilation / Incomplete Refactoring |
| Component | GitHubService |
| Severity | High |
| Development Stage | Bulk Source Retrieval Optimization |
| Status | Resolved |

## Problem Description

While implementing `getAllSourceFiles()`, IntelliJ reported an unresolved method reference to `downloadSourceFile()`.

The affected statement was:

```java
SourceFileResponse sourceFile = downloadSourceFile(
        owner,
        repository,
        file
);
```

## Root Cause Analysis

The original `getSourceFile()` method contained the entire single-file retrieval implementation, including:

- Repository tree retrieval.
- File filtering.
- File path matching.
- Blob downloading.
- Base64 decoding.
- Size validation.
- UTF-8 conversion.
- Response construction.

The new bulk retrieval method expected the downloading portion to have been extracted into an independent reusable helper.

However, the helper method was not yet available inside `GitHubService`.

This represented an incomplete refactoring operation.

## Architectural Problem Identified

Directly invoking the original single-file method inside a bulk retrieval loop would repeat repository metadata and tree retrieval for every source file.

For N eligible source files:

```text
Original repeated retrieval:

3N external GitHub API requests
```

The optimized architecture requires:

```text
1 metadata request
1 recursive tree request
N blob requests

Total = N + 2
```

This made extraction of the reusable download method an important engineering improvement rather than simply a compilation fix.

## Resolution

The downloading and decoding responsibilities were separated from file selection.

### Refactored Public Method

```java
public SourceFileResponse getSourceFile(
        String url, String path) {

    List<GitTreeEntry> files = getEligibleFiles(url);

    GitTreeEntry file = files.stream()
            .filter(entry -> entry.path().equals(path))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Eligible source file not found"
            ));

    String[] parts = RepositoryUrlParser.parse(url);

    return downloadSourceFile(
            parts[0],
            parts[1],
            file
    );
}
```

### Shared Private Method

```java
private SourceFileResponse downloadSourceFile(
        String owner,
        String repository,
        GitTreeEntry file) {

    // Git Blob API communication

    // External response validation

    // Base64 decoding

    // Decoded size verification

    // UTF-8 conversion

    // SourceFileResponse construction
}
```

The complete decoding implementation was transferred into the private helper.

### Bulk Retrieval Method

```java
public List<SourceFileResponse> getAllSourceFiles(
        String url) {

    List<GitTreeEntry> files = getEligibleFiles(url);

    RepositoryLimits.validate(files);

    String[] parts = RepositoryUrlParser.parse(url);

    String owner = parts[0];
    String repository = parts[1];

    List<SourceFileResponse> sourceFiles =
            new ArrayList<>();

    for (GitTreeEntry file : files) {

        SourceFileResponse sourceFile =
                downloadSourceFile(
                        owner,
                        repository,
                        file
                );

        sourceFiles.add(sourceFile);
    }

    return sourceFiles;
}
```

## Refactored Architecture

```text
getSourceFile()           getAllSourceFiles()
        |                          |
        |                          |
        +------------+-------------+
                     |
                     v
           downloadSourceFile()
                     |
                     v
              GitHub Blobs API
                     |
                     v
              Base64 Decoding
                     |
                     v
              SourceFileResponse
```

## Verification

The unresolved method reference was removed.

The bulk source retrieval endpoint was subsequently reported operational.

The existing single-file retrieval endpoint also passed manual regression testing.

## Performance Improvement

For a theoretical repository containing 100 eligible files:

| Retrieval Strategy | API Requests |
|---|---:|
| Repeated original single-file retrieval | 300 |
| Optimized bulk retrieval | 102 |
| Requests eliminated | 198 |
| Theoretical reduction | 66% |

These figures represent calculated request counts, not measured latency or benchmark results.

## Technical Lessons

- Refactoring changes internal code organization while preserving intended behavior.
- Shared implementation logic should not be unnecessarily duplicated.
- Public methods should expose application operations.
- Private methods can encapsulate reusable implementation details.
- Network request optimization can be achieved through improved service architecture.
- Refactoring must be followed by regression testing.

## Preventive Measures

- Extract shared methods before introducing dependent callers.
- Preserve working functionality during refactoring.
- Use IntelliJ's Extract Method refactoring functionality where appropriate.
- Inspect the cost of nested service operations.
- Test all public methods using shared internal functionality.

---

# ISSUE-016 — HTTP 400 Caused by Incorrect JSON Request Property

## Issue Classification

| Attribute | Value |
|---|---|
| Category | API Request Validation Error |
| Component | RepositoryRequest / Postman |
| Severity | Medium |
| Development Stage | Final Regression Testing |
| Status | Resolved |

## Problem Description

During final regression testing, errors were encountered when testing the `/files` and `/source` endpoints.

The Postman request inspection revealed an incorrect JSON property name.

### Incorrect Request Property

```json
{
    "repository_url": "https://github.com/Sa-sketch-max/RepoPilotAI"
}
```

The application expected a property named `url`.

### Observed HTTP Status

```text
400 Bad Request
```

## Root Cause Analysis

The request DTO was defined using a record component named `url`.

```java
public record RepositoryRequest(
        @NotBlank String url
) {
}
```

Jackson maps incoming JSON properties into the corresponding Java record components.

The property `repository_url` was not part of the established DTO contract.

Without an explicit JSON alias or property mapping, the supplied property could not populate the expected `url` component.

Depending on deserialization configuration, an unrecognized property can either be ignored or rejected. In the former case, the required `url` component remains unset and fails validation.

The precise internal exception was not captured, but the request contract mismatch was established.

## Resolution

The JSON request body was corrected.

### Correct Request

```json
{
    "url": "https://github.com/Sa-sketch-max/RepoPilotAI"
}
```

### Correct Endpoint

```http
POST /api/v1/repositories/files
Content-Type: application/json
```

## Verification

After correcting the request body, the user reported that the API tests were working successfully.

No service-layer algorithm changes were required to correct the identified request problem.

## Technical Lessons

- JSON request properties must match the API contract.
- DTO definitions determine the expected input structure.
- Serialization and deserialization are fundamental backend operations.
- HTTP 400 responses frequently indicate invalid client input.
- A failed API request does not automatically imply a backend implementation defect.

## Preventive Measures

- Document request body examples for every endpoint.
- Save valid Postman request configurations.
- Keep DTO definitions and API documentation synchronized.
- Inspect incoming request data before modifying service logic.
- Introduce OpenAPI documentation in future development.

---

# ISSUE-017 — Missing Required Source File Path

## Issue Classification

| Attribute | Value |
|---|---|
| Category | Request Validation Error |
| Component | SourceFileRequest |
| Severity | Medium |
| Development Stage | Single Source Retrieval Regression Testing |
| Status | Resolved |

## Problem Description

The single-file retrieval endpoint was tested using a request body that did not include the required file path.

### Incomplete Request Body

```json
{
    "url": "https://github.com/Sa-sketch-max/RepoPilotAI"
}
```

This request is sufficient for repository metadata, tree retrieval, file listing, and bulk retrieval operations.

However, it is insufficient for single-file retrieval.

## Root Cause Analysis

The `/source` endpoint uses a separate request DTO:

```java
public record SourceFileRequest(
        @NotBlank String url,
        @NotBlank String path
) {
}
```

Unlike `RepositoryRequest`, this DTO requires both the repository URL and the requested file path.

Without a valid path, the backend cannot identify which eligible repository entry should be downloaded.

The required field validation prevents incomplete requests from entering the downloading workflow.

## Resolution

The missing source file path was supplied:

```json
{
    "url": "https://github.com/Sa-sketch-max/RepoPilotAI",
    "path": "pom.xml"
}
```

## Corrected Request Contract

| Endpoint | Required JSON Properties |
|---|---|
| /repositories | url |
| /repositories/tree | url |
| /repositories/files | url |
| /repositories/source | url, path |
| /repositories/sources | url |

All repository endpoints use POST requests.

## Verification

The final regression testing session confirmed that all six application endpoints were reported operational after correcting the request bodies.

## Technical Lessons

- Different operations may require different request DTOs.
- Reusing an incomplete request body across multiple endpoints can produce validation failures.
- Validation prevents unnecessary external API communication.
- API contracts should clearly express required and optional fields.

## Preventive Measures

- Maintain separate Postman requests for single-file and bulk retrieval.
- Verify all required JSON properties.
- Use descriptive validation messages.
- Document endpoint-specific request schemas.
- Add automated controller validation tests in future development.

---

# 2. Non-Blocking Warnings and Technical Observations

The complete Maven test execution produced several warnings and informational messages.

These did not prevent application compilation, database connectivity, context initialization, or successful test execution.

They are documented separately from resolved blocking issues because some remain pending maintenance tasks.

---

## WARNING-001 — Deprecated API Usage in GitHubService

### Observed Diagnostic

```text
GitHubService.java uses or overrides a deprecated API.

Recompile with -Xlint:deprecation for details.
```

### Likely Cause

Earlier implementations used:

```java
HttpStatus.UNPROCESSABLE_ENTITY
```

The newer Spring 7-compatible constant is:

```java
HttpStatus.UNPROCESSABLE_CONTENT
```

Both represent HTTP status 422.

The older constant is a likely contributor to the warning, based on the earlier IntelliJ diagnostic.

However, the final Maven output did not identify the exact deprecated API usage.

### Recommended Resolution

Replace any remaining deprecated status constant references with their supported equivalents.

Enable detailed compiler deprecation diagnostics if the warning persists.

### Current Status

**Non-blocking — exact remaining deprecated usage requires verification.**

---

## WARNING-002 — Spring JPA Open-in-View Enabled

### Observed Warning

```text
spring.jpa.open-in-view is enabled by default.

Therefore, database queries may be performed during
view rendering.

Explicitly configure spring.jpa.open-in-view
to disable this warning.
```

### Explanation

Spring's Open EntityManager in View mechanism can keep a JPA persistence context associated with a web request beyond the service transaction.

This can allow lazy-loaded database relationships to be accessed during response construction or serialization.

Although convenient in some architectures, this behavior can introduce unexpected database queries and obscure transaction boundaries.

### Relevance to RepoPilot AI

RepoPilot is being designed as a REST-based backend with explicitly separated controller and service responsibilities.

The database persistence implementation should make transaction boundaries and required data retrieval explicit.

### Proposed Configuration

```properties
spring.jpa.open-in-view=false
```

This configuration will be evaluated during Day 4.

The persistence layer should ensure required entity relationships are initialized or mapped to DTOs within appropriate service operations.

### Current Status

**Non-blocking — scheduled for review during PostgreSQL persistence implementation.**

---

## WARNING-003 — Mockito Dynamic Agent Attachment

### Observed Warning

```text
Mockito is currently self-attaching to enable
the inline-mock-maker.

This will no longer work in future releases
of the JDK.
```

Additional output indicated:

```text
A Java agent has been loaded dynamically.

Dynamic loading of agents will be disallowed
by default in a future release.
```

### Explanation

Mockito can use runtime instrumentation to support certain mocking capabilities.

The current test environment loaded the Byte Buddy agent dynamically.

Future Java versions may impose stricter restrictions on dynamic agent attachment.

### Impact

The current application uses Java 21.

The warning did not prevent any test from executing successfully.

### Recommended Future Improvement

Configure Mockito as an explicit Java agent in the Maven test execution environment when expanding automated service and integration testing.

Avoid simply suppressing the warning without understanding its underlying compatibility concern.

### Current Status

**Non-blocking — future testing infrastructure maintenance.**

---

## OBSERVATION-001 — No JTA Platform Available

### Observed Message

```text
HHH000489: No JTA platform available
```

### Explanation

JTA is commonly associated with transaction coordination across multiple transactional resources.

The current RepoPilot architecture uses one PostgreSQL datasource.

Distributed transaction coordination is not currently required.

Spring's local database transaction management will be sufficient for the initial persistence implementation.

### Current Status

**Expected informational message. No corrective action currently required.**

---

## OBSERVATION-002 — No JPA Repository Interfaces Found

### Observed Message

```text
Finished Spring Data repository scanning.

Found 0 JPA repository interfaces.
```

### Explanation

Spring Data JPA infrastructure has been configured, but repository persistence interfaces have not yet been implemented.

The current development stage focuses on retrieving source information from GitHub.

Database entities and JPA repository interfaces are scheduled for Day 4.

### Current Status

**Expected development-stage behavior.**

---

## OBSERVATION-003 — Missing Test Resources Directory

### Observed Message

```text
skip non existing resourceDirectory

C:\repopilot\src\test\resources
```

### Explanation

Maven attempted to process resources belonging to the test source set.

The project did not yet contain a dedicated test resources directory.

The current test classes primarily use programmatically constructed test data, so external test resource files were unnecessary.

### Current Status

**Expected behavior. No corrective action required.**

---

# 3. Maven Build and Final Verification

After resolving the blocking implementation and request configuration issues, the complete Maven test suite was executed.

## Command Executed

```powershell
.\mvnw.cmd test
```

## Maven Lifecycle Execution

The command performed the following operations:

```text
Read pom.xml
        |
        v
Resolve project dependencies
        |
        v
Process application resources
        |
        v
Compile production Java files
        |
        v
Process test resources
        |
        v
Compile Java test files
        |
        v
Initialize Maven Surefire
        |
        v
Execute Spring Boot context test
        |
        v
Execute utility unit tests
        |
        v
Generate test results
        |
        v
BUILD SUCCESS
```

The build compiled 16 production Java source files and four test source files.

Required Maven Surefire and JUnit Platform dependencies were downloaded successfully during the initial execution.

---

## 4. Final Automated Test Results

| Test Class | Tests | Passed | Failed | Errors |
|---|---:|---:|---:|---:|
| RepopilotApplicationTests | 1 | 1 | 0 | 0 |
| RepositoryUrlParserTest | 5 | 5 | 0 | 0 |
| RepositoryFileFilterTest | 10 | 10 | 0 | 0 |
| RepositoryLimitsTest | 6 | 6 | 0 | 0 |
| **Total** | **22** | **22** | **0** | **0** |

### Actual Maven Output

```text
[INFO] Results:

[INFO] Tests run: 22,
       Failures: 0,
       Errors: 0,
       Skipped: 0

[INFO] BUILD SUCCESS

[INFO] Total time: 12.683 s

[INFO] Finished at:
       2026-12-10T08:49:04+05:30
```

### Test Execution Metrics

| Metric | Result |
|---|---:|
| Executed tests | 22 |
| Successful tests | 22 |
| Failed tests | 0 |
| Execution errors | 0 |
| Skipped tests | 0 |
| Executed test success rate | 100% |
| Build execution time | 12.683 seconds |

The successful test execution confirms that all currently implemented automated test cases passed.

It does not establish complete code coverage or prove the correctness of every possible repository ingestion scenario.

Dedicated automated service-level and mocked GitHub API tests remain future work.

---

# 5. Database Connectivity Verification

The Spring Boot application context test also verified successful initialization of the existing PostgreSQL infrastructure.

### Observed Log Messages

```text
HikariPool-1 - Starting...

HikariPool-1 - Added connection
org.postgresql.jdbc.PgConnection

HikariPool-1 - Start completed.

Initialized JPA EntityManagerFactory
for persistence unit 'default'
```

### Verified Database Configuration

| Attribute | Value |
|---|---|
| Database engine | PostgreSQL |
| Database version | 18.4 |
| Database name | repopilot |
| Schema | public |
| Host | localhost |
| Port | 5432 |
| JDBC driver | PostgreSQL JDBC Driver |
| Connection pool | HikariCP |
| Transaction isolation | READ_COMMITTED |
| Hibernate version | 7.4.15.Final |

The successful datasource connection confirms that the database infrastructure is available for Day 4 development.

Actual repository persistence, entity relationships, and database transaction behavior have not yet been implemented or tested.

---

# 6. REST API Regression Testing

After correcting the service dependencies, refactoring problems, and request configuration errors, the application's REST endpoints were manually tested again.

| HTTP Method | Endpoint | Final Reported Result |
|---|---|---|
| GET | /api/v1/health | Passed |
| POST | /api/v1/repositories | Passed |
| POST | /api/v1/repositories/tree | Passed |
| POST | /api/v1/repositories/files | Passed |
| POST | /api/v1/repositories/source | Passed |
| POST | /api/v1/repositories/sources | Passed |

### Single Source Retrieval Validation

| Scenario | Expected Status | Result |
|---|---:|---|
| Valid eligible source file | 200 | Passed |
| Nonexistent file path | 404 | Passed |
| Unavailable or excluded environment path | 404 | Passed |
| Empty required file path | 400 | Passed |

Manual regression testing confirmed that the introduction of bulk retrieval did not visibly break the previously implemented repository operations.

The reported manual API results and automated Maven results represent separate categories of verification.

---

# 7. Complete Day 3 Issue Summary

| Issue ID | Description | Category | Severity | Status |
|---|---|---|---|---|
| ISSUE-006 | Missing repository tree method | Compilation | High | Resolved |
| ISSUE-007 | Unresolved Owner login accessor | DTO / Compilation | High | Resolved |
| ISSUE-008 | Unresolved default branch accessor | DTO / Compilation | High | Resolved |
| ISSUE-009 | HTTP 405 Method Not Allowed | HTTP Routing | Medium | Resolved |
| ISSUE-010 | Unresolved RepositoryFileFilter | Class Resolution | High | Resolved |
| ISSUE-011 | Missing getEligibleFiles method | Service Dependency | High | Resolved |
| ISSUE-012 | Missing return and incorrect conditional scope | Control Flow | Critical | Resolved |
| ISSUE-013 | Ambiguous controller mapping | Application Startup | Critical | Resolved |
| ISSUE-014 | Missing RepositoryLimits reference | Class Resolution | High | Resolved |
| ISSUE-015 | Missing downloadSourceFile helper | Refactoring | High | Resolved |
| ISSUE-016 | Incorrect JSON request property | Request Validation | Medium | Resolved |
| ISSUE-017 | Missing source file path | Request Validation | Medium | Resolved |

## Issue Statistics

| Category | Count |
|---|---:|
| Total documented blocking or functional issues | 12 |
| Critical severity | 2 |
| High severity | 7 |
| Medium severity | 3 |
| Resolved documented issues | 12 |
| Remaining blocking issues | 0 |

Severity classifications represent project-level engineering judgments rather than formal production incident ratings.

Several related symptoms encountered during the same debugging process have been grouped under their underlying technical issue.

---

# 8. Debugging Methodology Established

Day 3 reinforced a systematic debugging approach that will be applied during future RepoPilot development.

## Step 1 — Identify the Failing Layer

Determine whether the issue originates from:

- Java compilation.
- Class or method resolution.
- Spring application context initialization.
- HTTP request routing.
- Request deserialization.
- Request validation.
- Service-layer execution.
- External API communication.
- Data processing.
- Database connectivity.
- Automated test execution.

## Step 2 — Capture the Actual Error

Inspect the available diagnostic evidence:

- IntelliJ compiler messages.
- Exception types.
- Stack traces.
- HTTP response status.
- HTTP response body.
- Application logs.
- Maven test output.

## Step 3 — Locate the Root Cause

Avoid treating every subsequent log message as an independent failure.

For example, the HikariCP shutdown and Tomcat termination during ISSUE-013 were consequences of the ambiguous controller mapping rather than separate database or server failures.

## Step 4 — Apply the Smallest Corrective Change

Prefer targeted changes over replacing entire working classes.

Examples from Day 3 include:

- Correcting a method annotation.
- Restoring a missing service method.
- Closing a conditional block correctly.
- Aligning a DTO accessor.
- Correcting a JSON property name.
- Supplying a missing required request field.

## Step 5 — Verify the Original Failure

Repeat the operation that previously failed.

Confirm that the actual symptom has been eliminated.

## Step 6 — Perform Regression Testing

Verify that the correction has not broken previously working functionality.

This becomes increasingly important when modifying shared service methods.

## Step 7 — Document the Resolution

Record:

- Observed symptom.
- Expected behavior.
- Confirmed or suspected cause.
- Investigation process.
- Corrective implementation.
- Verification results.
- Preventive engineering practices.

---

# 9. Debugging Decision Tree

The following decision process can be used when encountering future backend issues.

```text
Application or API failure
            |
            v
Does the project compile?
            |
      +-----+-----+
      |           |
      No          Yes
      |           |
      v           v
Inspect Java    Does Spring Boot start?
diagnostics             |
                  +-----+-----+
                  |           |
                  No          Yes
                  |           |
                  v           v
            Inspect startup   Send HTTP request
            exceptions              |
                               +----+----+
                               |         |
                             Success    Failure
                               |         |
                               v         v
                            Verify    Inspect HTTP status
                            output          |
                                           v
                                     Identify failing layer
                                           |
                                           v
                                     Inspect logs and code
                                           |
                                           v
                                     Apply targeted fix
                                           |
                                           v
                                     Repeat failing test
                                           |
                                           v
                                     Regression testing
```

---

# 10. HTTP Error Interpretation Reference

The following reference was established for the repository ingestion API.

| Status | Meaning | Common RepoPilot Context |
|---|---|---|
| 200 | OK | Successful retrieval |
| 400 | Bad Request | Invalid URL, missing fields, malformed input |
| 404 | Not Found | Missing repository or unavailable source path |
| 405 | Method Not Allowed | Incorrect HTTP method |
| 422 | Unprocessable Content | Repository limits exceeded or incomplete tree |
| 429 | Too Many Requests | GitHub API quota restriction, when mapped accordingly |
| 500 | Internal Server Error | Unexpected application failure |
| 502 | Bad Gateway | External API communication or response processing failure |

Not every listed error condition has dedicated automated service-level coverage yet.

Future testing will verify external failure scenarios using controlled mock responses.

---

# 11. Major Engineering Lessons

## Java Control Flow

The missing return statement issue demonstrated that correct algorithmic statements can still produce invalid behavior when placed inside incorrect block boundaries.

Understanding execution paths is more important than merely identifying whether a return statement exists somewhere in the method.

## Framework Initialization

The ambiguous mapping issue demonstrated that Spring Boot application startup is a configuration and dependency validation process.

An application may compile successfully but still fail before accepting HTTP requests.

## API Contract Consistency

The incorrect JSON property and missing path issues demonstrated the importance of consistency between:

- Client request structures.
- Request DTOs.
- Validation rules.
- Controller method parameters.
- API documentation.

## Incremental Development

Missing utility classes and service methods demonstrated the importance of completing dependencies before introducing higher-level operations.

## Refactoring and Reusability

Extracting the shared `downloadSourceFile()` method improved maintainability while reducing redundant external API requests.

## Root Cause Analysis

Reading the actual exception rather than reacting to unrelated warnings prevented unnecessary modifications to functioning database configuration.

## Regression Testing

Previously functioning endpoints must be retested whenever shared implementation logic changes.

## Build Automation

Maven provides a consistent mechanism for compiling the application and executing the complete automated test suite independently of individual IntelliJ test actions.

---

# 12. Preventive Engineering Checklist

The following practices should be applied during subsequent development sessions.

- Verify package declarations before creating dependent classes.
- Maintain consistent record component names.
- Verify generated DTO accessors.
- Preserve existing service methods during incremental development.
- Use unique REST endpoint mappings.
- Reformat code after introducing nested conditional blocks.
- Verify that every successful path of a non-void method returns a value.
- Separate reusable internal operations into appropriately scoped methods.
- Validate external responses before processing.
- Apply resource limits before expensive operations.
- Maintain a reusable Postman collection.
- Verify JSON property names against request DTOs.
- Run focused unit tests after implementing utility classes.
- Run regression tests after service refactoring.
- Execute the complete Maven test suite before committing.
- Review new warnings instead of automatically suppressing them.
- Maintain small and understandable Git commits.
- Never commit credentials or sensitive application configuration.

---

# 13. Remaining Technical Risks and Future Improvements

Although all documented blocking issues were resolved, the following engineering risks remain.

| Technical Risk | Planned Improvement |
|---|---|
| Limited GitHub API quota management | Authentication and rate-limit handling |
| Synchronous network requests | Background processing and bounded concurrency |
| No explicit service-level timeout strategy | Configure appropriate connection and read timeouts |
| Repeated metadata and tree retrieval across independent requests | Persistent snapshots and caching |
| Incomplete secret filtering | Secret scanning and redaction |
| UTF-8-only text assumption | Strict decoding and content validation |
| Truncated repository tree rejection | Scalable tree traversal |
| Bulk retrieval terminates on individual download failure | Partial failure reporting and resumable ingestion |
| No persistent source storage | Day 4 PostgreSQL persistence |
| Limited automated GitHub integration coverage | Mocked HTTP and service integration tests |
| Remaining deprecated API warning | Detailed compiler diagnostic review |
| Open-in-view warning | Explicit persistence configuration |
| Mockito agent warning | Future Maven testing configuration |
| Potential untrusted source content entering future AI prompts | Treat repository contents as untrusted data |
| No complete repository snapshot model | Commit-aware source persistence and analysis |

These items are architectural limitations and future maintenance tasks rather than confirmed unresolved blocking defects.

---

# 14. Preparation for Day 4 Debugging

Day 4 introduces database entities, Spring Data JPA repositories, relationships, transactions, and persistent repository storage.

Potential debugging areas include:

- Incorrect entity annotations.
- Hibernate schema generation failures.
- Table and column naming mismatches.
- Primary key generation problems.
- Foreign key constraint violations.
- Incorrect entity relationship mappings.
- Duplicate repository records.
- Duplicate source file paths.
- Transaction rollback behavior.
- Lazy initialization exceptions.
- Entity serialization recursion.
- Unexpected database queries.
- PostgreSQL data type compatibility.
- Database connectivity during automated testing.

The persistence implementation should establish explicit transaction boundaries and avoid holding database transactions open unnecessarily while waiting for external GitHub API responses.

These are anticipated engineering considerations, not issues that have already occurred.

---

# 15. Final Debugging Summary

Day 3 involved debugging across multiple levels of the RepoPilot AI backend.

Compilation errors were resolved by restoring missing classes and methods, aligning DTO accessors, and correcting Java block boundaries.

Spring Boot startup failures were resolved by identifying and correcting conflicting REST endpoint mappings.

Manual API testing errors were addressed by ensuring that HTTP methods and JSON request bodies matched their corresponding controller contracts.

Service-layer refactoring introduced a reusable source downloading method and improved the theoretical efficiency of bulk source retrieval.

The complete application test suite executed successfully through Maven, confirming 22 passing automated tests with no failures, execution errors, or skipped tests.

PostgreSQL connectivity and Spring Boot application context initialization were also successfully verified.

All six REST endpoints were reported operational following final regression testing.

---

# Final Day 3 Debugging Status

| Verification Area | Status |
|---|---|
| Java compilation | Successful |
| DTO accessor resolution | Successful |
| Service method resolution | Successful |
| File filtering utility | Operational |
| Repository limits utility | Operational |
| Git Blob decoding | Operational |
| Single source retrieval | Operational |
| Bulk source retrieval | Operational |
| Spring Boot application startup | Successful |
| REST endpoint mappings | Verified through testing |
| Request validation | Operational |
| Manual regression testing | Passed |
| Automated testing | 22/22 Passed |
| PostgreSQL connectivity | Verified |
| Maven build | BUILD SUCCESS |
| Remaining blocking issues | None identified |
| Non-blocking warnings | Documented |

**Day 3 Debugging Status: COMPLETED**

**Build Status: SUCCESS**

**Next Development Milestone: PostgreSQL Persistence and Database Architecture**

---

*RepoPilot AI — Understand the code. Discover the architecture. Engineer with intelligence.*