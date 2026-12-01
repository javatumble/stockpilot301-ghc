# StockPilot - Cross-Stack Full-Stack Learning Specification

## 1. Purpose
Build the same **Inventory Management ("StockPilot")** across several distinct architectures.
Goal: compare server-side MVC, decoupled REST + Vanilla JS, and modern SPA + Spring Boot patterns using one identical domain.

## 2. Domain Data Model
### Entity 1: `Category` (table `categories`)
- `id`: Long (PK, auto-increment)
- `name`: String (Required; unique; 2-60 characters)
- `description`: String (Optional; max 200 characters)

### Entity 2: `Product` (table `products`)
- `id`: Long (PK, auto-increment)
- `categoryId`: Long (Required; FK -> `Category.id`)
- `sku`: String (Required; unique; 3-20 characters; pattern `^[A-Z0-9-]+$`; uppercase letters, digits, dashes)
- `name`: String (Required; 3-100 characters)
- `quantityOnHand`: Integer (Required; min value 0; default `0`; never negative)
- `reorderLevel`: Integer (Required; min value 0; default `5`; low-stock when quantityOnHand <= reorderLevel)
- `unitPrice`: Decimal (Required; min value 0)
- `active`: Boolean (Optional; default `True`)

### Entity 3: `StockMovement` (table `stock_movements`)
- `id`: Long (PK, auto-increment)
- `productId`: Long (Required; FK -> `Product.id`)
- `movementType`: Enum (Required; one of `IN`, `OUT`, `ADJUST`)
- `quantity`: Integer (Required; min value 1)
- `note`: String (Optional; max 200 characters)
- `createdAt`: DateTime (auto-set on creation)

## 3. Incremental Build Milestones
### Milestone 1: Health Check, Layout & Read-Only Seed Data
- Load `schema.sql` and `data.sql` on startup into H2.
- Render a navigation bar (`Products` | `Categories` | `Movements`) and a product table with a low-stock indicator.

### Milestone 2: Create & Validate a Product (Form Handling)
- Add a "New Product" form (`sku`, `name`, `categoryId`, `reorderLevel`, `unitPrice`).
- Reject duplicate `sku`, negative price, or blank name with field-level errors.
- Redirect or refresh the list upon success (Post-Redirect-Get).

### Milestone 3: Stock Movements & Filtering (Master-Detail + Query Params)
- Open a product to see its movement history.
- Filter products by category and a "low stock only" toggle; filter movements by `movementType`.
- Record a stock IN / OUT / ADJUST that updates `quantityOnHand`.

### Milestone 4: Full Product CRUD & Business Rules
- Edit products and categories; delete with a confirmation prompt.
- Reject an OUT movement that would make `quantityOnHand` negative.
- Prevent deleting a Category that still has products.

### Milestone 5: Simple Session / Token Authentication
- Use the demo users listed in the Demo Authentication section.
- `manager` can do everything; `clerk` can record movements but cannot delete or change prices.

## 4. Demo Authentication
| Username | Password | Role | Permissions |
| :--- | :--- | :--- | :--- |
| `manager` | `manager123` | MANAGER | read, create, edit, delete |
| `clerk` | `clerk123` | CLERK | read, record stock movements |
