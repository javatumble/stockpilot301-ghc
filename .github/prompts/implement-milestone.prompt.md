---
description: Implement a milestone from SPEC.md, verify the build, and document takeaways in LEARNING_LOG.md
tools: ["read", "edit", "search", "execute"]
---
Read `SPEC.md`, `ARCHITECTURE.md` (if present), and `pom.xml` in this repository.

Implement **Milestone ${input:milestoneNumber:Enter milestone number (1-5)}** strictly following this repository's `.github/copilot-instructions.md` and `.github/instructions/`.

## Execution Steps
1. **Plan First:** Briefly list the files you will create or modify and explain how data flows across layers for this milestone.
2. **Implement Cleanly:** Write complete, working code for the StockPilot domain, respecting the project's runtime (Java 17 and the `javax.*` namespace) and server setup.
3. **Verify Build:** Run `mvn test-compile` to verify there are zero errors.
4. **Update Study Notes:** Append a structured entry for this milestone to `LEARNING_LOG.md` explaining:
   - What files were touched and why
   - How request binding, validation, and rendering work in this stack
   - How to test this milestone locally on Windows (http://localhost:8080/stockpilot-rest5/)
