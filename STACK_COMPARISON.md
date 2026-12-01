# StockPilot - Cross-Stack Architecture Comparison

| Concept | P1: Struts 1.3 + Spring 5 | P2: Spring WebMVC 5.3 | P3: Vanilla + Spring REST 5.3 | P4: Vanilla + Spring Boot 4.1 | P5: Angular 21 + Spring Boot 4.1 | P6: Node + Express + SQLite |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Language & Servlet API** | Java 8 (`javax.*`) | Java 17 (`javax.*`) | Java 17 (`javax.*`) | Java 17 (`jakarta.*`) | Java 21 (`jakarta.*`) | Node 20+ (module) |
| **Server Runtime** | External Tomcat 9 | External Tomcat 9 | External Tomcat 9 | Embedded Tomcat 11 | Embedded Tomcat 11 + Node | Node.js + Express (port 3000) |
| **Packaging** | WAR | WAR | WAR | JAR | JAR | npm |
| **Front Controller** | `ActionServlet` (`web.xml`) | `DispatcherServlet` (Java Config) | `DispatcherServlet` (Java Config) | Auto-configured `DispatcherServlet` | Auto-configured `DispatcherServlet` | Express app + routers (`app.use`) |
| **Request Binding** | `ActionForm` bean | `@ModelAttribute` / `@RequestParam` | `@RequestBody` (manual Jackson) | `@RequestBody` (auto Jackson) | `@RequestBody` + TS interface | `express.json()` + `req.body` |
| **Validation** | `ActionForm.validate()` + `ActionErrors` | `@Valid` + `BindingResult` | `@Valid` + `@ControllerAdvice` | `@Valid` + RFC 7807 `ProblemDetail` | Reactive Forms + `ProblemDetail` | Hand-written checks -> JSON error body |
| **UI Rendering** | Server-side JSP + Tiles | Server-side JSP / JSTL | Client-side DOM (`fetch()`) | Client-side DOM (`fetch()`) | Client-side SPA (Signals + `@for`) | Client-side DOM (`fetch()`) |
