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