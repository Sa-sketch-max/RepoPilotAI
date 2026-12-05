# RepoPilot AI — System Architecture

## 1. System Overview

RepoPilot AI is a Software Intelligence and Integration Engineering Platform designed to help software engineers and Forward Deployed Engineers understand, analyze and adapt unfamiliar software systems.

The platform consists of two interconnected product modules.

### Core Software Intelligence Engine

- GitHub repository ingestion
- Java and Spring Boot static code analysis
- Code knowledge graph
- Hybrid search
- Repository Q&A with source citations
- Automatic architecture documentation
- Interactive dependency graphs
- API endpoint and execution-flow analysis

### FDE Workspace

- System discovery
- Customer requirement-to-code mapping
- Integration planning
- Change impact analysis
- Evidence-backed implementation reports

Both modules will operate on a shared intelligence infrastructure rather than maintaining separate analysis and retrieval systems.

---

## 2. Architectural Pattern

**Feature-Based Modular Monolith**

RepoPilot AI follows a modular monolithic architecture in which functionality is divided into independent logical modules within a single deployable Spring Boot application.

Each module is responsible for a specific domain or capability.

### Reasons for Choosing a Modular Monolith

- Simplified development and deployment.
- Reduced infrastructure complexity.
- Clear separation of responsibilities.
- Easier debugging and integration testing.
- Reduced network communication overhead between internal modules.
- Shared database infrastructure.
- Incremental development of new capabilities.
- Possibility of extracting individual services in the future.

### Why Not Microservices?

RepoPilot AI is currently being developed by an individual developer.

Microservices would introduce additional complexity involving distributed transactions, service discovery, inter-service communication, deployment orchestration and distributed observability.

These complexities are unnecessary for the initial product requirements.

The architectural priority is modularity, correctness and maintainability rather than premature distribution.

---

## 3. Target High-Level System Architecture

The following represents the planned architecture of the complete platform. Not all components have been implemented yet.

```mermaid
flowchart TD
    UI[React Frontend] --> API[Spring Boot REST API]

    API --> REPO[Repository Module]
    REPO --> GH[GitHub REST API]
    REPO --> ING[Ingestion Pipeline]

    ING --> PARSER[Java Static Analysis]
    PARSER --> GRAPH[Code Knowledge Graph]
    PARSER --> CHUNK[Code Chunking]

    CHUNK --> EMB[Embedding Generation]
    EMB --> DB[(PostgreSQL + pgvector)]

    GRAPH --> DB
    DB --> SEARCH[Hybrid Search Engine]
    GRAPH --> SEARCH

    SEARCH --> AI[AI Intelligence Engine]
    AI --> GEMINI[Gemini LLM]

    AI --> CORE[Software Intelligence Engine]
    AI --> FDE[FDE Workspace]

    GRAPH --> CORE
    GRAPH --> FDE

    CORE --> UI
    FDE --> UI
```

---

## 4. Current Implemented Architecture — Day 2

As of Day 2, the repository metadata retrieval pipeline has been implemented and tested.

```mermaid
flowchart TD
    CLIENT[Client / Postman] --> CONTROLLER[RepositoryController]

    CONTROLLER --> VALIDATION[Request Validation]
    VALIDATION --> SERVICE[GitHubService]

    SERVICE --> PARSER[RepositoryUrlParser]
    PARSER --> SERVICE

    SERVICE --> REST[Spring RestClient]
    REST --> GITHUB[GitHub REST API]

    GITHUB --> REST
    REST --> DTO[RepositoryResponse]
    DTO --> CONTROLLER
    CONTROLLER --> CLIENT

    VALIDATION -. Exception .-> ERROR[GlobalExceptionHandler]
    PARSER -. Exception .-> ERROR
    REST -. Exception .-> ERROR

    ERROR --> RESPONSE[ErrorResponse]
    RESPONSE --> CLIENT
```

### Current Capabilities

- Accept public GitHub repository URLs.
- Validate incoming request data.
- Parse repository owners and names.
- Communicate with the GitHub REST API.
- Retrieve repository metadata.
- Deserialize external JSON responses.
- Return structured API responses.
- Handle tested invalid requests and external repository-not-found errors.

Source code ingestion, repository persistence, static analysis and AI intelligence remain planned components.

---

## 5. Backend Module Architecture

| Module | Responsibility | Status |
|---|---|---|
| common | Shared infrastructure and exception handling | Partial |
| health | Application health verification | Implemented |
| repository | GitHub repository management | Partial |
| ingestion | Source code retrieval and processing | Planned |
| analysis | Java and Spring Boot static analysis | Planned |
| graph | Knowledge graph construction | Planned |
| search | Hybrid semantic and keyword search | Planned |
| intelligence | RAG and AI reasoning | Planned |
| documentation | Automatic architecture documentation | Planned |
| fde | Forward Deployed Engineering workspace | Planned |

The repository module currently supports metadata retrieval only. Repository ingestion and persistence will be introduced in subsequent milestones.

---

## 6. Package Architecture

### Current Implemented Structure

```text
com.repopilot
│
├── RepopilotApplication.java
│
├── common
│   └── exception
│       ├── ErrorResponse.java
│       └── GlobalExceptionHandler.java
│
├── health
│   └── HealthController.java
│
└── repository
    ├── controller
    │   └── RepositoryController.java
    │
    ├── service
    │   └── GitHubService.java
    │
    ├── dto
    │   ├── RepositoryRequest.java
    │   └── RepositoryResponse.java
    │
    └── util
        └── RepositoryUrlParser.java
```

### Test Architecture

```text
src/test/java/com/repopilot
│
└── repository
    └── util
        └── RepositoryUrlParserTest.java
```

### Planned Module Structure

```text
com.repopilot
│
├── common
├── health
├── repository
├── ingestion
├── analysis
├── graph
├── search
├── intelligence
├── documentation
└── fde
```

Each module will introduce its own controllers, services, DTOs, domain models and persistence components when necessary.

---

## 7. Layered Architecture Within Modules

Although the application follows feature-based modularity, individual modules may contain conventional architectural layers.

### Controller Layer

Responsible for handling HTTP requests, validating incoming data and returning HTTP responses.

Controllers delegate application logic to service components.

### Service Layer

Responsible for application logic, orchestration and external service communication.

### DTO Layer

Defines the data contracts used for communication between clients, external services and application components.

### Utility Layer

Contains focused, reusable operations such as repository URL parsing.

### Persistence Layer — Planned

Responsible for database communication and persistent storage of domain data.

This layer will use Spring Data JPA and specialized database queries where required.

### Analysis Layer — Planned

Responsible for source code parsing, symbol extraction, dependency resolution and graph construction.

---

## 8. Repository Module Architecture

The repository module establishes communication between RepoPilot AI and GitHub.

### Component Responsibilities

| Component | Responsibility |
|---|---|
| RepositoryController | Exposes repository-related REST endpoints |
| GitHubService | Communicates with the GitHub REST API |
| RepositoryUrlParser | Validates and extracts repository information |
| RepositoryRequest | Represents incoming request data |
| RepositoryResponse | Represents retrieved repository metadata |

### Dependency Relationships

```mermaid
classDiagram
    class RepositoryController {
        -GitHubService gitHubService
        +importRepository(RepositoryRequest) RepositoryResponse
    }

    class GitHubService {
        -RestClient restClient
        +getRepository(String) RepositoryResponse
    }

    class RepositoryUrlParser {
        +parse(String) String[]
    }

    class RepositoryRequest {
        +String url
    }

    class RepositoryResponse {
        +Long id
        +String name
        +String fullName
        +String description
        +String language
        +String defaultBranch
        +String htmlUrl
        +Owner owner
    }

    class Owner {
        +String login
    }

    RepositoryController --> GitHubService
    RepositoryController ..> RepositoryRequest
    RepositoryController ..> RepositoryResponse
    GitHubService ..> RepositoryUrlParser
    GitHubService ..> RepositoryResponse
    RepositoryResponse *-- Owner
```

### Separation of Concerns

The controller does not perform URL parsing or external HTTP communication.

GitHubService manages external API communication while delegating URL parsing to RepositoryUrlParser.

This separation allows individual components to be modified and tested independently.

---

## 9. Request Lifecycle

```mermaid
sequenceDiagram
    participant C as Client
    participant RC as RepositoryController
    participant GS as GitHubService
    participant P as RepositoryUrlParser
    participant HTTP as RestClient
    participant GH as GitHub API

    C->>RC: POST /api/v1/repositories
    Note over RC: Deserialize and validate request
    RC->>GS: getRepository(url)
    GS->>P: parse(url)
    P-->>GS: Owner and repository name
    GS->>HTTP: GET /repos/owner/repo
    HTTP->>GH: HTTPS request
    GH-->>HTTP: JSON repository metadata
    HTTP-->>GS: RepositoryResponse
    GS-->>RC: RepositoryResponse
    RC-->>C: HTTP 200 + JSON
```

### Communication Model

RepoPilot currently uses synchronous HTTP communication.

The incoming request thread waits until the external GitHub API request completes.

This approach is appropriate for the initial metadata retrieval operation.

Long-running repository ingestion will eventually be separated from the initial HTTP request through asynchronous background processing.

---

## 10. API Architecture

RepoPilot follows a versioned REST API architecture.

### Base URL

`http://127.0.0.1:8081/api/v1`

### Implemented Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| GET | /api/v1/health | Verify HTTP service availability |
| POST | /api/v1/repositories | Retrieve GitHub repository metadata |

### Repository Metadata Request

```json
{
    "url": "https://github.com/octocat/Hello-World"
}
```

### Illustrative Successful Response

```json
{
    "id": 1296269,
    "name": "Hello-World",
    "full_name": "octocat/Hello-World",
    "description": "My first repository on GitHub!",
    "language": null,
    "default_branch": "master",
    "html_url": "https://github.com/octocat/Hello-World",
    "owner": {
        "login": "octocat"
    }
}
```

### API Design Principles

- Consistent endpoint naming.
- Explicit HTTP status codes.
- Input validation at API boundaries.
- DTO-based communication.
- Structured error responses.
- Versioned API contracts.
- Separation of request handling and application logic.

---

## 11. External Integration Architecture

### GitHub REST API

GitHub is the primary external source of repository information.

| Configuration | Value |
|---|---|
| External service | GitHub REST API |
| Protocol | HTTPS |
| Base URL | https://api.github.com |
| HTTP client | Spring RestClient |
| Data format | JSON |
| Authentication | Unauthenticated public API access initially |

### Current Integration

`GET /repos/{owner}/{repository}`

### Planned Integrations

- Repository branch retrieval.
- Repository tree extraction.
- Source file retrieval.
- Git commit metadata.
- Authenticated API access when required.

### External Integration Principles

- Validate input before external communication.
- Construct requests against a known external API hostname.
- Handle external service failures.
- Avoid exposing credentials.
- Respect API rate limits.
- Configure bounded connection and response timeouts.
- Introduce controlled retries where appropriate.

Timeout configuration and retry mechanisms remain planned improvements.

---

## 12. Exception Handling Architecture

RepoPilot uses centralized exception handling through GlobalExceptionHandler.

```mermaid
flowchart TD
    REQUEST[Incoming Request] --> PROCESS[Request Processing]
    PROCESS --> RESULT{Successful?}

    RESULT -->|Yes| SUCCESS[Success Response]
    RESULT -->|No| EXCEPTION[Exception Propagation]

    EXCEPTION --> HANDLER[GlobalExceptionHandler]

    HANDLER --> INVALID[400 Bad Request]
    HANDLER --> MISSING[404 Not Found]
    HANDLER --> LIMIT[429 Too Many Requests]
    HANDLER --> EXTERNAL[502 Bad Gateway]

    INVALID --> ERROR[Structured ErrorResponse]
    MISSING --> ERROR
    LIMIT --> ERROR
    EXTERNAL --> ERROR
```

### Exception Mapping

| Condition | HTTP Status |
|---|---|
| Invalid repository URL | 400 |
| Request validation failure | 400 |
| Repository not found or inaccessible | 404 |
| GitHub rate limit exceeded | 429 |
| Other external API failures | 502 |
| External HTTP client failures | 502 |

### Standard Error Response

```json
{
    "status": 400,
    "message": "Invalid GitHub repository URL",
    "timestamp": "2026-12-05T09:00:00Z"
}
```

The timestamp above is illustrative.

### Current Architectural Limitation

The global IllegalArgumentException handler is broad. Future versions should introduce domain-specific exceptions to avoid incorrectly classifying unrelated application errors.

Rate-limit and external network failure handling require additional dedicated testing.

---

## 13. Database Architecture

### Primary Database

PostgreSQL has been selected as the primary database for RepoPilot AI.

### Planned Storage Domains

| Domain | Stored Information |
|---|---|
| Repositories | Repository metadata and ingestion status |
| Repository Files | File paths, source content and checksums |
| Code Symbols | Classes, interfaces, methods and declarations |
| Code Relationships | Dependencies and method relationships |
| Code Chunks | Searchable source code fragments |
| Embeddings | Semantic vector representations |
| Conversations | Repository-specific questions and answers |
| FDE Projects | Customer requirements and integration plans |
| Reports | Evidence-backed implementation reports |

### Vector Storage

The pgvector PostgreSQL extension will be introduced to support vector similarity search.

Keeping metadata, code representations and embeddings within PostgreSQL reduces initial infrastructure complexity.

### Current Status

Database connectivity was configured during Day 1.

Repository persistence, database schema design and vector storage have not yet been implemented.

---

## 14. Planned Software Intelligence Architecture

The Software Intelligence Engine will operate on a shared representation of the imported codebase.

### Processing Pipeline

```mermaid
flowchart TD
    A[Repository Import] --> B[Source File Extraction]
    B --> C[File Filtering]
    C --> D[JavaParser AST]
    D --> E[Symbol Resolution]
    E --> F[Code Knowledge Graph]
    D --> G[Code Chunking]
    G --> H[Embedding Generation]
    H --> I[Vector Storage]
    F --> J[Hybrid Retrieval]
    I --> J
    J --> K[Context Construction]
    K --> L[Spring AI + Gemini]
    L --> M[Evidence-Backed Answer]
```

### Planned Components

**Static Analysis Engine**

Extract classes, methods, interfaces, annotations and source locations from Java source code.

**Knowledge Graph Engine**

Represent relationships between software components and support dependency traversal.

**Hybrid Retrieval Engine**

Combine keyword search, semantic similarity and relevant graph relationships.

**AI Intelligence Engine**

Generate explanations using retrieved source code and supporting metadata.

**Evidence Engine**

Validate source references and distinguish resolved relationships from inferred or unresolved relationships.

---

## 15. Planned FDE Workspace Architecture

The FDE Workspace will reuse the shared code intelligence infrastructure.

```mermaid
flowchart TD
    CUSTOMER[Customer Requirements] --> FDE[FDE Workspace]
    FDE --> DISCOVERY[System Discovery]
    DISCOVERY --> CORE[Shared Intelligence Core]

    CORE --> GRAPH[Code Knowledge Graph]
    CORE --> SEARCH[Hybrid Search]
    CORE --> SOURCE[Source Evidence]

    GRAPH --> MAPPING[Requirement-to-Code Mapping]
    SEARCH --> MAPPING
    SOURCE --> MAPPING

    MAPPING --> PLAN[Integration Planning]
    PLAN --> IMPACT[Change Impact Analysis]
    IMPACT --> REPORT[Implementation Report]
```

### Responsibilities

- Analyze existing software capabilities.
- Identify relevant APIs, modules and dependencies.
- Map customer requirements to existing code.
- Identify potential integration points.
- Analyze potentially affected software components.
- Generate evidence-backed implementation plans.

### Architectural Boundary

The FDE Workspace will generate recommendations and implementation plans.

The initial release will not autonomously modify, execute or deploy imported customer applications.

---

## 16. Technology Stack

| Technology | Responsibility | Status |
|---|---|---|
| Java 21 | Core application language | In use |
| Spring Boot | Backend framework | In use |
| Spring MVC | REST API handling | In use |
| RestClient | External HTTP communication | In use |
| Jackson | JSON processing | In use |
| Jakarta Validation | Request validation | In use |
| Maven | Dependency and build management | In use |
| PostgreSQL | Persistent storage | Configured |
| JUnit 5 | Automated testing | In use |
| JavaParser | Java static analysis | Planned |
| Symbol Solver | Symbol resolution | Planned |
| JGraphT | Graph algorithms | Planned |
| pgvector | Semantic vector search | Planned |
| Spring AI | AI integration | Planned |
| Gemini | AI reasoning and explanations | Planned |
| React | Frontend application | Planned |
| React Flow | Graph visualization | Planned |
| Monaco Editor | Source code viewer | Planned |
| Docker | Reproducible deployment | Planned |

---

## 17. Security Architecture

### Current Security Measures

- Validate repository URLs before making external requests.
- Restrict repository input to GitHub HTTPS URLs.
- Construct external API requests using a predefined hostname.
- Keep database credentials in environment variables.
- Reject blank or missing request values.
- Return controlled error messages for handled exceptions.

### Planned Security Measures

- Repository-level data isolation.
- API authentication and authorization.
- Secure GitHub token management.
- File count and size restrictions.
- Rate limiting.
- Protection against malicious repository content.
- Prompt injection mitigation.
- Safe source code rendering.
- Secret detection and redaction where appropriate.

Imported repository content must always be treated as untrusted data.

RepoPilot will analyze source code without executing imported applications.

---

## 18. Testing Architecture

### Current Testing Strategy

**Unit Testing**

JUnit tests independently verify RepositoryUrlParser.

**Manual API Testing**

Postman verifies the repository metadata endpoint and its error responses.

### Verified Results

| Test Category | Passed |
|---|---|
| Repository URL parser unit tests | 5/5 |
| Manual API tests | 5/5 |

### Planned Testing Strategy

- Controller integration tests.
- Mocked external API tests.
- Database integration tests.
- Parser and symbol resolution tests.
- Knowledge graph correctness tests.
- Retrieval quality evaluation.
- Citation validation.
- FDE requirement-mapping evaluation.
- Performance and reliability testing.

The RepoBench evaluation framework will be introduced to measure the correctness and quality of software intelligence capabilities.

---

## 19. Architectural Decision Records

### ADR-001 — Modular Monolith

**Decision:** Use a feature-based modular monolith.

**Reason:** Reduce infrastructure complexity while maintaining separation of responsibilities.

**Status:** Accepted.

### ADR-002 — Java and Spring Boot

**Decision:** Use Java 21 and Spring Boot as the primary backend technologies.

**Reason:** Strong support for backend development, dependency injection, database integration and modular application architecture.

**Status:** Accepted.

### ADR-003 — PostgreSQL

**Decision:** Use PostgreSQL as the primary persistence system.

**Reason:** Relational data integrity, flexible querying and support for future vector search through pgvector.

**Status:** Accepted.

### ADR-004 — GitHub REST API

**Decision:** Retrieve repository information through GitHub's REST API rather than web scraping.

**Reason:** Structured responses and documented integration mechanisms.

**Status:** Implemented for repository metadata.

### ADR-005 — Spring RestClient

**Decision:** Use RestClient for synchronous HTTP communication.

**Reason:** Compatibility with Spring MVC and straightforward external API integration.

**Trade-off:** Blocking request processing requires additional consideration for long-running operations.

**Status:** Implemented.

### ADR-006 — Java Records for DTOs

**Decision:** Use Java records for repository request and response DTOs.

**Reason:** Concise representation of data contracts with final record components and automatically generated accessors.

**Status:** Implemented.

### ADR-007 — Constructor Injection

**Decision:** Use constructor-based dependency injection.

**Reason:** Explicit dependencies, improved testability and support for final dependency fields.

**Status:** Implemented.

### ADR-008 — Centralized Exception Handling

**Decision:** Use RestControllerAdvice for shared exception handling.

**Reason:** Consistent error responses and reduced duplication across controllers.

**Status:** Implemented.

### ADR-009 — Shared Intelligence Infrastructure

**Decision:** The Software Intelligence Engine and FDE Workspace will share the same analysis, knowledge graph and retrieval infrastructure.

**Reason:** Avoid duplicated processing and maintain consistent source evidence across product capabilities.

**Status:** Accepted; implementation planned.

### ADR-010 — Java-Specific Static Analysis

**Decision:** Prioritize JavaParser and Symbol Solver for the initial release.

**Reason:** The platform requires Java-specific symbol resolution and Spring Boot architecture analysis rather than syntax parsing alone.

**Status:** Accepted; implementation planned.

---

## 20. Architectural Risks and Technical Debt

| Risk | Planned Mitigation |
|---|---|
| GitHub API rate limits | Authentication, bounded requests and rate-limit awareness |
| Slow external requests | Connection and response timeouts |
| Large repositories | File count and size restrictions |
| Blocking ingestion | Asynchronous job processing |
| Incorrect symbol resolution | Explicit unresolved relationship classification |
| AI hallucinations | Grounded retrieval and citation verification |
| Poor retrieval quality | Hybrid search and evaluation datasets |
| Cross-repository data leakage | Repository-scoped queries |
| Malicious source content | Treat imported content as untrusted |
| Increasing module coupling | Explicit module responsibilities and service boundaries |

---

## 21. Architecture Evolution

| Milestone | Architecture Change |
|---|---|
| Day 1 | Spring Boot foundation, database configuration and modular architecture |
| Day 2 | Repository metadata retrieval and centralized exception handling |
| Day 3 — Planned | Repository tree extraction and source file retrieval |
| Future | Repository ingestion and persistence |
| Future | Static analysis and symbol resolution |
| Future | Code knowledge graph |
| Future | Hybrid retrieval and AI intelligence |
| Future | FDE Workspace |
| Future | Interactive frontend and deployment |

---

## 22. Core Engineering Principles

- Separation of concerns.
- Single responsibility.
- Dependency injection.
- Explicit module boundaries.
- Fail-fast input validation.
- Consistent API contracts.
- Defensive programming.
- Evidence-backed AI responses.
- Repository-level isolation.
- Incremental development.
- Automated testing.
- Observable application behaviour.
- Avoidance of premature optimization.
- Correctness before unnecessary complexity.

---

## Architecture Status

**Project:** RepoPilot AI

**Architecture:** Feature-Based Modular Monolith

**Current milestone:** Day 2/30

**Implemented capability:** GitHub Repository Metadata Integration

**Next milestone:** Repository Tree Extraction and Source Code Retrieval

**Document status:** Living architectural reference, updated as the implementation evolves.