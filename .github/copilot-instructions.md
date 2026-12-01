# StockPilot P3 - Vanilla + Spring REST 5.3 (Java 17, External Tomcat 9)

- **Java & APIs:** Java 17; `javax.*` namespace ONLY (`javax.servlet.*`, `javax.validation.*`) - NEVER use `jakarta.*`.
- **Packaging & Server:** WAR (`stockpilot-rest5.war`) deployed to external Apache Tomcat 9.
- **Base package:** `com.stockpilot` (sub-packages: `model`, `repository`, `service`, `web`)
- **Database:** H2 (`jdbc:h2:mem:stockpilot;DB_CLOSE_DELAY=-1`) initialised from `src/main/resources/schema.sql` and `data.sql`.
- **Domain:** Category, Product, StockMovement - see `SPEC.md`.
- **Architecture:**
  - Backend: `@RestController` JSON endpoints under `/api/...` plus `@RestControllerAdvice` for uniform JSON validation/error payloads.
  - Serialization: explicit `jackson-databind` + `jackson-datatype-jsr310` configured under `@EnableWebMvc`.
  - Frontend: plain HTML5, CSS3 and ES6+ JavaScript in `src/main/webapp/` (`index.html`, `app.js`, `styles.css`) using relative `./api/...` URLs so the Tomcat context path works.
- **Validation:** `javax.validation` (`@Valid`) on request DTOs.
