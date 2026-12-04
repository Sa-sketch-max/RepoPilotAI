# Debugging Log

## Issue 001 — Maven Dependency Injection Error

**Error:** Guice/MissingImplementation — No implementation for ArtifactHandlerManager was bound.

**Probable cause:** Compatibility issue between IntelliJ's Maven integration and the selected Maven distribution.

**Suggested resolution:** Switch to bundled Maven and reload the Maven project.

**Learning:** Build-tool compatibility can cause project initialization failures even when the application source code is correct.

**Status:** Verify successful Maven synchronization.