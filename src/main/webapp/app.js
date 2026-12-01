const connectionStatus = document.querySelector("#connection-status");
const pageError = document.querySelector("#page-error");
let latestProducts = [];
let selectedProductId = null;
let latestCategories = [];
let editingProductId = null;
let editingCategoryId = null;
let activeSession = null;

async function fetchJson(path, options = {}) {
  const response = await fetch(`./api/${path}`, {
    headers: { Accept: "application/json" },
    ...options,
  });
  const body = response.status === 204 ? null : await response.json();
  if (!response.ok) {
    const error = new Error(`Request failed (${response.status})`);
    error.body = body;
    error.status = response.status;
    if (response.status === 401 && !path.startsWith("auth/")) requireSignIn();
    throw error;
  }
  return body;
}

function addCell(row, value, className = "") {
  const cell = document.createElement("td");
  cell.textContent = value ?? "—";
  if (className) cell.className = className;
  row.append(cell);
  return cell;
}

function showEmpty(table, columns, message) {
  const row = document.createElement("tr");
  const cell = document.createElement("td");
  cell.colSpan = columns;
  cell.className = "empty-state";
  cell.textContent = message;
  row.append(cell);
  table.replaceChildren(row);
}

function renderProducts(products) {
  latestProducts = products;
  const table = document.querySelector("#products-table");
  document.querySelector("#product-count").textContent = products.length;
  document.querySelector("#low-stock-count").textContent = products.filter(
    (product) => product.lowStock,
  ).length;
  document.querySelector("#products-result-count").textContent =
    `${products.length} items`;
  if (!products.length) return showEmpty(table, 7, "No products found.");

  const rows = products.map((product) => {
    const row = document.createElement("tr");
    const productCell = addCell(row, "", "product-name");
    const name = document.createElement("button");
    name.className = "product-link";
    name.type = "button";
    name.dataset.productId = product.id;
    name.textContent = product.name;
    name.setAttribute(
      "aria-label",
      `View movement history for ${product.name}`,
    );
    const sku = document.createElement("small");
    sku.textContent = product.active ? "Active" : "Inactive";
    productCell.replaceChildren(name, sku);
    addCell(row, product.sku, "sku");
    addCell(row, product.categoryName);
    const stockCell = addCell(
      row,
      `${product.quantityOnHand} / ${product.reorderLevel}`,
    );
    stockCell.classList.add("stock-value");
    if (product.lowStock) stockCell.classList.add("stock-low");
    addCell(
      row,
      new Intl.NumberFormat(undefined, {
        style: "currency",
        currency: "USD",
      }).format(product.unitPrice),
    );
    const statusCell = addCell(
      row,
      product.lowStock ? "Low stock" : "In stock",
      `status-pill ${product.lowStock ? "status-low" : "status-ok"}`,
    );
    statusCell.setAttribute(
      "aria-label",
      product.lowStock ? "Low stock" : "In stock",
    );
    const actions = document.createElement("td");
    actions.className = "row-actions-cell";
    actions.append(
      createActionButton("Edit", "edit-product", product.id, "manager-only"),
      createActionButton(
        "Delete",
        "delete-product",
        product.id,
        "danger-action manager-only",
      ),
    );
    row.append(actions);
    return row;
  });
  table.replaceChildren(...rows);
}

function renderCategories(categories) {
  latestCategories = categories;
  const table = document.querySelector("#categories-table");
  document.querySelector("#categories-result-count").textContent =
    `${categories.length} categories`;
  if (!categories.length) return showEmpty(table, 3, "No categories found.");
  populateCategoryOptions(categories);
  populateCategoryFilter(categories);
  table.replaceChildren(
    ...categories.map((category) => {
      const row = document.createElement("tr");
      addCell(row, category.name, "product-name");
      addCell(row, category.description || "—");
      const actions = document.createElement("td");
      actions.className = "row-actions-cell";
      actions.append(
        createActionButton(
          "Edit",
          "edit-category",
          category.id,
          "manager-only",
        ),
        createActionButton(
          "Delete",
          "delete-category",
          category.id,
          "danger-action manager-only",
        ),
      );
      row.append(actions);
      return row;
    }),
  );
}

function createActionButton(label, action, id, extraClass = "") {
  const button = document.createElement("button");
  button.type = "button";
  button.className = `table-action ${extraClass}`.trim();
  button.dataset.action = action;
  button.dataset.id = id;
  button.textContent = label;
  return button;
}

function showLoginDialog(message = "") {
  const dialog = document.querySelector("#auth-dialog");
  const form = document.querySelector("#login-form");
  form.querySelectorAll(".field-error").forEach((error) => {
    error.textContent = "";
  });
  form.querySelectorAll("[name]").forEach((input) => {
    input.removeAttribute("aria-invalid");
  });
  document.querySelector("#login-error-credentials").textContent = message;
  if (!dialog.open) dialog.showModal();
}

function requireSignIn() {
  activeSession = null;
  delete document.body.dataset.role;
  document.querySelector("#account-controls").hidden = true;
  showLoginDialog("Your session has expired. Sign in again to continue.");
}

async function establishSession(session) {
  activeSession = session;
  document.body.dataset.role = session.role;
  document.querySelector("#account-controls").hidden = false;
  document.querySelector("#role-label").textContent = session.role;
  document.querySelector("#account-name").textContent = session.username;
  document.querySelector("#auth-dialog").close();
  await loadInventory();
}

async function initializeSession() {
  try {
    const session = await fetchJson("auth/session");
    if (session.authenticated) await establishSession(session);
    else showLoginDialog();
  } catch (error) {
    showLoginDialog("Unable to verify your session. Please sign in again.");
  }
}

document
  .querySelector("#login-form")
  .addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const button = form.querySelector('button[type="submit"]');
    const username = form.elements.username.value.trim();
    const password = form.elements.password.value;
    document.querySelector("#login-error-credentials").textContent = "";
    button.disabled = true;
    try {
      const session = await fetchJson("auth/login", {
        method: "POST",
        headers: {
          Accept: "application/json",
          "Content-Type": "application/json",
        },
        body: JSON.stringify({ username, password }),
      });
      form.reset();
      await establishSession(session);
    } catch (error) {
      const errors = error.body?.errors || {};
      if (errors.username || errors.password) {
        Object.entries(errors).forEach(([field, message]) => {
          const input = form.elements[field];
          const fieldError = document.querySelector(`#login-error-${field}`);
          if (input && fieldError) {
            input.setAttribute("aria-invalid", "true");
            fieldError.textContent = message;
          }
        });
      } else {
        document.querySelector("#login-error-credentials").textContent =
          errors.credentials ||
          "Sign in failed. Check your username and password.";
      }
    } finally {
      button.disabled = false;
    }
  });

document.querySelector("#sign-out").addEventListener("click", async () => {
  try {
    await fetchJson("auth/logout", { method: "POST" });
  } finally {
    activeSession = null;
    delete document.body.dataset.role;
    document.querySelector("#account-controls").hidden = true;
    document.querySelector("#product-detail").hidden = true;
    selectedProductId = null;
    showLoginDialog();
  }
});

function showPageMessage(message) {
  pageError.textContent = message;
  pageError.hidden = false;
  pageError.scrollIntoView({ behavior: "smooth", block: "nearest" });
}

function clearPageMessage() {
  pageError.textContent = "";
  pageError.hidden = true;
}

function clearDialogErrors(form) {
  form.querySelectorAll(".field-error").forEach((element) => {
    element.textContent = "";
  });
  form.querySelectorAll("[name]").forEach((input) => {
    input.removeAttribute("aria-invalid");
  });
  const message = form.querySelector(".dialog-message");
  if (message) message.textContent = "";
}

function showDialogErrors(form, errors) {
  clearDialogErrors(form);
  Object.entries(errors).forEach(([field, message]) => {
    const input = form.querySelector(`[name="${field}"]`);
    const error = form.querySelector(
      `#${form.id === "product-edit-form" ? "edit-error" : "category-error"}-${field}`,
    );
    if (input && error) {
      input.setAttribute("aria-invalid", "true");
      error.textContent = message;
    }
  });
}

function openProductEditor(productId) {
  const product = latestProducts.find((item) => item.id === productId);
  if (!product) return;
  editingProductId = productId;
  const form = document.querySelector("#product-edit-form");
  clearDialogErrors(form);
  form.elements.sku.value = product.sku;
  form.elements.name.value = product.name;
  form.elements.categoryId.replaceChildren(
    ...[
      new Option("Select a category", ""),
      ...latestCategories.map(
        (category) => new Option(category.name, category.id),
      ),
    ],
  );
  form.elements.categoryId.value = product.categoryId;
  form.elements.reorderLevel.value = product.reorderLevel;
  form.elements.unitPrice.value = product.unitPrice;
  form.elements.active.value = String(product.active);
  document.querySelector("#product-edit-dialog").showModal();
}

function openCategoryEditor(categoryId) {
  const category = latestCategories.find((item) => item.id === categoryId);
  if (!category) return;
  editingCategoryId = categoryId;
  const form = document.querySelector("#category-edit-form");
  clearDialogErrors(form);
  form.elements.name.value = category.name;
  form.elements.description.value = category.description || "";
  document.querySelector("#category-edit-dialog").showModal();
}

async function handleTableAction(event) {
  const button = event.target.closest("[data-action]");
  if (!button) return;
  clearPageMessage();
  const id = Number(button.dataset.id);
  const { action } = button.dataset;
  if (action === "edit-product") return openProductEditor(id);
  if (action === "edit-category") return openCategoryEditor(id);

  const isProduct = action === "delete-product";
  const label = isProduct
    ? latestProducts.find((product) => product.id === id)?.name
    : latestCategories.find((category) => category.id === id)?.name;
  if (
    !window.confirm(
      `Delete ${isProduct ? "product" : "category"} “${label}”? This cannot be undone.`,
    )
  )
    return;

  try {
    await fetchJson(`${isProduct ? "products" : "categories"}/${id}`, {
      method: "DELETE",
    });
    if (isProduct && selectedProductId === id) {
      selectedProductId = null;
      document.querySelector("#product-detail").hidden = true;
    }
    await loadInventory();
  } catch (error) {
    if (error.status === 401) return;
    const fieldErrors = error.body?.errors;
    showPageMessage(
      fieldErrors?.categoryId ||
        fieldErrors?.productId ||
        `Unable to delete ${isProduct ? "product" : "category"}.`,
    );
  }
}

document.querySelector("#products-table").addEventListener("click", (event) => {
  if (event.target.closest("[data-action]")) return handleTableAction(event);
});
document
  .querySelector("#categories-table")
  .addEventListener("click", handleTableAction);

document.querySelectorAll("[data-close-dialog]").forEach((button) => {
  button.addEventListener("click", () => button.closest("dialog").close());
});

document
  .querySelector("#product-edit-form")
  .addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    clearDialogErrors(form);
    const product = {
      sku: form.elements.sku.value.trim(),
      name: form.elements.name.value.trim(),
      categoryId: form.elements.categoryId.value
        ? Number(form.elements.categoryId.value)
        : null,
      reorderLevel:
        form.elements.reorderLevel.value === ""
          ? null
          : Number(form.elements.reorderLevel.value),
      unitPrice:
        form.elements.unitPrice.value === ""
          ? null
          : Number(form.elements.unitPrice.value),
      active: form.elements.active.value === "true",
    };
    try {
      await fetchJson(`products/${editingProductId}`, {
        method: "PUT",
        headers: {
          Accept: "application/json",
          "Content-Type": "application/json",
        },
        body: JSON.stringify(product),
      });
      document.querySelector("#product-edit-dialog").close();
      await loadInventory();
      if (selectedProductId !== null)
        await loadProductDetail(selectedProductId);
    } catch (error) {
      if (error.body?.errors) showDialogErrors(form, error.body.errors);
      else
        document.querySelector("#product-edit-message").textContent =
          "Unable to save product changes.";
    }
  });

document
  .querySelector("#category-edit-form")
  .addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    clearDialogErrors(form);
    const category = {
      name: form.elements.name.value.trim(),
      description: form.elements.description.value.trim() || null,
    };
    try {
      await fetchJson(`categories/${editingCategoryId}`, {
        method: "PUT",
        headers: {
          Accept: "application/json",
          "Content-Type": "application/json",
        },
        body: JSON.stringify(category),
      });
      document.querySelector("#category-edit-dialog").close();
      await loadInventory();
    } catch (error) {
      if (error.body?.errors) showDialogErrors(form, error.body.errors);
      else
        document.querySelector("#category-edit-message").textContent =
          "Unable to save category changes.";
    }
  });

function populateCategoryFilter(categories) {
  const select = document.querySelector("#category-filter");
  const selectedValue = select.value;
  const options = [new Option("All categories", "")];
  categories.forEach((category) =>
    options.push(new Option(category.name, category.id)),
  );
  select.replaceChildren(...options);
  select.value = selectedValue;
}

function populateCategoryOptions(categories) {
  const select = document.querySelector("#product-category");
  const options = [new Option("Select a category", "")];
  categories.forEach((category) => {
    options.push(new Option(category.name, category.id));
  });
  select.replaceChildren(...options);
}

function clearProductErrors() {
  document.querySelectorAll(".field-error").forEach((element) => {
    element.textContent = "";
  });
  document.querySelectorAll("#create-product-form [name]").forEach((input) => {
    input.removeAttribute("aria-invalid");
  });
  document.querySelector("#form-message").textContent = "";
}

function showProductErrors(errors) {
  clearProductErrors();
  Object.entries(errors).forEach(([field, message]) => {
    const input = document.querySelector(
      `#create-product-form [name="${field}"]`,
    );
    const error = document.querySelector(`#error-${field}`);
    if (input && error) {
      input.setAttribute("aria-invalid", "true");
      error.textContent = message;
    }
  });
}

document
  .querySelector("#create-product-form")
  .addEventListener("submit", async (event) => {
    event.preventDefault();
    clearProductErrors();
    const form = event.currentTarget;
    const formData = new FormData(form);
    const product = {
      sku: String(formData.get("sku")).trim(),
      name: String(formData.get("name")).trim(),
      categoryId: formData.get("categoryId")
        ? Number(formData.get("categoryId"))
        : null,
      reorderLevel:
        formData.get("reorderLevel") === ""
          ? null
          : Number(formData.get("reorderLevel")),
      unitPrice:
        formData.get("unitPrice") === ""
          ? null
          : Number(formData.get("unitPrice")),
    };
    const submitButton = form.querySelector('button[type="submit"]');
    submitButton.disabled = true;
    try {
      await fetchJson("products", {
        method: "POST",
        headers: {
          Accept: "application/json",
          "Content-Type": "application/json",
        },
        body: JSON.stringify(product),
      });
      form.reset();
      document.querySelector("#product-reorder-level").value = "5";
      document.querySelector("#create-product-panel").open = false;
      await loadInventory();
    } catch (error) {
      if (error.body?.errors) {
        showProductErrors(error.body.errors);
      } else {
        document.querySelector("#form-message").textContent =
          "The product could not be created. Please try again.";
      }
    } finally {
      submitButton.disabled = false;
    }
  });

function renderMovements(movements) {
  const table = document.querySelector("#movements-table");
  document.querySelector("#movements-result-count").textContent =
    `${movements.length} entries`;
  if (!movements.length)
    return showEmpty(table, 5, "No stock movements found.");
  table.replaceChildren(
    ...movements.map((movement) => {
      const row = document.createElement("tr");
      const date = movement.createdAt
        ? new Date(movement.createdAt).toLocaleString()
        : "—";
      addCell(row, date);
      addCell(row, movement.productName, "product-name");
      addCell(
        row,
        movement.movementType,
        `movement-type movement-${movement.movementType.toLowerCase()}`,
      );
      addCell(row, movement.quantity);
      addCell(row, movement.note || "—");
      return row;
    }),
  );
}

function renderProductMovements(movements) {
  const table = document.querySelector("#product-movements-table");
  if (!movements.length)
    return showEmpty(table, 4, "No movements recorded for this product.");
  table.replaceChildren(
    ...movements.map((movement) => {
      const row = document.createElement("tr");
      const date = movement.createdAt
        ? new Date(movement.createdAt).toLocaleString()
        : "—";
      addCell(row, date);
      addCell(
        row,
        movement.movementType,
        `movement-type movement-${movement.movementType.toLowerCase()}`,
      );
      addCell(row, movement.quantity);
      addCell(row, movement.note || "—");
      return row;
    }),
  );
}

async function loadProductDetail(productId) {
  const product = latestProducts.find((item) => item.id === productId);
  if (!product) return;
  selectedProductId = productId;
  document.querySelector("#detail-title").textContent = product.name;
  document.querySelector("#detail-meta").textContent =
    `${product.sku} · ${product.categoryName} · ${product.quantityOnHand} on hand`;
  const detail = document.querySelector("#product-detail");
  detail.hidden = false;
  detail.scrollIntoView({ behavior: "smooth", block: "nearest" });
  const query = document.querySelector("#movement-filter").value;
  const params = new URLSearchParams();
  if (query) params.set("movementType", query);
  const suffix = params.size ? `?${params}` : "";
  try {
    renderProductMovements(
      await fetchJson(`products/${productId}/movements${suffix}`),
    );
  } catch (error) {
    showEmpty(
      document.querySelector("#product-movements-table"),
      4,
      "Movement history could not be loaded.",
    );
  }
}

function clearMovementErrors() {
  ["movementType", "quantity", "note"].forEach((field) => {
    document.querySelector(`#error-${field}`).textContent = "";
    document
      .querySelector(`#movement-form [name="${field}"]`)
      .removeAttribute("aria-invalid");
  });
  document.querySelector("#movement-message").textContent = "";
}

function showMovementErrors(errors) {
  clearMovementErrors();
  Object.entries(errors).forEach(([field, message]) => {
    const input = document.querySelector(`#movement-form [name="${field}"]`);
    const error = document.querySelector(`#error-${field}`);
    if (input && error) {
      input.setAttribute("aria-invalid", "true");
      error.textContent = message;
    }
  });
}

document.querySelector("#products-table").addEventListener("click", (event) => {
  const productButton = event.target.closest("[data-product-id]");
  if (productButton) loadProductDetail(Number(productButton.dataset.productId));
});

document.querySelector("#close-detail").addEventListener("click", () => {
  selectedProductId = null;
  document.querySelector("#product-detail").hidden = true;
});

document
  .querySelector("#movement-form")
  .addEventListener("submit", async (event) => {
    event.preventDefault();
    clearMovementErrors();
    if (selectedProductId === null) return;
    const form = event.currentTarget;
    const formData = new FormData(form);
    const movement = {
      movementType: formData.get("movementType"),
      quantity:
        formData.get("quantity") === ""
          ? null
          : Number(formData.get("quantity")),
      note: String(formData.get("note")).trim() || null,
    };
    const button = form.querySelector('button[type="submit"]');
    button.disabled = true;
    try {
      await fetchJson(`products/${selectedProductId}/movements`, {
        method: "POST",
        headers: {
          Accept: "application/json",
          "Content-Type": "application/json",
        },
        body: JSON.stringify(movement),
      });
      const productId = selectedProductId;
      form.reset();
      await loadInventory();
      await loadProductDetail(productId);
    } catch (error) {
      if (error.body?.errors) showMovementErrors(error.body.errors);
      else
        document.querySelector("#movement-message").textContent =
          "The movement could not be recorded. Please try again.";
    } finally {
      button.disabled = false;
    }
  });

async function loadInventory() {
  try {
    const health = await fetchJson("health");
    connectionStatus.innerHTML =
      '<span class="status-dot" aria-hidden="true"></span>Connected';
    connectionStatus.classList.add("is-connected");
    if (health.status !== "UP" || health.database !== "UP")
      throw new Error("Inventory database is unavailable.");
    const productParams = new URLSearchParams();
    const categoryId = document.querySelector("#category-filter").value;
    const lowStockOnly = document.querySelector("#low-stock-filter").checked;
    const movementType = document.querySelector("#movement-filter").value;
    if (categoryId) productParams.set("categoryId", categoryId);
    if (lowStockOnly) productParams.set("lowStockOnly", "true");
    const movementParams = new URLSearchParams();
    if (movementType) movementParams.set("movementType", movementType);
    const productSuffix = productParams.size ? `?${productParams}` : "";
    const movementSuffix = movementParams.size ? `?${movementParams}` : "";
    const [products, categories, movements] = await Promise.all([
      fetchJson(`products${productSuffix}`),
      fetchJson("categories"),
      fetchJson(`movements${movementSuffix}`),
    ]);
    renderProducts(products);
    renderCategories(categories);
    renderMovements(movements);
  } catch (error) {
    if (error.status === 401) return;
    connectionStatus.innerHTML =
      '<span class="status-dot" aria-hidden="true"></span>Connection issue';
    connectionStatus.classList.remove("is-connected");
    pageError.textContent = `Unable to load inventory. ${error.message}`;
    pageError.hidden = false;
    showEmpty(
      document.querySelector("#products-table"),
      7,
      "Inventory data could not be loaded.",
    );
    showEmpty(
      document.querySelector("#categories-table"),
      3,
      "Inventory data could not be loaded.",
    );
    showEmpty(
      document.querySelector("#movements-table"),
      5,
      "Inventory data could not be loaded.",
    );
  }
}

document
  .querySelector("#category-filter")
  .addEventListener("change", loadInventory);
document
  .querySelector("#low-stock-filter")
  .addEventListener("change", loadInventory);
document
  .querySelector("#movement-filter")
  .addEventListener("change", async () => {
    await loadInventory();
    if (selectedProductId !== null) await loadProductDetail(selectedProductId);
  });

document.querySelectorAll(".nav-link").forEach((button) => {
  button.addEventListener("click", () => {
    const viewName = button.dataset.view;
    document.querySelectorAll(".nav-link").forEach((link) => {
      const active = link === button;
      link.classList.toggle("is-active", active);
      if (active) link.setAttribute("aria-current", "page");
      else link.removeAttribute("aria-current");
    });
    document.querySelectorAll(".view").forEach((view) => {
      const active = view.id === `${viewName}-view`;
      view.hidden = !active;
      view.classList.toggle("is-visible", active);
    });
  });
});

initializeSession();
