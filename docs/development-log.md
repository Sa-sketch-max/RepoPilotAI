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















# Day 3 — Repository Source Code Ingestion Engine

**Completion Date:** December 10, 2026  
**Project:** RepoPilot AI  
**Development Phase:** Repository Ingestion and Backend Infrastructure  
**Status:** Implementation and planned testing completed successfully

---

## 1. Development Overview

Day 3 focused on extending RepoPilot AI from a repository metadata retrieval service into a functional repository source code ingestion engine.

During Day 2, the application successfully established communication with the GitHub REST API, validated GitHub repository URLs, retrieved repository metadata, and implemented centralized exception handling.

However, repository metadata alone was insufficient for the long-term objectives of RepoPilot AI. The application needed access to the internal directory structure and actual source code of a repository before it could perform static code analysis, construct knowledge graphs, implement semantic search, or generate evidence-backed software intelligence.

Day 3 addressed this requirement by implementing recursive repository tree extraction, source file filtering, repository-wide resource validation, Git Blob retrieval, Base64 decoding, single-file source retrieval, and optimized bulk source retrieval.

The development session also introduced significant service-layer refactoring and expanded automated test coverage.

By the end of Day 3, RepoPilot AI could successfully retrieve readable source code from eligible files within an accessible GitHub repository.

---

## 2. Primary Development Objectives

The primary objectives established for Day 3 were:

- Retrieve the complete available directory structure of a GitHub repository.
- Dynamically identify the default repository branch.
- Extract Git tree entries and associated metadata.
- Distinguish regular source files from directories, symbolic links, and unsupported files.
- Implement a configurable-in-principle source file eligibility mechanism.
- Introduce individual and aggregate repository resource restrictions.
- Retrieve actual file contents using the GitHub Git Blobs API.
- Decode Base64-encoded content into readable source text.
- Implement single-file source retrieval.
- Implement optimized bulk source code retrieval.
- Reduce redundant external API communication.
- Expand automated testing coverage.
- Verify previously implemented REST endpoints through regression testing.
- Prepare the repository ingestion engine for PostgreSQL persistence.

---

## 3. Initial System State

At the beginning of Day 3, RepoPilot AI contained the following implemented capabilities:

- Spring Boot application infrastructure.
- Modular monolithic backend architecture.
- PostgreSQL datasource configuration.
- REST API health check.
- GitHub repository URL validation.
- Repository owner and name extraction.
- GitHub repository metadata retrieval.
- Spring RestClient integration.
- Request and response DTOs.
- Centralized exception handling.
- Five successful repository URL parser unit tests.

Although the application could retrieve repository information such as the repository name, owner, description, language, and default branch, it could not inspect the files contained within the repository.

The missing repository ingestion capabilities represented a fundamental dependency for all future software intelligence modules.

---

## 4. Git Object Model Investigation

Before implementing repository tree extraction, the Git object model was examined to understand how repository content is represented internally.

Git primarily organizes repository information through four object categories:

| Git Object | Responsibility |
|---|---|
| Commit | Represents a repository snapshot and associated history information |
| Tree | Represents directory structures, filenames, file modes, and object references |
| Blob | Stores actual file contents |
| Tag | References another Git object, commonly a commit |

A tree contains references to nested trees and blobs.

Each blob is identified using a Git object identifier exposed through the GitHub API as a SHA value.

This architecture allows RepoPilot AI to retrieve the repository structure independently of its actual file contents.

Instead of immediately downloading every file, the application can first inspect the repository tree, identify relevant files, and selectively retrieve their associated blobs.

This approach establishes the foundation for resource-efficient repository ingestion.

---

## 5. Git Trees API Integration

The GitHub Git Trees API was integrated into the repository service layer.

### External API Endpoint

`GET /repos/{owner}/{repo}/git/trees/{branch}?recursive=1`

The endpoint retrieves tree entries associated with the specified repository reference.

The recursive query parameter enables the retrieval of nested directory entries within a single API response, subject to GitHub's tree response limits.

### Dynamic Branch Resolution

Rather than assuming that every GitHub repository uses the `main` branch, RepoPilot AI retrieves repository metadata before requesting its tree.

The application extracts:

- Repository owner.
- Repository name.
- Default branch.

The extracted default branch is then used to construct the Git Trees API request.

This prevents unnecessary failures when analyzing repositories using alternative default branches such as `master` or `develop`.

### Implementation

The `getRepositoryTree(String url)` method was introduced inside `GitHubService`.

The method reuses the previously implemented `getRepository()` operation to retrieve metadata before making the subsequent tree request.

### Engineering Benefits

- Eliminates hardcoded branch assumptions.
- Reuses existing repository metadata retrieval logic.
- Reduces unnecessary directory-by-directory traversal.
- Provides structured access to nested repository files.
- Establishes the basis for selective source code retrieval.

---

## 6. Repository Tree Data Transfer Objects

Two new DTOs were introduced to represent the GitHub tree response.

### GitTreeEntry

The `GitTreeEntry` record represents an individual repository tree entry.

| Field | Data Type | Description |
|---|---|---|
| path | String | Relative repository path |
| mode | String | Git file mode |
| type | String | Git object category |
| sha | String | Git object identifier |
| size | Long | File size in bytes, when available |

The `Long` wrapper type was selected instead of the primitive `long` because certain Git objects, including directory trees, may not contain a size property.

Using a nullable wrapper allows the application to distinguish missing size information from an actual zero-byte file.

### GitTreeResponse

The `GitTreeResponse` record represents the complete Git tree API response.

| Field | Data Type | Description |
|---|---|---|
| sha | String | Tree object identifier |
| tree | List of GitTreeEntry | Collection of repository entries |
| truncated | boolean | Indicates whether the returned tree is incomplete |

Both DTOs use Jackson's `@JsonIgnoreProperties(ignoreUnknown = true)` annotation to tolerate additional properties returned by GitHub.

This reduces unnecessary coupling between the application's data models and the complete external API response format.

---

## 7. Recursive Repository Structure Extraction

A dedicated REST endpoint was implemented to expose recursive repository tree retrieval.

### Internal API Endpoint

`POST /api/v1/repositories/tree`

### Processing Workflow

1. Accept a GitHub repository URL.
2. Validate the incoming request.
3. Parse the repository owner and name.
4. Retrieve repository metadata.
5. Identify the default branch.
6. Request the recursive repository tree.
7. Deserialize the external JSON response.
8. Return the structured tree response to the client.

### Result

RepoPilot AI became capable of discovering nested repository paths, file identifiers, object types, file sizes, and Git file modes.

The resulting tree serves as the input to the source file filtering engine.

---

## 8. Source File Filtering Engine

A dedicated utility class named `RepositoryFileFilter` was implemented to identify files relevant to repository analysis.

Not every file within a repository contributes meaningful software intelligence.

Repositories may contain generated files, binary assets, IDE configuration files, dependency directories, symbolic links, and potentially sensitive environment files.

Retrieving such files unnecessarily would increase network communication, memory consumption, storage requirements, and future AI processing costs.

The filtering engine was designed as an independent, stateless utility component.

### Individual File Size Restriction

The maximum supported individual file size was established as:

**256 KiB (262,144 bytes)**

This restriction prevents excessively large individual files from entering the initial ingestion pipeline.

### Supported File Extensions

| Extension | Purpose |
|---|---|
| .java | Java source code |
| .xml | Maven configuration and XML resources |
| .properties | Application configuration |
| .yml | YAML configuration |
| .yaml | YAML configuration |
| .json | Structured application data |
| .sql | Database schemas and queries |
| .md | Repository documentation |
| .gradle | Gradle build configuration |
| .kts | Kotlin-based build configuration |

Dockerfiles are also explicitly supported because they provide valuable deployment and infrastructure information despite not having a conventional file extension.

### Excluded Directory Categories

The following directory names are excluded:

- .git
- .idea
- .vscode
- node_modules
- target
- build
- dist
- .gradle

These directories commonly contain version control metadata, IDE settings, generated artifacts, or third-party dependencies.

### Environment File Exclusion

Files named `.env` and files beginning with `.env.` are rejected.

This establishes a preliminary protection against ingesting commonly used credential configuration files.

However, this rule is not considered a comprehensive secret detection mechanism. Sensitive information may still exist in other supported files.

---

## 9. Git Object Type and File Mode Validation

The source file filtering engine performs both Git object type and file mode validation.

Only entries with the object type `blob` are considered eligible.

However, checking the object type alone is insufficient because symbolic links can also be represented as blobs.

Therefore, the application additionally validates Git file modes.

| Git Mode | Description | Eligibility |
|---|---|---|
| 100644 | Regular file | Accepted if remaining checks pass |
| 100755 | Executable regular file | Accepted if remaining checks pass |
| 040000 | Directory tree | Rejected |
| 120000 | Symbolic link | Rejected |
| 160000 | Git submodule | Rejected |

This prevents the ingestion engine from incorrectly interpreting directories, symbolic links, or submodules as ordinary source files.

---

## 10. Filtering Algorithm Design

The filtering engine follows a fail-fast evaluation strategy.

Each entry is processed through a sequence of eligibility conditions.

### Evaluation Sequence

1. Verify that the Git object type is `blob`.
2. Verify that the file mode represents a regular file.
3. Verify that file size information exists.
4. Reject empty files.
5. Reject files exceeding the maximum individual size.
6. Normalize the path for case-insensitive filtering.
7. Check for excluded directory names.
8. Extract the filename.
9. Reject environment configuration files.
10. Check explicit filename exceptions such as Dockerfile.
11. Verify the supported file extension.

If any mandatory condition fails, the method immediately returns `false`.

This avoids executing unnecessary checks for entries that have already been identified as ineligible.

### Java Concepts Applied

The implementation introduced practical usage of:

- Static utility methods.
- Immutable configuration constants.
- Java Sets.
- Arrays and string processing.
- Java Stream API.
- Lambda expressions.
- Method references.
- Short-circuit boolean evaluation.
- Locale-independent case normalization.
- Nullable wrapper types.

### Complexity Analysis

The filtering process iterates over repository entries and evaluates each entry against a fixed collection of filtering rules.

For a repository containing N entries, the overall filtering operation is approximately O(N), assuming bounded path lengths and a fixed number of supported extensions.

The resulting collection requires additional memory proportional to the number of eligible files.

---

## 11. Eligible File Retrieval Service

The `getEligibleFiles(String url)` method was implemented inside `GitHubService`.

The method coordinates recursive tree retrieval and source file filtering.

### Processing Responsibilities

- Retrieve the recursive repository tree.
- Validate the returned tree response.
- Detect missing response data.
- Detect incomplete or truncated trees.
- Apply the source file eligibility predicate.
- Collect eligible repository entries.

The Java Stream API was used to apply the filtering utility across the returned collection.

The filtering engine remains independent of the HTTP controller and external communication infrastructure.

This separation makes the filtering logic easier to test, maintain, and extend.

### Internal API Endpoint

`POST /api/v1/repositories/files`

This endpoint returns metadata describing eligible source files rather than their actual contents.

---

## 12. Truncated Tree and Invalid Response Handling

GitHub may return incomplete recursive tree responses when repository structures exceed its supported limits.

Processing a truncated repository as though it were complete could introduce significant inaccuracies into future software intelligence operations.

For example, missing source files could result in:

- Incomplete dependency relationships.
- Incorrect architecture descriptions.
- Unresolved method references.
- Inaccurate execution flow analysis.
- Misleading AI-generated explanations.

The application therefore checks the `truncated` property before proceeding with eligible file retrieval.

An incomplete tree is rejected with HTTP 422.

Missing or invalid tree response data is rejected with HTTP 502.

This decision prioritizes analysis completeness and reliability over silently processing incomplete repository information.

A more scalable tree traversal strategy may be introduced in future development.

---

## 13. Repository-Wide Resource Validation

Individual file size restrictions alone cannot prevent excessive repository processing.

A repository may contain hundreds or thousands of individually valid source files whose combined size and network requirements exceed reasonable application limits.

A dedicated utility class named `RepositoryLimits` was introduced to validate aggregate resource consumption before bulk retrieval.

### Established Resource Limits

| Resource | Maximum Allowed |
|---|---:|
| Individual eligible file size | 256 KiB |
| Number of eligible files per bulk retrieval | 200 |
| Combined eligible source size | 10 MiB |

The maximum total source size is equivalent to 10,485,760 bytes.

### Implementation Strategy

The validator first checks the number of eligible files.

It then calculates the aggregate file size using the Java Stream API and `mapToLong()`.

The operation rejects repositories that exceed either configured limit.

The validator assumes that its input has already passed the individual file filtering stage.

### Error Handling

Repositories exceeding the configured bulk processing limits are rejected with HTTP 422 — Unprocessable Content.

The Spring 7-compatible `UNPROCESSABLE_CONTENT` status constant is used in the new validation implementation.

### Scope of Resource Protection

Aggregate validation is currently applied before bulk source retrieval.

The individual file eligibility rules continue to apply to single-file retrieval.

The resource restrictions do not yet represent a complete rate-limiting, concurrency-control, or memory-budgeting system.

### Engineering Importance

This introduces the backend engineering principle of resource bounding: limiting the amount of processing triggered by a single operation.

---

## 14. Git Blobs API Integration

After extracting and filtering repository tree entries, the next objective was to retrieve actual file contents.

Each eligible tree entry contains a Git blob identifier.

The GitHub Git Blobs API was integrated using this identifier.

### External API Endpoint

`GET /repos/{owner}/{repo}/git/blobs/{sha}`

The endpoint returns the content and associated information for a Git blob.

The blob identifier is obtained from the repository tree rather than accepted directly as an arbitrary user-supplied value.

This preserves the existing file eligibility requirements before source content retrieval.

### GitBlobResponse DTO

A new record named `GitBlobResponse` was introduced.

| Field | Data Type | Description |
|---|---|---|
| sha | String | Git blob identifier |
| size | Long | Original blob size |
| encoding | String | Content encoding |
| content | String | Encoded file contents |

This DTO represents the external GitHub API response.

It is intentionally separate from the application's public source file response model.

---

## 15. Base64 Decoding and Character Encoding

The GitHub Git Blobs API returns file contents encoded using Base64 in its JSON representation.

Base64 provides a textual representation of binary data, allowing arbitrary file bytes to be transported through JSON.

Base64 is an encoding mechanism rather than an encryption or compression algorithm.

### Decoding Pipeline

1. Validate the returned blob response.
2. Verify that the content field is present.
3. Verify that the encoding is Base64.
4. Remove newline and carriage return characters from the encoded content.
5. Decode the Base64 representation using Java's built-in decoder.
6. Recover the original file bytes.
7. Compare the decoded byte count with the expected tree entry size.
8. Convert the bytes into a UTF-8 string.
9. Construct the application's source file response.

### Defensive Validation

The decoding pipeline handles:

- Missing GitHub blob responses.
- Missing encoded content.
- Unsupported encoding values.
- Invalid Base64 data.
- Unexpected decoded file sizes.

Invalid external content is translated into HTTP 502 responses.

The decoded size comparison provides a basic consistency check between the Git tree metadata and returned blob contents.

It does not currently perform complete cryptographic verification of the returned content against its SHA identifier.

### Current Encoding Assumption

The initial implementation assumes that eligible source files contain UTF-8-compatible text.

More advanced character encoding detection, malformed text rejection, and binary content inspection remain future improvements.

---

## 16. Single Source File Retrieval

Two additional DTOs were introduced to support single-file source retrieval.

### SourceFileRequest

This record contains:

- Repository URL.
- Relative repository file path.

Both fields are validated using Jakarta Validation constraints.

### SourceFileResponse

This record contains:

| Field | Description |
|---|---|
| path | Original repository file path |
| sha | Git blob identifier |
| size | Original file size |
| content | Decoded source text |

Separating the external blob response from the application's own response model prevents GitHub-specific encoding details from unnecessarily entering the public API contract.

### Service Operation

The `getSourceFile(String url, String path)` method was implemented inside `GitHubService`.

The operation retrieves eligible files, locates the exact requested path, obtains the associated blob identifier, and delegates file downloading and decoding.

The Java Stream API and `Optional` were used to locate the requested entry.

A nonexistent or ineligible file path produces HTTP 404.

### Internal API Endpoint

`POST /api/v1/repositories/source`

### Example Request Body

```json
{
    "url": "https://github.com/Sa-sketch-max/RepoPilotAI",
    "path": "pom.xml"
}
```

### Successful Retrieval Evidence

The application successfully retrieved its own Maven configuration file.

| Attribute | Retrieved Value |
|---|---|
| File path | pom.xml |
| File size | 3,462 bytes |
| Blob SHA | c730b131fcd6e4e5287a516ca2b2a69398efda60 |
| Java version identified in content | 21 |
| Spring Boot version identified in content | 4.1.3 |

The returned content contained the complete readable Maven XML configuration, including application dependencies and build configuration.

This verified that the source retrieval and decoding pipeline worked for the tested file.

The application currently retrieves the raw source content; automatic interpretation of its architectural significance will be introduced during the static analysis phase.

---

## 17. Service-Layer Refactoring

The initial single-file retrieval implementation combined file discovery, external API communication, response validation, decoding, and response construction inside one public method.

Although this implementation worked, directly reusing it for bulk retrieval would introduce redundant network requests.

A refactoring operation was performed to separate file selection from actual blob downloading.

### Refactored Methods

| Method | Access | Responsibility |
|---|---|---|
| getSourceFile() | Public | Locate one eligible source file |
| downloadSourceFile() | Private | Retrieve, validate, and decode one Git blob |
| getAllSourceFiles() | Public | Coordinate retrieval of all eligible source files |

The private `downloadSourceFile()` method contains the reusable Git Blobs API communication and decoding logic.

Both public source retrieval methods delegate to this helper.

### Engineering Principles Applied

- DRY — Don't Repeat Yourself.
- Encapsulation.
- Separation of concerns.
- Method-level responsibility separation.
- Code reusability.
- Reduced external API communication.

The refactoring preserves the intended single-file retrieval behavior while enabling more efficient bulk ingestion.

---

## 18. Bulk Source Code Retrieval Engine

The `getAllSourceFiles(String url)` method was introduced to retrieve multiple eligible source files within a single application operation.

### Processing Workflow

1. Retrieve repository metadata.
2. Retrieve the recursive repository tree.
3. Apply the source file filtering engine.
4. Validate aggregate repository resource limits.
5. Extract repository owner and name.
6. Initialize a collection for retrieved source files.
7. Iterate through eligible tree entries.
8. Retrieve each blob using the private download helper.
9. Decode and validate each file.
10. Collect the resulting source file responses.
11. Return the complete collection.

### Internal API Endpoint

`POST /api/v1/repositories/sources`

Unlike the single-file endpoint, this operation returns an array of decoded source file responses.

### Processing Model

The initial implementation uses sequential file downloads.

This approach was selected to maintain implementation simplicity and predictable execution behavior during the initial ingestion phase.

Parallel file retrieval may be introduced after appropriate concurrency controls, timeout handling, and API quota management are established.

---

## 19. External API Communication Optimization

The original single-file retrieval operation normally required three GitHub API requests:

1. Repository metadata retrieval.
2. Recursive repository tree retrieval.
3. Git blob retrieval.

Repeatedly invoking the original operation for every source file would cause metadata and tree retrieval to be repeated unnecessarily.

The optimized bulk retrieval implementation obtains metadata and tree information only once.

For N eligible files:

**Original approach:** 3N external requests.

**Optimized bulk approach:** N + 2 external requests.

### Theoretical Request Comparison

| Eligible Files | Original Approach | Bulk Approach | Requests Saved |
|---:|---:|---:|---:|
| 10 | 30 | 12 | 18 |
| 25 | 75 | 27 | 48 |
| 50 | 150 | 52 | 98 |
| 100 | 300 | 102 | 198 |
| 200 | 600 | 202 | 398 |

For a repository containing 100 eligible files, the optimized design reduces theoretical external request consumption by approximately 66%.

These figures are calculated from the request structure and are not measured performance benchmark results.

Actual execution remains dependent on GitHub availability, API quotas, network conditions, and potential failures.

---

## 20. Updated REST API Architecture

By the end of Day 3, RepoPilot AI exposed six functional REST endpoints.

| HTTP Method | Endpoint | Responsibility |
|---|---|---|
| GET | /api/v1/health | Application health verification |
| POST | /api/v1/repositories | Repository metadata retrieval |
| POST | /api/v1/repositories/tree | Recursive repository tree extraction |
| POST | /api/v1/repositories/files | Eligible file metadata retrieval |
| POST | /api/v1/repositories/source | Single source file retrieval |
| POST | /api/v1/repositories/sources | Bulk source code retrieval |

### Request Contract

Repository metadata, tree retrieval, eligible file retrieval, and bulk source retrieval accept the repository URL.

Single-file retrieval accepts both the repository URL and the requested file path.

All repository operations remain exposed through the repository controller.

Business logic, external communication, file filtering, and decoding remain separated from the controller layer.

---

## 21. Updated Repository Module Structure

```text
src/main/java/com/repopilot/
|
+-- repository/
|   |
|   +-- controller/
|   |   +-- RepositoryController.java
|   |
|   +-- service/
|   |   +-- GitHubService.java
|   |
|   +-- dto/
|   |   +-- RepositoryRequest.java
|   |   +-- RepositoryResponse.java
|   |   +-- GitTreeEntry.java
|   |   +-- GitTreeResponse.java
|   |   +-- GitBlobResponse.java
|   |   +-- SourceFileRequest.java
|   |   +-- SourceFileResponse.java
|   |
|   +-- util/
|       +-- RepositoryUrlParser.java
|       +-- RepositoryFileFilter.java
|       +-- RepositoryLimits.java
|
+-- common/
    +-- exception/
```

### Updated Test Structure

```text
src/test/java/com/repopilot/
|
+-- RepopilotApplicationTests.java
|
+-- repository/
    +-- util/
        +-- RepositoryUrlParserTest.java
        +-- RepositoryFileFilterTest.java
        +-- RepositoryLimitsTest.java
```

The structure above focuses on the components relevant to repository ingestion and its associated testing infrastructure.

---

## 22. Source File Filtering Unit Testing

A dedicated JUnit test class named `RepositoryFileFilterTest` was implemented.

Ten test cases were introduced to verify the behavior of the file eligibility engine.

| Test Scenario | Expected Behavior | Result |
|---|---|---|
| Valid Java source file | Accepted | Passed |
| Valid configuration file | Accepted | Passed |
| Binary image file | Rejected | Passed |
| Generated directory file | Rejected | Passed |
| Oversized source file | Rejected | Passed |
| Empty source file | Rejected | Passed |
| Directory entry | Rejected | Passed |
| Environment file | Rejected | Passed |
| Symbolic link | Rejected | Passed |
| Dockerfile | Accepted | Passed |

**Total filtering tests: 10**

**Successful filtering tests: 10**

The tests use artificial Git tree entries rather than actual GitHub API requests.

This ensures that the filtering logic can be verified independently of network availability and external API behavior.

---

## 23. Repository Resource Limit Unit Testing

A dedicated test class named `RepositoryLimitsTest` was implemented.

The tests validate aggregate repository size restrictions and maximum eligible file counts.

### Boundary Value Testing

Special emphasis was placed on testing values exactly at the configured boundaries and immediately beyond the supported limits.

| Test Scenario | Expected Behavior | Result |
|---|---|---|
| Valid repository containing 10 files | Accepted | Passed |
| Exactly 200 eligible files | Accepted | Passed |
| 201 eligible files | HTTP 422 exception | Passed |
| Exactly 10 MiB combined size | Accepted | Passed |
| 10.25 MiB combined size | HTTP 422 exception | Passed |
| Empty eligible file collection | Accepted | Passed |

**Total resource limit tests: 6**

**Successful resource limit tests: 6**

The tests introduced practical usage of:

- `assertDoesNotThrow()`.
- `assertThrows()`.
- `assertEquals()`.
- Reusable test fixture generation.
- Boundary value analysis.
- Exception status verification.

These tests confirm the behavior of the resource validation utility in isolation.

---

## 24. REST API Testing and Regression Verification

Manual API testing was performed using Postman.

### Single Source Retrieval Scenarios

| Scenario | Expected Status | Result |
|---|---:|---|
| Retrieve a valid eligible file | 200 | Passed |
| Request a nonexistent file | 404 | Passed |
| Request an excluded environment path | 404 | Passed |
| Submit an empty file path | 400 | Passed |

The excluded environment path scenario verified that the requested path was unavailable through the eligible source retrieval endpoint. Dedicated unit tests separately verified the environment filename filtering rule.

### Regression Testing

After service-layer refactoring and bulk retrieval implementation, previously implemented endpoints were tested again to verify that existing functionality remained operational.

| Endpoint | Final Result |
|---|---|
| Health check | Passed |
| Repository metadata retrieval | Passed |
| Recursive tree retrieval | Passed |
| Eligible file retrieval | Passed |
| Single source retrieval | Passed |
| Bulk source retrieval | Passed |

All six application endpoints were reported operational after correcting request body configuration errors encountered during testing.

Manual API regression testing was successfully completed.

Dedicated automated GitHub service integration tests remain a future improvement.

---

## 25. Complete Maven Automated Test Suite

The complete application test suite was executed using the Windows Maven Wrapper.

### Command Executed

```powershell
.\mvnw.cmd test
```

The command performed production source compilation, test source compilation, test dependency resolution, Spring Boot application context initialization, and automated test execution through the Maven Surefire Plugin.

### Final Test Results

| Test Class | Tests Executed | Failures | Errors |
|---|---:|---:|---:|
| RepopilotApplicationTests | 1 | 0 | 0 |
| RepositoryUrlParserTest | 5 | 0 | 0 |
| RepositoryFileFilterTest | 10 | 0 | 0 |
| RepositoryLimitsTest | 6 | 0 | 0 |
| **Total** | **22** | **0** | **0** |

### Maven Build Output

```text
Tests run: 22, Failures: 0, Errors: 0, Skipped: 0

BUILD SUCCESS

Total time: 12.683 s
Finished at: 2026-12-10T08:49:04+05:30
```

### Build Statistics

| Metric | Result |
|---|---:|
| Production Java source files compiled | 16 |
| Test Java source files compiled | 4 |
| Total automated tests | 22 |
| Successful tests | 22 |
| Failed tests | 0 |
| Test execution errors | 0 |
| Skipped tests | 0 |
| Executed test success rate | 100% |

The automated test suite confirmed successful execution of all currently implemented utility tests and the Spring Boot application context test.

A 100% executed test success rate does not imply 100% code coverage or complete verification of every possible application behavior.

---

## 26. Application Infrastructure Verification

The Maven test execution also verified successful initialization of the application's existing database and framework infrastructure.

### Confirmed Runtime Environment

| Component | Version or Status |
|---|---|
| Java | 21.0.11 |
| Spring Boot | 4.1.3 |
| Hibernate ORM | 7.4.15.Final |
| PostgreSQL | 18.4 |
| Maven Surefire Plugin | 3.5.6 |
| HikariCP | Successfully initialized |
| JPA EntityManagerFactory | Successfully initialized |
| Spring ApplicationContext | Successfully initialized |
| PostgreSQL JDBC Driver | Successfully connected |

### Database Connection

`jdbc:postgresql://localhost:5432/repopilot`

### Database Schema

`repopilot/public`

### Transaction Isolation

`READ_COMMITTED`

The application successfully established a PostgreSQL connection through the configured HikariCP datasource.

Spring Data JPA reported zero repository interfaces, which is consistent with the current development stage because the persistence layer has not yet been implemented.

The successful database connection establishes a verified starting point for Day 4.

---

## 27. Compilation and Runtime Observations

The Maven build completed successfully despite several non-blocking warnings.

### Observed Warnings

- Deprecated API usage inside GitHubService.
- Spring JPA open-in-view enabled by default.
- Mockito dynamic agent attachment warning.
- Future JDK restrictions regarding dynamic agent loading.
- Missing optional test resources directory.
- No JTA platform configured.

These warnings did not prevent compilation or successful test execution.

The deprecated API warning is consistent with earlier usage of the `UNPROCESSABLE_ENTITY` status constant, although the exact remaining deprecated usage should be confirmed through compiler diagnostics.

The open-in-view configuration will be reviewed during the database persistence implementation.

Mockito agent configuration can be addressed as part of future testing infrastructure improvements.

JTA integration is not currently required for the application's intended local database transaction model.

---

## 28. Technical Challenges Encountered

Several implementation and configuration issues were encountered during Day 3.

These included:

- Unresolved repository tree retrieval method references.
- Missing or incorrectly named Java record accessors.
- Unresolved source file filtering utility references.
- Missing service-layer methods.
- Incorrect method and conditional block boundaries.
- Missing return statement compilation errors.
- Unreachable Base64 decoding logic.
- Ambiguous Spring MVC endpoint mappings.
- HTTP 405 caused by unsupported request methods.
- HTTP 400 caused by incorrect JSON request property names.
- Missing required source file path values.
- Missing repository resource validation references.
- Missing reusable download method references during refactoring.

These challenges were investigated through IntelliJ compiler diagnostics, application startup logs, HTTP responses, source code inspection, and Postman testing.

The blocking issues were resolved before the final successful Maven test execution.

Detailed root cause analysis and resolution procedures will be recorded separately in the Day 3 debugging log.

---

## 29. Complete Repository Ingestion Workflow

The repository ingestion pipeline now follows the following conceptual execution flow:

```text
Client / Postman
        |
        v
RepositoryController
        |
        v
Request Deserialization
        |
        v
Jakarta Request Validation
        |
        v
GitHubService
        |
        v
RepositoryUrlParser
        |
        v
GitHub Repository Metadata API
        |
        v
Default Branch Resolution
        |
        v
GitHub Git Trees API
        |
        v
GitTreeResponse
        |
        v
Tree Completeness Validation
        |
        v
RepositoryFileFilter
        |
        v
Eligible Git Tree Entries
        |
        v
RepositoryLimits Validation
        |
        v
Bulk Source Retrieval Loop
        |
        v
GitHub Git Blobs API
        |
        v
Blob Response Validation
        |
        v
Base64 Decoding
        |
        v
Decoded File Size Verification
        |
        v
UTF-8 Text Conversion
        |
        v
SourceFileResponse Collection
        |
        v
JSON Serialization
        |
        v
HTTP Response
```

The workflow above represents the bulk retrieval path.

Single-file retrieval selects one matching eligible entry before invoking the same downloading and decoding helper.

Database persistence will be integrated into this pipeline during Day 4.

---

## 30. Backend Engineering Principles Applied

Day 3 introduced and reinforced several important software engineering principles.

### Separation of Concerns

HTTP handling, external API communication, file eligibility validation, aggregate resource validation, and data representation were assigned to distinct components.

### Defensive Programming

External API responses, file sizes, object types, encoding formats, and repository completeness are validated before processing continues.

### Fail-Fast Validation

Invalid files and repositories are rejected as early as possible to avoid unnecessary computation and network communication.

### Resource Bounding

Individual and aggregate limits restrict the amount of repository content processed by a bulk retrieval operation.

### Encapsulation

Internal blob downloading and decoding logic is exposed only through a private helper method.

### Code Reusability

Single-file and bulk retrieval share the same downloading implementation.

### Service-Layer Orchestration

Complex repository ingestion operations are assembled from smaller, reusable service methods.

### API Contract Design

Distinct request and response DTOs establish clear communication boundaries between the client, application, and external GitHub API.

### Performance-Oriented Design

Redundant metadata and tree requests were eliminated from the bulk ingestion loop.

### Test-Driven Verification

Independent utility tests and manual API regression testing were used to verify implementation behavior.

---

## 31. Technical Knowledge Acquired

The development session provided practical exposure to the following technical concepts:

### Java Programming

- Records and generated accessors.
- Generic collections.
- Java Sets and ArrayLists.
- Stream API operations.
- Lambda expressions.
- Method references.
- Optional.
- Exception propagation.
- Static utility methods.
- Private helper methods.
- Primitive and wrapper data types.
- Byte arrays.
- Base64 encoding and decoding.
- UTF-8 character encoding.

### Backend Engineering

- External REST API communication.
- Recursive resource retrieval.
- Service-layer orchestration.
- Input and external response validation.
- HTTP response status handling.
- Resource management.
- API request optimization.
- Synchronous network operations.
- Data transfer object design.
- Defensive backend development.

### Software Testing

- Unit testing.
- Positive and negative test scenarios.
- Boundary value analysis.
- Test fixture generation.
- Regression testing.
- Spring Boot application context testing.
- Maven build lifecycle.
- Maven Surefire test execution.

### Software Engineering

- Refactoring.
- Separation of concerns.
- Encapsulation.
- DRY principle.
- Maintainability.
- Systematic debugging.
- Dependency reuse.
- Modular application architecture.

---

## 32. Current Architectural Limitations

Although the repository ingestion engine is functional, several limitations remain.

### No Persistent Repository Storage

Retrieved source files currently exist temporarily in application memory and are returned through API responses.

Repository metadata and source contents are not yet stored in PostgreSQL.

### Synchronous External Communication

GitHub API requests are executed synchronously.

Bulk retrieval therefore occupies the processing request until the operation finishes or fails.

### Limited API Quota Management

The current implementation does not include a comprehensive authenticated GitHub request strategy or proactive rate-limit management.

The maximum bulk file count does not guarantee sufficient external API quota.

### Sequential File Retrieval

Source files are downloaded one at a time.

Parallel retrieval and controlled concurrency remain future improvements.

### All-or-Nothing Bulk Response

An individual download failure can terminate the entire bulk retrieval request.

Partial success reporting, resumable ingestion, and retry strategies have not yet been introduced.

### Incomplete Secret Detection

Environment filename filtering provides limited protection.

Additional secret scanning and redaction are required before repository content can safely be transmitted to external AI services.

### Limited File Type Detection

File eligibility is primarily determined through extensions, filenames, paths, object types, modes, and sizes.

Content-based language detection and binary inspection are not yet implemented.

### No Commit-Pinned Persistence

Repository retrieval currently operates using the discovered default branch and tree information.

A persistent repository snapshot model must be introduced to maintain consistent source versions for future analysis and citations.

### Limited Automated Integration Coverage

The current automated tests focus on utility behavior and application context initialization.

Mocked GitHub responses, timeout scenarios, blob decoding failures, and complete service-level ingestion workflows require additional automated tests.

### No Static Code Analysis

RepoPilot AI can retrieve source text but cannot yet automatically identify Java classes, methods, dependencies, or business logic.

This functionality will begin during Day 5.

---

## 33. Project Milestone Achieved

Day 3 marks the successful implementation of the initial repository ingestion subsystem.

RepoPilot AI has progressed through three foundational development stages:

| Development Day | Capability Established |
|---|---|
| Day 1 | Application infrastructure and backend foundation |
| Day 2 | GitHub repository metadata retrieval |
| Day 3 | Repository structure discovery and actual source code ingestion |

The application can now obtain the source material required by its future software intelligence engine.

This establishes a foundational dependency for:

- Static Java source code analysis.
- Spring Boot architectural component identification.
- Method and class indexing.
- Code knowledge graph construction.
- Dependency relationship extraction.
- API endpoint discovery.
- Execution flow analysis.
- Semantic code retrieval.
- Retrieval-Augmented Generation.
- Evidence-backed repository Q&A.
- Automated architecture documentation.
- Forward Deployed Engineering workflows.

These capabilities remain planned future modules and have not yet been implemented.

---

## 34. Preparation for Day 4

Day 4 will focus on PostgreSQL persistence and database architecture.

The current ingestion engine will be extended so retrieved repository information can be stored and reused without requiring repeated GitHub API communication.

### Planned Development Objectives

- Verify the existing PostgreSQL environment.
- Design the initial relational database schema.
- Create repository persistence entities.
- Create source file persistence entities.
- Establish primary and foreign key relationships.
- Implement Spring Data JPA repositories.
- Introduce the persistence service layer.
- Integrate repository ingestion with database storage.
- Establish unique constraints.
- Prevent duplicate repository and file records.
- Introduce transaction boundaries.
- Ensure rollback behavior during persistence failures.
- Verify stored repository data.
- Implement database-focused automated tests.

The persistence design should avoid holding database transactions open unnecessarily during slow external GitHub API communication.

### Expected Outcome

RepoPilot AI will transition from temporary source retrieval to persistent repository storage.

---

## 35. Recommended Learning and Revision

As part of the integrated backend engineering learning workflow, the following concepts should be revised before proceeding to database persistence:

- HTTP request and response lifecycle.
- Spring MVC routing.
- JSON serialization and deserialization.
- Dependency injection.
- Service-layer orchestration.
- Input validation.
- External API integration.
- Java Stream API.
- Exception handling.
- Maven build lifecycle.
- Unit and regression testing.

### Primary Learning Resource

**Backend from First Principles — Sriniously**

Recommended topics for Day 4 preparation:

- Relational database fundamentals.
- Database schema design.
- PostgreSQL.
- Primary and foreign keys.
- Database relationships.
- Unique constraints.
- Transactions.
- Indexing.

The learning objective is to understand the reasoning behind the persistence architecture rather than simply implementing JPA annotations and repository interfaces.

---

## 36. Final Development Summary

Day 3 successfully established the initial source code ingestion engine of RepoPilot AI.

The application can retrieve repository metadata, dynamically identify the default branch, extract recursive directory structures, filter eligible source files, validate bulk resource consumption, retrieve Git blobs, decode Base64 content, and return readable source text.

Service-layer refactoring introduced reusable downloading logic shared by both single-file and bulk source retrieval operations.

Manual regression testing confirmed operational behavior across all six REST endpoints.

The complete Maven test suite executed successfully with 22 passing tests, zero failures, zero errors, and zero skipped tests.

The application context initialized successfully, and PostgreSQL connectivity was verified.

The next development milestone is the implementation of persistent repository storage using PostgreSQL, Hibernate, and Spring Data JPA.

---

## Day 3 Final Status

| Component | Status |
|---|---|
| Git Trees API integration | Completed |
| Recursive repository extraction | Completed |
| Source file filtering engine | Completed |
| Repository resource validation | Completed |
| Git Blobs API integration | Completed |
| Base64 decoding | Completed |
| UTF-8 source conversion | Completed |
| Single source file retrieval | Completed |
| Bulk source retrieval | Completed |
| Service-layer refactoring | Completed |
| Manual API regression testing | Passed |
| URL parser tests | 5/5 Passed |
| File filtering tests | 10/10 Passed |
| Repository limits tests | 6/6 Passed |
| Application context test | 1/1 Passed |
| Complete Maven test suite | 22/22 Passed |
| Maven build | BUILD SUCCESS |
| PostgreSQL connectivity | Verified |
| Database persistence | Scheduled for Day 4 |

**Day 3 Implementation Status: COMPLETED**

**Day 3 Automated Testing Status: PASSED**

**Next Milestone: PostgreSQL Persistence and Database Architecture**

---

*RepoPilot AI — Understand the code. Discover the architecture. Engineer with intelligence.*