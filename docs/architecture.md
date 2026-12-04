# RepoPilot AI — System Architecture

## Architecture Pattern

Feature-based modular monolith.

## Why Modular Monolith?

- Simplifies development and deployment.
- Reduces distributed system complexity.
- Maintains separation of responsibilities.
- Allows modules to evolve independently within the application.
- Provides a foundation for future architectural expansion.

## Core Modules

| Module | Responsibility |
|---|---|
| Repository | GitHub repository management |
| Ingestion | Source code collection and processing |
| Analysis | Static code analysis |
| Graph | Code knowledge graph |
| Search | Hybrid information retrieval |
| Intelligence | AI reasoning and RAG |
| Documentation | Architecture documentation |
| FDE | Integration engineering workspace |

## Database

PostgreSQL is selected as the primary database. pgvector will be introduced during semantic search implementation.

## Engineering Principles

- Separation of concerns
- Dependency injection
- Evidence-backed AI responses
- Repository-level data isolation
- Secure configuration management
- Incremental development and testing