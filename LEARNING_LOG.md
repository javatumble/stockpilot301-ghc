# StockPilot Learning Log - P3: Vanilla + Spring REST 5.3

Study notes and architectural takeaways recorded per milestone.

## Milestone 1 - Health Check, Layout & Read-Only Seed Data

### Files touched

- Added `WebAppInitializer` and `WebConfig` to register Spring MVC, configure H2, initialize the database from `schema.sql` and `data.sql`, serve static files, and serialize Java time values as ISO strings.
- Added `Category`, `Product`, and `StockMovement` records for API responses; `Product.isLowStock()` applies the specified quantity-at-or-below-reorder threshold.
- Added `InventoryRepository`, `InventoryService`, and `InventoryController` for read-only product, category, and movement queries. Added health and home controllers for `/api/health` and the app root.
- Added `index.html`, `app.js`, and `styles.css` for the responsive navigation, seeded data tables, connection state, and low-stock indicator.

### Request binding, validation, and rendering

Milestone 1 uses GET requests only, so there is no request body to bind and no write validation to run yet. Spring maps `/api/products`, `/api/categories`, and `/api/movements` to controller methods; the service delegates reads to `JdbcTemplate` queries, and Spring/Jackson serializes the returned records to JSON. The explicit `JavaTimeModule` configuration serializes movement timestamps as readable ISO date-time strings. The browser's ES module fetches relative `./api/...` URLs with `async`/`await`, then creates table cells with `textContent` so seed values are rendered as text rather than markup.

### Local test on Windows

Run `mvn test-compile`, then run `.\run-local.ps1` from PowerShell. The helper builds and deploys the WAR to the configured Tomcat 9 installation; start Tomcat if needed and open http://localhost:8080/stockpilot-rest5/. Check `http://localhost:8080/stockpilot-rest5/api/health` for the database health response and `http://localhost:8080/stockpilot-rest5/api/products` for the seeded product JSON.

## Milestone 2 - Create & Validate a Product

### Files touched

- Added `CreateProductRequest` with `javax.validation` constraints for required fields, SKU format and length, product name length, non-negative reorder level, and non-negative price.
- Updated `WebConfig` to register the Bean Validation provider for Spring MVC. Added `ApiExceptionHandler` to return field-keyed JSON errors and `ProductFieldException` for duplicate SKU and invalid category business errors.
- Updated `InventoryController`, `InventoryService`, and `InventoryRepository` to bind and validate `POST /api/products`, check the selected category and duplicate SKU, insert a product with initial quantity `0` and active status, and return `201 Created` with the created product.
- Updated `index.html`, `app.js`, and `styles.css` with a responsive product form, category options from the categories API, accessible field-level errors, and a refreshed list after successful creation.

### Request binding, validation, and rendering

The browser serializes the form fields as JSON and sends them to `POST ./api/products`. Spring/Jackson binds the request body to `CreateProductRequest`, and `@Valid` runs its `javax.validation` constraints before the controller calls the service. Spring's validator uses Hibernate Validator's `ParameterMessageInterpolator`, which supports the fixed literal constraint messages used here without requiring an EL implementation in the external Tomcat runtime. The service checks that the category exists and that the SKU is unused; the database's unique constraint remains the final duplicate-SKU guard. `ApiExceptionHandler` responds with an `errors` object keyed by field for validation failures (`400`) and business errors such as a duplicate SKU (`409`). The frontend maps each error to its associated form control and refreshes the product list after a successful `201` response, following the client-side REST equivalent of Post-Redirect-Get.

### Local test on Windows

Run `mvn test-compile`, then run `.\run-local.ps1` from PowerShell to build and deploy to the configured Tomcat 9 installation. Start Tomcat if it is not already running and open http://localhost:8080/stockpilot-rest5/. Expand **New product**, select a seeded category, and create a valid product; verify it appears in the products list. Try a blank name, a negative price, an invalid lowercase SKU, and a seeded duplicate SKU to see field-level errors. The API can also be exercised with a JSON `POST` to `http://localhost:8080/stockpilot-rest5/api/products` containing `sku`, `name`, `categoryId`, `reorderLevel`, and `unitPrice`.

## Milestone 3 - Stock Movements & Filtering

### Files touched

- Updated `InventoryController`, `InventoryService`, and `InventoryRepository` to support product filters (`categoryId`, `lowStockOnly`), movement-type filtering, product-specific movement history, and movement creation.
- Added `CreateStockMovementRequest` with `javax.validation` constraints for type, quantity, and optional note.
- Updated `WebConfig` with Spring transaction management. The service wraps each stock update and movement insert in one transaction; the repository uses a conditional OUT update to reject insufficient stock without allowing a negative balance.
- Updated `index.html`, `app.js`, and `styles.css` with product filters, clickable product rows, movement history, and the IN/OUT/ADJUST form. Added this milestone's notes here.

### Request binding, validation, and rendering

Product filters are sent as query parameters to `GET ./api/products`; movement type is sent to `GET ./api/movements`, and product history is read from `GET ./api/products/{id}/movements`. The movement form sends JSON to `POST ./api/products/{id}/movements`. Spring binds it to `CreateStockMovementRequest`, and `@Valid` checks the movement type, positive quantity, and note length before the service runs. The transactional service updates stock and inserts its movement record together. IN adds the submitted quantity, OUT subtracts it only when enough stock is available, and ADJUST sets the on-hand balance to the submitted quantity. Field errors are returned as JSON and displayed beside the corresponding control; after success, the product list, activity list, and selected product history refresh.

### Local test on Windows

Run `mvn test-compile`, then run `.\run-local.ps1` from PowerShell, start Tomcat if needed, and open http://localhost:8080/stockpilot-rest5/. Filter products by a seeded category and enable **Low stock only** to verify the list changes. Select a product name to inspect its history; try IN, OUT, and ADJUST movements and verify the on-hand value and history update. Submit an OUT quantity greater than available stock to confirm a field-level quantity error and unchanged stock. In Movements, choose IN, OUT, or ADJUST to filter the activity list. API equivalents include `GET /api/products?categoryId=1&lowStockOnly=true`, `GET /api/movements?movementType=OUT`, and `POST /api/products/2/movements` with a JSON body containing `movementType`, `quantity`, and optional `note`.

## Milestone 4 - Full Product CRUD & Business Rules

### Files touched

- Added `UpdateProductRequest` and `UpdateCategoryRequest` with `javax.validation` constraints for editable domain fields.
- Updated `InventoryController` with product/category `PUT` and `DELETE` endpoints. Updated `InventoryService` with ID checks, duplicate SKU/category-name checks, category existence validation, and the category-in-use deletion rule. Updated `InventoryRepository` with the matching JDBC updates, deletes, and existence checks.
- Updated `index.html`, `app.js`, and `styles.css` with edit dialogs, table actions, confirmation prompts, and API error display. The existing conditional OUT update still rejects a movement that would create a negative balance.
- Appended these Milestone 4 study notes.

### Request binding, validation, and rendering

Edit forms send JSON with `PUT /api/products/{id}` or `PUT /api/categories/{id}`. Spring binds each payload to its update request record and applies `@Valid` constraints before the service checks resource existence, category references, and uniqueness. Deletes use `DELETE` endpoints after a browser confirmation prompt. The service refuses category deletion when products still reference it and returns a conflict payload; the database foreign key is a final guard against concurrent assignment changes. Successful edits/deletes refresh the corresponding tables and selected product detail, while field errors are placed next to their controls. Product deletion removes associated movement history through the existing `ON DELETE CASCADE` constraint. OUT movement updates remain conditional on sufficient stock.

### Local test on Windows

Run `mvn test-compile`, run `.\run-local.ps1` from PowerShell, start Tomcat if needed, and open http://localhost:8080/stockpilot-rest5/. Edit a product and category, then try duplicate SKU/category names and invalid field values. Confirm the prompts before deleting a product or category. Attempt to delete Electronics or Office Supplies while seeded products remain assigned and verify the conflict message; remove or reassign those products first to verify category deletion succeeds. Attempt an OUT movement larger than on-hand quantity and verify it is rejected without changing stock. REST equivalents include `PUT /api/products/{id}`, `DELETE /api/products/{id}`, `PUT /api/categories/{id}`, and `DELETE /api/categories/{id}`.

## Milestone 5 - Session Authentication and Roles

### Files touched

- Added `LoginRequest` and `AuthController` for validated sign-in, session inspection, and sign-out using the specified demo accounts. The authenticated username and role are stored in `HttpSession` with a 30-minute inactivity timeout; an existing session is invalidated before a successful login creates a new one.
- Added `ApiAuthorizationInterceptor` and registered it in `WebConfig`. It requires an authenticated session for API routes except login/session/logout and health, permits reads to MANAGER and CLERK, permits movement creation to both roles, and restricts other writes to MANAGER. Unknown roles fail closed.
- Updated `index.html`, `app.js`, and `styles.css` with the sign-in dialog, account/role display, sign-out action, expired-session prompt, and manager-only controls. Server-side checks remain authoritative even when controls are hidden.
- Appended these Milestone 5 study notes.

### Request binding, validation, and rendering

The sign-in form sends username/password JSON to `POST ./api/auth/login`. Spring/Jackson binds the body to `LoginRequest`, and `@Valid` reports missing values through the shared field-error response. Valid demo credentials create a server session, and the session cookie is sent automatically by same-origin `fetch` requests. The browser checks `GET ./api/auth/session` on startup, shows the authenticated role, and opens sign-in again if a protected request returns 401. The interceptor checks the server-side session and request method/path: both roles can read, both can create stock movements, and only MANAGER can create/edit/delete products or edit/delete categories. `POST ./api/auth/logout` invalidates the session.

### Local test on Windows

Run `mvn test-compile`, run `.\run-local.ps1` from PowerShell, start Tomcat if needed, and open http://localhost:8080/stockpilot-rest5/. Sign in as `manager` / `manager123` and verify product/category create, edit, and delete controls are available. Sign out, then sign in as `clerk` / `clerk123`; verify reads and stock movement recording work while product/category write controls are hidden. Attempt `POST /api/products`, `PUT /api/products/{id}`, or `DELETE /api/categories/{id}` as clerk and verify the API responds `403`; verify an unauthenticated API read receives `401`, and a movement POST by clerk remains allowed. Sign out and confirm protected API reads require signing in again.
