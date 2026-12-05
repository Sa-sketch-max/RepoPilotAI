# Development Log

## Day 1 — Backend Foundation

### Implementation
- Spring Boot project initialization.
- Maven configuration.
- PostgreSQL configuration.
- Feature-based modular architecture design.
- Health-check REST endpoint.

### Concepts Studied
- Modular monolith architecture.
- Spring Boot auto-configuration.
- Dependency injection.
- REST controllers.
- Database connectivity.
- Environment variables.

### Next Milestone
GitHub REST API integration and repository metadata extraction.






























# Day 2 — GitHub Repository Intelligence

## 1. Objective

The objective of Day 2 was to establish communication between RepoPilot AI and the GitHub REST API, allowing the application to accept a public GitHub repository URL, validate it, retrieve repository metadata and return a structured response.

This implementation establishes the foundation of the Core Software Intelligence Engine. Future features such as source code ingestion, static analysis, knowledge graph construction, semantic search and the FDE Workspace will depend on this foundation.

---

## 2. Implementation Overview

The following components were implemented:

| Component               | Responsibility                    |
| ----------------------- | --------------------------------- |
| RepositoryUrlParser     | GitHub URL parsing and validation |
| RepositoryUrlParserTest | Automated unit testing            |
| RepositoryRequest       | Incoming request DTO              |
| RepositoryResponse      | Repository metadata DTO           |
| GitHubService           | External GitHub API communication |
| RepositoryController    | REST API endpoint                 |
| ErrorResponse           | Structured error response         |
| GlobalExceptionHandler  | Centralized exception handling    |

---

## 3. GitHub REST API Integration

GitHub provides REST APIs that allow external applications to programmatically access repository metadata, source files, commits, branches, issues and other repository resources.

Instead of scraping GitHub web pages, RepoPilot communicates directly with the GitHub REST API.

**Repository URL:**

`https://github.com/octocat/Hello-World`

**Corresponding API endpoint:**

`https://api.github.com/repos/octocat/Hello-World`

The general API endpoint structure is:

`GET https://api.github.com/repos/{owner}/{repository}`

The metadata returned by GitHub includes the repository ID, name, owner, description, primary programming language, default branch and repository URL.

The default branch information will be particularly important during repository file tree extraction.

### Engineering Decision

Use the GitHub REST API rather than web scraping because it provides structured JSON responses, standardized HTTP status codes and documented access mechanisms.

---

## 4. Repository URL Parsing and Validation

**Class:** `RepositoryUrlParser.java`

**Package:** `com.repopilot.repository.util`

The URL parser is responsible for converting a user-provided GitHub repository URL into two individual components:

- Repository owner
- Repository name

For example:

**Input:** `https://github.com/spring-projects/spring-boot.git`

**Output:**

- Owner: `spring-projects`
- Repository: `spring-boot`

### Implementation Process

1. Remove leading and trailing whitespace from the input.
2. Convert the string into a URI object using Java's built-in URI class.
3. Extract and validate the URL scheme.
4. Verify that the hostname is github.com.
5. Extract the repository path.
6. Split the path into individual components.
7. Validate the number of path components.
8. Extract the owner and repository name.
9. Remove the optional .git suffix.
10. Validate the extracted names using regular expressions.
11. Return the owner and repository name as a string array.

### Concepts Learned

**URI (Uniform Resource Identifier):**

Java's URI class provides a structured mechanism for representing and accessing individual components of a URI, including its scheme, hostname, path, query parameters and fragment.

**Regular Expressions:**

Regular expressions are used to perform pattern-based string validation. RepoPilot uses them to restrict the characters permitted in repository owners and repository names.

**Input Validation:**

Applications must not blindly trust data received from users. Invalid input should be rejected before performing unnecessary external API calls or database operations.

### Engineering Decision

URL parsing was implemented in a separate utility class instead of embedding the logic inside GitHubService.

This improves separation of concerns, reusability, maintainability and independent testability.

### Current Limitation

The parser validates the basic structure of a GitHub URL. It does not determine whether the repository actually exists or is publicly accessible. That verification is performed through the GitHub REST API.

---

## 5. Unit Testing with JUnit

**Class:** `RepositoryUrlParserTest.java`

**Location:** `src/test/java/com/repopilot/repository/util`

Unit testing was introduced to verify repository URL parsing independently of Spring Boot, PostgreSQL and external GitHub API communication.

### Test Cases

| Test                    | Expected Behaviour             | Result |
| ----------------------- | ------------------------------ | ------ |
| Valid repository URL    | Extract owner and repository   | Passed |
| URL containing .git     | Remove the .git suffix         | Passed |
| Invalid domain          | Throw IllegalArgumentException | Passed |
| Missing repository      | Throw IllegalArgumentException | Passed |
| Invalid repository path | Throw IllegalArgumentException | Passed |

**Total tests executed:** 5

**Tests passed:** 5

**Tests failed:** 0

### Concepts Learned

- JUnit 5 testing framework
- @Test annotation
- assertEquals()
- assertThrows()
- Lambda expressions
- Positive and negative test cases
- Independent component testing

### Why Unit Testing Matters

Unit testing allows individual components to be verified without executing the entire application.

By isolating RepositoryUrlParser, failures can be detected quickly without introducing external dependencies such as network connectivity or GitHub availability.

Automated tests also help detect regressions when existing functionality is modified.

---

## 6. Data Transfer Objects

Two DTOs were introduced to define the application's API contracts.

### RepositoryRequest

**Class:** `RepositoryRequest.java`

The request DTO represents the incoming JSON data submitted by the client.

It contains the GitHub repository URL.

The @NotBlank annotation ensures that the URL is not null, empty or composed entirely of whitespace.

The controller uses @Valid to trigger validation before invoking the service layer.

### RepositoryResponse

**Class:** `RepositoryResponse.java`

The response DTO represents selected repository metadata received from GitHub.

| Field         | Responsibility                      |
| ------------- | ----------------------------------- |
| id            | Unique GitHub repository identifier |
| name          | Repository name                     |
| fullName      | Owner and repository name           |
| description   | Repository description              |
| language      | Primary programming language        |
| defaultBranch | Default Git branch                  |
| htmlUrl       | Repository web URL                  |
| owner         | Repository owner information        |

A nested Owner record was introduced to represent the owner object contained within GitHub's JSON response.

### Java Records

Java records were selected instead of conventional classes for these DTOs.

Records automatically provide constructors, accessor methods, equals(), hashCode() and toString() implementations.

They provide a concise way to represent data that is not intended to be modified after construction. Record components are final, although records are not necessarily deeply immutable.

### Jackson Annotations

**@JsonProperty**

Maps external JSON property names to their corresponding Java record components.

For example, GitHub returns default_branch, while RepoPilot uses defaultBranch internally.

**@JsonIgnoreProperties(ignoreUnknown = true)**

Allows Jackson to ignore unnecessary JSON properties returned by GitHub.

This prevents deserialization failures when the external API returns fields that are not required by RepoPilot.

### Concepts Learned

- Data Transfer Objects
- Java records
- API contracts
- JSON serialization
- JSON deserialization
- Nested JSON objects
- Bean validation
- Separation of external and internal data representations

---

## 7. External HTTP Communication

**Class:** `GitHubService.java`

**Package:** `com.repopilot.repository.service`

GitHubService is responsible for communicating with the GitHub REST API.

The service uses Spring's RestClient to execute external HTTP requests.

### RestClient Configuration

The HTTP client was configured with:

| Configuration | Value                                            |
| ------------- | ------------------------------------------------ |
| Base URL      | [https://api.github.com](https://api.github.com) |
| Accept header | application/vnd.github+json                      |
| User-Agent    | RepoPilot-AI                                     |
| HTTP method   | GET                                              |

### Request Execution Process

1. Receive the GitHub repository URL.
2. Invoke RepositoryUrlParser.
3. Extract the repository owner and name.
4. Construct the corresponding GitHub API endpoint.
5. Send an HTTP GET request.
6. Retrieve the HTTP response.
7. Deserialize the response body into RepositoryResponse.
8. Return the resulting DTO to the controller.

### Understanding RestClient Methods

| Method          | Responsibility                              |
| --------------- | ------------------------------------------- |
| builder()       | Creates a configurable HTTP client builder  |
| baseUrl()       | Defines the external server address         |
| defaultHeader() | Configures outgoing HTTP headers            |
| build()         | Constructs the HTTP client                  |
| get()           | Selects the HTTP GET method                 |
| uri()           | Constructs the request URI                  |
| retrieve()      | Prepares response retrieval                 |
| body()          | Extracts and deserializes the response body |

### Synchronous Communication

RestClient performs synchronous HTTP communication.

The calling thread waits for the external API request to complete before continuing execution.

This approach simplifies the initial implementation but introduces potential blocking and latency concerns when processing large numbers of requests.

Future repository ingestion operations will require appropriate background processing, concurrency management and rate-limit handling.

### Engineering Decision

RestClient was selected because the current application uses a conventional Spring MVC architecture and requires straightforward synchronous HTTP communication.

The complexity of reactive programming is unnecessary for the initial metadata retrieval implementation.

---

## 8. Spring Dependency Injection

GitHubService was registered as a Spring-managed component using the @Service annotation.

RepositoryController receives GitHubService through constructor-based dependency injection.

### Inversion of Control

Inversion of Control transfers responsibility for object creation and dependency management from application classes to the Spring IoC container.

Instead of RepositoryController manually creating a GitHubService object, Spring creates and supplies the required service instance.

### Constructor Injection

Constructor injection was selected because it:

- Makes dependencies explicit.
- Supports final dependency references.
- Improves testability.
- Prevents creation of a controller without its required service dependency.
- Reduces unnecessary coupling between components.

### Component Scanning

During application startup, Spring Boot scans the application's base package and its subpackages for annotated components.

Classes annotated with @Service, @RestController and other component stereotypes can be discovered and registered as Spring beans.

### Concepts Learned

- Inversion of Control
- Dependency Injection
- Spring Bean registration
- Component scanning
- Constructor injection
- Separation of responsibilities

---

## 9. Repository REST Controller

**Class:** `RepositoryController.java`

**Package:** `com.repopilot.repository.controller`

The controller exposes repository metadata retrieval functionality through a REST endpoint.

### API Specification

| Property         | Value                |
| ---------------- | -------------------- |
| HTTP Method      | POST                 |
| Endpoint         | /api/v1/repositories |
| Development Port | 8081                 |
| Content Type     | application/json     |
| Success Status   | 200 OK               |
| Request DTO      | RepositoryRequest    |
| Response DTO     | RepositoryResponse   |

### Controller Responsibilities

- Receive incoming HTTP requests.
- Deserialize request JSON.
- Trigger request validation.
- Delegate repository processing to GitHubService.
- Return repository metadata to the client.

The controller does not directly implement URL parsing or external HTTP communication.

### Why POST Instead of GET?

The current implementation only retrieves repository metadata. A GET endpoint could therefore also be appropriate for this limited operation.

However, the endpoint is intended to evolve into a repository import operation that initiates ingestion, processing and database persistence.

POST was selected to support that future resource-creation workflow.

### Concepts Learned

- REST API design
- Request mapping
- HTTP methods
- Request body deserialization
- Controller-service architecture
- Dependency injection
- API versioning

---

## 10. Global Exception Handling

Two components were introduced to centralize API error handling:

- ErrorResponse
- GlobalExceptionHandler

**Package:** `com.repopilot.common.exception`

### Problem

Without centralized exception handling, exceptions generated by URL validation or external API failures may propagate through the application and produce generic or misleading HTTP responses.

For example, an invalid GitHub URL should return HTTP 400 instead of HTTP 500.

### ErrorResponse

ErrorResponse is a Java record containing:

| Field     | Purpose                          |
| --------- | -------------------------------- |
| status    | HTTP status code                 |
| message   | Human-readable error description |
| timestamp | Time of error occurrence         |

The timestamp is generated using Instant.now(), providing a UTC-based representation of the error time.

### GlobalExceptionHandler

The handler uses @RestControllerAdvice to provide centralized exception handling across REST controllers.

Individual exception-handling methods are registered using @ExceptionHandler.

### Exception Mapping

| Exception or Condition          | HTTP Status           |
| ------------------------------- | --------------------- |
| IllegalArgumentException        | 400 Bad Request       |
| MethodArgumentNotValidException | 400 Bad Request       |
| GitHub repository not found     | 404 Not Found         |
| GitHub API rate limit exceeded  | 429 Too Many Requests |
| Other GitHub API errors         | 502 Bad Gateway       |
| External HTTP client failures   | 502 Bad Gateway       |

### GitHub Rate-Limit Handling

GitHub can respond with HTTP 403 or HTTP 429 when rate limits are exceeded.

The exception handler examines HTTP status codes, rate-limit headers and relevant response messages to distinguish potential rate-limit failures from other external API errors.

The rate-limit handling logic has been implemented but has not yet been verified through dedicated tests.

### ResponseEntity

ResponseEntity allows the application to explicitly control the HTTP response status, headers and body.

A reusable buildResponse() method was introduced to construct consistent error responses and reduce duplicated code.

### Engineering Decision

Centralize exception handling instead of introducing repetitive try-catch blocks inside individual controller methods.

This keeps controllers focused on request handling and improves API response consistency.

### Future Improvement

Introduce domain-specific exceptions as the application grows. Currently, the global IllegalArgumentException handler is broad and could incorrectly classify unrelated programming errors as invalid repository URLs.

---

## 11. Complete Request Lifecycle

The following sequence describes how a repository metadata request travels through RepoPilot:

1. The client submits a POST request containing a GitHub repository URL.
2. Spring MVC identifies the appropriate controller method.
3. Jackson deserializes the incoming JSON into RepositoryRequest.
4. Bean validation verifies the request fields.
5. RepositoryController invokes GitHubService.
6. GitHubService passes the URL to RepositoryUrlParser.
7. RepositoryUrlParser validates the URL and extracts the repository information.
8. RestClient constructs and sends an external HTTP GET request.
9. GitHub processes the request and returns repository metadata.
10. Jackson deserializes the external JSON into RepositoryResponse.
11. GitHubService returns the DTO to RepositoryController.
12. Spring MVC serializes the DTO into JSON.
13. The client receives HTTP 200 and the repository metadata.

If an exception occurs, GlobalExceptionHandler handles the applicable exception and returns the corresponding structured error response.

### Architectural Flow

**Client → Controller → Service → URL Parser → GitHub REST API → Response DTO → Client**

This establishes the initial request-processing pipeline of RepoPilot AI.

---

## 12. API Integration Testing

Postman was used to manually verify the behaviour of the repository endpoint.

**Endpoint:** `http://127.0.0.1:8081/api/v1/repositories`

### Test Results

| Test Scenario           | Expected Status | Actual Status | Result |
| ----------------------- | --------------- | ------------- | ------ |
| Valid public repository | 200             | 200           | Passed |
| Invalid GitHub domain   | 400             | 400           | Passed |
| Empty repository URL    | 400             | 400           | Passed |
| Nonexistent repository  | 404             | 404           | Passed |
| Missing repository name | 400             | 400           | Passed |

### Overall Testing Summary

- Automated unit tests: 5/5 passed.
- Manual API tests: 5/5 passed.
- Total verified test scenarios: 10.
- Failed test scenarios remaining in this suite: 0.

The successful tests confirm the metadata retrieval workflow and the tested error-handling scenarios.

Additional automated controller tests, network failure tests and rate-limit tests are required before considering the module production-ready.

---

## 13. Debugging and Engineering Experience

Several implementation problems were encountered during development:

- Missing Spring-managed GitHubService bean.
- Incorrect REST endpoint mapping resulting in HTTP 404.
- Local server connectivity and port verification.
- Invalid repository URLs initially returning HTTP 500.

These issues were investigated through application startup logs, package inspection, PowerShell commands, curl requests and Postman testing.

Detailed descriptions and resolutions are maintained separately in debugging-log.md.

### Key Debugging Lessons

- Read exception messages before modifying code.
- Verify that the application has started successfully.
- Confirm that the expected server port is listening.
- Verify endpoint mappings and HTTP methods.
- Investigate components independently.
- Distinguish application errors from external service errors.
- Retest existing functionality after introducing fixes.

---

## 14. Engineering Principles Applied

| Principle              | Application in RepoPilot                                 |
| ---------------------- | -------------------------------------------------------- |
| Separation of concerns | Separate controller, service, DTO and parser             |
| Single responsibility  | Each component performs a focused task                   |
| Dependency injection   | Spring manages service dependencies                      |
| Fail-fast validation   | Reject invalid URLs before external requests             |
| DRY                    | Reusable error response construction                     |
| Modular architecture   | Repository functionality grouped into one module         |
| Defensive programming  | Validate input and handle external failures              |
| Testability            | Independent URL parser unit tests                        |
| Abstraction            | External API communication encapsulated in GitHubService |

---

## 15. Project Structure

The following classes were introduced during Day 2:

**repository/**

- controller/RepositoryController.java
- service/GitHubService.java
- dto/RepositoryRequest.java
- dto/RepositoryResponse.java
- util/RepositoryUrlParser.java

**common/exception/**

- ErrorResponse.java
- GlobalExceptionHandler.java

**Test source directory:**

- repository/util/RepositoryUrlParserTest.java

This structure follows the feature-based modular monolith architecture established during Day 1.

---

## 16. Technical Debt and Future Improvements

The following improvements have been identified but are intentionally deferred:

- Configure HTTP connection and response timeouts.
- Introduce GitHub API authentication using environment variables.
- Implement controlled retry mechanisms with backoff.
- Improve rate-limit handling and recovery.
- Introduce domain-specific exception classes.
- Expand URL parser edge-case testing.
- Add automated GitHub API mocking.
- Add controller-level integration tests.
- Separate external GitHub DTOs from internal API response DTOs.
- Introduce repository metadata persistence.
- Add structured application logging.
- Monitor external API latency and failures.

These improvements will be implemented according to project requirements rather than introducing unnecessary complexity prematurely.

---

## 17. Current Limitations

At the end of Day 2, RepoPilot can retrieve repository metadata but cannot yet:

- Retrieve complete repository source code.
- Persist imported repository information.
- Analyze Java classes and methods.
- Construct code knowledge graphs.
- Generate embeddings.
- Perform semantic or hybrid search.
- Answer repository-specific questions.
- Generate integration plans or FDE reports.

These capabilities will be implemented during subsequent development phases.

---

## 18. Day 2 Deliverables

- [x] GitHub repository URL parser
- [x] Repository URL validation
- [x] JUnit unit tests
- [x] GitHub REST API integration
- [x] Request and response DTOs
- [x] Repository REST controller
- [x] Constructor-based dependency injection
- [x] Centralized exception handling
- [x] Structured error responses
- [x] Postman API verification
- [x] Development documentation committed
- [x] GitHub commit pushed

---

## 19. Next Milestone — Day 3

### Repository Source Code Ingestion

The next development phase will focus on accessing the actual source code contained within a GitHub repository.

Planned implementation:

- GitHub Tree API integration.
- Recursive repository file tree extraction.
- File extension and language detection.
- Source file filtering.
- Binary and generated file exclusion.
- File size restrictions.
- Source code retrieval.
- Base64 decoding.
- Unit and API testing.

This phase will establish the source code ingestion foundation required by static analysis, knowledge graph construction, RAG and the FDE Workspace.

---

## 20. Final Outcome

Day 2 successfully transformed RepoPilot AI from a basic Spring Boot application into a backend capable of communicating with an external software repository platform.

The application can now accept GitHub repository URLs, validate incoming requests, retrieve repository metadata, deserialize external JSON responses and handle the tested failure scenarios through standardized HTTP responses.

**Milestone:** GitHub Repository Metadata Integration

**Implementation status:** Complete

**Testing status:** All 10 current test scenarios passed.

**Next phase:** Repository Source Code Ingestion.
