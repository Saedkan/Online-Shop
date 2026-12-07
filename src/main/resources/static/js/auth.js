(() => {
  // Session state kept strictly in JS memory (never localStorage/sessionStorage)
  let accessToken = null;
  let currentUser = null; // { username, role, authorities, expiresIn }
  let activeRoute = "home";
  let catalog = [];
  let activeCategory = "All";
  let catalogQuery = "";
  let cartOrder = null;
  let orders = [];
  let orderStatusFilter = "ALL";
  let orderQuery = "";
  let selectedOrderId = null;
  let adminUsers = [];
  let editingHomeProductId = null;
  let editingAdminProductId = null;

  const STAGES = ["CATALOG", "CART", "PAID", "SHIPPED", "DELIVERED"];

  // DOM References
  const navButtons = Array.from(document.querySelectorAll(".nav-link"));
  const navAdmin = document.getElementById("nav-admin");
  const topbarCta = document.getElementById("btn-topbar-cta");
  const toastBanner = document.getElementById("toast-banner");
  const toastText = document.getElementById("toast-text");

  const views = {
    home: document.getElementById("view-home"),
    panel: document.getElementById("view-panel"),
    profile: document.getElementById("view-profile"),
    admin: document.getElementById("view-admin"),
  };

  // Home / Catalog elements
  const categoryTabs = document.getElementById("category-tabs");
  const catalogSearch = document.getElementById("catalog-search");
  const catalogCountLabel = document.getElementById("catalog-count-label");
  const catalogGrid = document.getElementById("catalog-grid");
  const catalogEmpty = document.getElementById("catalog-empty");
  const btnToggleAddProduct = document.getElementById("btn-toggle-add-product");
  const homeAddProductForm = document.getElementById("home-add-product-form");

  // Panel elements
  const panelRoleSubtitle = document.getElementById("panel-role-subtitle");
  const panelGuestNotice = document.getElementById("panel-guest-notice");
  const panelWorkspace = document.getElementById("panel-workspace");
  const orderStatusTabs = document.getElementById("order-status-tabs");
  const orderSearch = document.getElementById("order-search");
  const ordersEmpty = document.getElementById("orders-empty");
  const ordersEmptyText = document.getElementById("orders-empty-text");
  const orderList = document.getElementById("order-list");
  const detailEmpty = document.getElementById("detail-empty");
  const detailBody = document.getElementById("detail-body");
  const detailKey = document.getElementById("detail-key");
  const detailTitle = document.getElementById("detail-title");
  const detailStatusLabel = document.getElementById("detail-status-label");
  const detailStepper = document.getElementById("detail-stepper");
  const detailOwner = document.getElementById("detail-owner");
  const detailTotal = document.getElementById("detail-total");
  const detailShippedBy = document.getElementById("detail-shipped-by");
  const detailDeliveredBy = document.getElementById("detail-delivered-by");
  const detailAddress = document.getElementById("detail-address");
  const detailItemsList = document.getElementById("detail-items-list");
  const editOrderForm = document.getElementById("edit-order-form");
  const editTitle = document.getElementById("edit-title");
  const editAddress = document.getElementById("edit-address");
  const editDescription = document.getElementById("edit-description");
  const btnSaveOrder = document.getElementById("btn-save-order");
  const btnDeleteOrder = document.getElementById("btn-delete-order");
  const roleActionHint = document.getElementById("role-action-hint");
  const btnPayOrder = document.getElementById("btn-pay-order");
  const btnShipOrder = document.getElementById("btn-ship-order");
  const btnDeliverOrder = document.getElementById("btn-deliver-order");

  // Profile / Auth elements
  const authGuestLayout = document.getElementById("auth-guest-layout");
  const bootstrapCard = document.getElementById("bootstrap-manager-card");
  const profileSignedIn = document.getElementById("profile-signed-in");
  const profileUsername = document.getElementById("profile-username");
  const profileRole = document.getElementById("profile-role");
  const profilePermissions = document.getElementById("profile-permissions");
  const profileOrderCount = document.getElementById("profile-order-count");
  const profileTtl = document.getElementById("profile-ttl");

  // Admin elements
  const adminUsersTbody = document.getElementById("admin-users-tbody");
  const adminUserCount = document.getElementById("admin-user-count");
  const adminProductsTbody = document.getElementById("admin-products-tbody");
  const adminProductCount = document.getElementById("admin-product-count");
  const adminProductForm = document.getElementById("admin-product-form");
  const adminProdFormTitle = document.getElementById("admin-prod-form-title");
  const adminProdSubmit = document.getElementById("admin-prod-submit");
  const btnAdminCancelEdit = document.getElementById("btn-admin-cancel-edit");

  // Home product form controls
  const homeProdFormTitle = document.getElementById("home-prod-form-title");
  const homeProdSubmit = document.getElementById("home-prod-submit");

  // Cart Drawer elements
  const cartBackdrop = document.getElementById("cart-backdrop");
  const cartDrawer = document.getElementById("cart-drawer");
  const cartEmptyState = document.getElementById("cart-empty-state");
  const cartFilledState = document.getElementById("cart-filled-state");
  const cartFooter = document.getElementById("cart-footer");
  const cartOrderKey = document.getElementById("cart-order-key");
  const cartItemsList = document.getElementById("cart-items-list");
  const cartAddressInput = document.getElementById("cart-address-input");
  const cartNoteInput = document.getElementById("cart-note-input");
  const cartSubtotal = document.getElementById("cart-subtotal");

  function formatMoney(amount) {
    return new Intl.NumberFormat("en-US", {
      style: "currency",
      currency: "USD",
    }).format(Number(amount || 0));
  }

  function showToast(message, tone = "success") {
    toastBanner.classList.remove("hidden", "toast-error", "toast-success");
    toastBanner.classList.add(tone === "error" ? "toast-error" : "toast-success");
    toastText.textContent = message;
  }

  function hideToast() {
    toastBanner.classList.add("hidden");
  }

  function formatError(status, body) {
    if (body && typeof body === "object" && body.message) {
      return `${body.code || `HTTP ${status}`}: ${body.message}`;
    }
    return `Request failed (HTTP ${status})`;
  }

  async function api(path, options = {}) {
    const headers = Object.assign(
      { "Content-Type": "application/json", "X-Correlation-Id": crypto.randomUUID() },
      options.headers || {}
    );
    if (accessToken) {
      headers.Authorization = `Bearer ${accessToken}`;
    }
    const response = await fetch(path, Object.assign({}, options, { headers }));
    let body = null;
    const raw = await response.text();
    if (raw) {
      try {
        body = JSON.parse(raw);
      } catch {
        body = raw;
      }
    }
    return { response, body };
  }

  function isSafeImageSrc(url) {
    if (!url || typeof url !== "string") return false;
    if (url.startsWith("/src/assets/images/")) return true;
    try {
      const parsed = new URL(url);
      return parsed.protocol === "https:" || parsed.protocol === "http:";
    } catch {
      return false;
    }
  }

  function buildSvgFallback(label) {
    const wrapper = document.createElement("div");
    wrapper.className = "media-fallback";
    const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
    svg.setAttribute("width", "40");
    svg.setAttribute("height", "40");
    svg.setAttribute("viewBox", "0 0 24 24");
    svg.setAttribute("fill", "none");
    svg.setAttribute("stroke", "currentColor");
    svg.setAttribute("stroke-width", "1.5");
    const rect = document.createElementNS("http://www.w3.org/2000/svg", "rect");
    rect.setAttribute("x", "3");
    rect.setAttribute("y", "5");
    rect.setAttribute("width", "18");
    rect.setAttribute("height", "14");
    rect.setAttribute("rx", "2");
    const line = document.createElementNS("http://www.w3.org/2000/svg", "path");
    line.setAttribute("d", "M7 10h10M7 14h6");
    svg.append(rect, line);
    const caption = document.createElement("span");
    caption.textContent = label;
    wrapper.append(svg, caption);
    return wrapper;
  }

  function navigate(route) {
    if (route === "admin" && (!currentUser || currentUser.role !== "MANAGER")) {
      route = "home";
    }
    activeRoute = route;
    for (const [key, section] of Object.entries(views)) {
      section.classList.toggle("hidden", key !== route);
    }
    for (const btn of navButtons) {
      btn.classList.toggle("active", btn.dataset.route === route);
    }
    if (route === "panel" && currentUser) {
      loadOrders();
    }
    if (route === "admin" && currentUser?.role === "MANAGER") {
      loadAdminUsers();
    }
  }

  function openCartDrawer() {
    cartBackdrop.classList.remove("hidden");
    cartDrawer.classList.remove("hidden");
    renderCartDrawer();
  }

  function closeCartDrawer() {
    cartBackdrop.classList.add("hidden");
    cartDrawer.classList.add("hidden");
  }

  function updateHeaderAndRoleVisibility() {
    const isManager = currentUser?.role === "MANAGER";
    const isUser = currentUser?.role === "USER";

    navAdmin.classList.toggle("hidden", !isManager);
    btnToggleAddProduct.classList.toggle("hidden", !isManager);
    if (!isManager) {
      homeAddProductForm.classList.add("hidden");
    }

    if (!currentUser) {
      topbarCta.textContent = "Sign In";
    } else if (isUser) {
      const count = cartOrder
        ? cartOrder.items.reduce((sum, item) => sum + item.quantity, 0)
        : 0;
      topbarCta.textContent = `Cart (${count})`;
    } else {
      topbarCta.textContent = "Log Out";
    }
  }

  // Catalog rendering
  function renderCategoryTabs() {
    const categories = ["All", ...new Set(catalog.map((p) => p.category))];
    if (!categories.includes(activeCategory)) {
      activeCategory = "All";
    }
    categoryTabs.replaceChildren();
    for (const cat of categories) {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = `seg-btn${cat === activeCategory ? " active" : ""}`;
      btn.textContent = cat;
      btn.addEventListener("click", () => {
        activeCategory = cat;
        renderCategoryTabs();
        renderCatalogGrid();
      });
      categoryTabs.append(btn);
    }
  }

  function renderCatalogGrid() {
    const query = catalogQuery.trim().toLowerCase();
    const filtered = catalog.filter((item) => {
      const catMatch = activeCategory === "All" || item.category === activeCategory;
      const textMatch =
        !query ||
        item.name.toLowerCase().includes(query) ||
        item.sku.toLowerCase().includes(query) ||
        item.description.toLowerCase().includes(query);
      return catMatch && textMatch;
    });

    catalogCountLabel.textContent = `Showing ${filtered.length} of ${catalog.length} products`;
    catalogGrid.replaceChildren();
    catalogEmpty.classList.toggle("hidden", filtered.length > 0);

    for (const product of filtered) {
      const card = document.createElement("article");
      card.className = "product-card";

      const media = document.createElement("div");
      media.className = "product-media";
      if (isSafeImageSrc(product.imageUrl)) {
        const img = document.createElement("img");
        img.src = product.imageUrl;
        img.alt = product.name;
        img.referrerPolicy = "no-referrer";
        img.addEventListener("error", () => {
          media.replaceChildren(buildSvgFallback(product.category));
        });
        media.append(img);
      } else {
        media.append(buildSvgFallback(product.category));
      }

      const body = document.createElement("div");
      body.className = "product-body";

      const meta = document.createElement("div");
      meta.className = "product-meta";
      const catSpan = document.createElement("span");
      catSpan.textContent = product.category;
      const sep = document.createElement("span");
      sep.textContent = "·";
      const skuSpan = document.createElement("span");
      skuSpan.className = "tabular-num";
      skuSpan.textContent = product.sku;
      meta.append(catSpan, sep, skuSpan);

      const title = document.createElement("h3");
      title.className = "product-name";
      title.textContent = product.name;

      const desc = document.createElement("p");
      desc.className = "product-desc";
      desc.textContent = product.description;

      const foot = document.createElement("div");
      foot.className = "product-foot";

      const price = document.createElement("span");
      price.className = "product-price tabular-num";
      price.textContent = formatMoney(product.price);

      const actionBtn = document.createElement("button");
      actionBtn.type = "button";
      if (!currentUser) {
        actionBtn.className = "btn-secondary";
        actionBtn.textContent = product.inStock ? "Sign in to Buy" : "Out of Stock";
        actionBtn.disabled = !product.inStock;
        if (product.inStock) {
          actionBtn.addEventListener("click", () => navigate("profile"));
        }
      } else if (currentUser.role === "USER") {
        actionBtn.className = product.inStock ? "btn-primary" : "btn-secondary";
        actionBtn.textContent = product.inStock ? "Add to Cart" : "Out of Stock";
        actionBtn.disabled = !product.inStock;
        if (product.inStock) {
          actionBtn.addEventListener("click", () => handleAddToCart(product));
        }
      } else if (currentUser.role === "MANAGER") {
        actionBtn.className = "btn-secondary";
        actionBtn.textContent = "Edit Product";
        actionBtn.addEventListener("click", () => startEditHomeProduct(product));
      } else {
        actionBtn.className = "btn-secondary";
        actionBtn.textContent = product.inStock ? "In Stock" : "Out of Stock";
        actionBtn.disabled = true;
      }

      foot.append(price, actionBtn);
      body.append(meta, title, desc, foot);
      card.append(media, body);
      catalogGrid.append(card);
    }
  }

  async function loadCatalog() {
    const { response, body } = await api("/api/v1/catalog");
    if (!response.ok) {
      showToast(formatError(response.status, body), "error");
      return;
    }
    catalog = Array.isArray(body) ? body : [];
    renderCategoryTabs();
    renderCatalogGrid();
    renderAdminCatalogTable();
  }

  // Cart Drawer
  async function loadCart() {
    if (!currentUser || currentUser.role !== "USER") {
      cartOrder = null;
      updateHeaderAndRoleVisibility();
      return;
    }
    const { response, body } = await api("/api/v1/cart");
    if (response.ok) {
      cartOrder = body?.cart || null;
      updateHeaderAndRoleVisibility();
      renderCartDrawer();
    }
  }

  function renderCartDrawer() {
    const hasItems = Boolean(cartOrder && cartOrder.items && cartOrder.items.length > 0);
    cartEmptyState.classList.toggle("hidden", hasItems);
    cartFilledState.classList.toggle("hidden", !hasItems);
    cartFooter.classList.toggle("hidden", !hasItems);

    if (!hasItems) {
      return;
    }

    cartOrderKey.textContent = `Order ${cartOrder.businessKey} · Status: ${cartOrder.status}`;
    cartAddressInput.value = cartOrder.deliveryAddress || "";
    cartNoteInput.value = cartOrder.description || "";
    cartSubtotal.textContent = formatMoney(cartOrder.totalAmount);

    cartItemsList.replaceChildren();
    for (const item of cartOrder.items) {
      const li = document.createElement("li");
      li.className = "cart-item-row";

      const top = document.createElement("div");
      top.className = "cart-item-top";
      const name = document.createElement("span");
      name.textContent = item.name;
      const lineTotal = document.createElement("span");
      lineTotal.className = "tabular-num";
      lineTotal.textContent = formatMoney(item.unitPrice * item.quantity);
      top.append(name, lineTotal);

      const controls = document.createElement("div");
      controls.className = "cart-item-controls";

      const unitMeta = document.createElement("span");
      unitMeta.className = "muted-meta tabular-num";
      unitMeta.textContent = `${formatMoney(item.unitPrice)} each`;

      const stepper = document.createElement("div");
      stepper.className = "qty-stepper";

      const decBtn = document.createElement("button");
      decBtn.type = "button";
      decBtn.className = "qty-btn";
      decBtn.textContent = "−";
      decBtn.addEventListener("click", () =>
        handleUpdateCartQty(item.productId, item.quantity - 1)
      );

      const qtyVal = document.createElement("span");
      qtyVal.className = "tabular-num";
      qtyVal.textContent = String(item.quantity);

      const incBtn = document.createElement("button");
      incBtn.type = "button";
      incBtn.className = "qty-btn";
      incBtn.textContent = "+";
      incBtn.addEventListener("click", () =>
        handleUpdateCartQty(item.productId, item.quantity + 1)
      );

      stepper.append(decBtn, qtyVal, incBtn);
      controls.append(unitMeta, stepper);
      li.append(top, controls);
      cartItemsList.append(li);
    }
  }

  async function handleAddToCart(product) {
    const { response, body } = await api("/api/v1/cart/items", {
      method: "POST",
      body: JSON.stringify({ productId: product.id, quantity: 1 }),
    });
    if (!response.ok) {
      showToast(formatError(response.status, body), "error");
      return;
    }
    cartOrder = body;
    updateHeaderAndRoleVisibility();
    showToast(`Added ${product.name} to cart (${cartOrder.businessKey}).`, "success");
    openCartDrawer();
    if (activeRoute === "panel") {
      await loadOrders();
    }
  }

  async function handleUpdateCartQty(productId, quantity) {
    const { response, body } = await api(`/api/v1/cart/items/${productId}`, {
      method: "PATCH",
      body: JSON.stringify({ quantity }),
    });
    if (!response.ok) {
      showToast(formatError(response.status, body), "error");
      return;
    }
    cartOrder = body?.cart || null;
    updateHeaderAndRoleVisibility();
    renderCartDrawer();
  }

  async function handlePayCartFromDrawer() {
    if (!cartOrder) return;
    const deliveryAddress = cartAddressInput.value.trim();
    if (!deliveryAddress) {
      showToast("Please enter a delivery address before paying.", "error");
      cartAddressInput.focus();
      return;
    }
    const note = cartNoteInput.value.trim() || cartOrder.description;
    if (note !== cartOrder.description || deliveryAddress !== (cartOrder.deliveryAddress || "")) {
      await api(`/api/v1/orders/${cartOrder.id}`, {
        method: "PUT",
        body: JSON.stringify({
          title: cartOrder.title,
          description: note,
          deliveryAddress,
        }),
      });
    }
    const { response, body } = await api(`/api/v1/orders/${cartOrder.id}/pay`, {
      method: "POST",
      body: JSON.stringify({ deliveryAddress }),
    });
    if (!response.ok) {
      showToast(formatError(response.status, body), "error");
      return;
    }
    const paidKey = body.businessKey;
    cartOrder = null;
    updateHeaderAndRoleVisibility();
    closeCartDrawer();
    selectedOrderId = body.id;
    showToast(`Order ${paidKey} paid and submitted to Clerk review.`, "success");
    navigate("panel");
  }

  // Order Panel
  async function loadOrders() {
    if (!currentUser) {
      orders = [];
      renderPanel();
      return;
    }
    const { response, body } = await api("/api/v1/orders");
    if (!response.ok) {
      showToast(formatError(response.status, body), "error");
      if (response.status === 401) {
        setLoggedOut();
      }
      return;
    }
    orders = Array.isArray(body) ? body : [];
    profileOrderCount.textContent = String(orders.length);
    if (selectedOrderId && !orders.some((o) => o.id === selectedOrderId)) {
      selectedOrderId = null;
    }
    if (!selectedOrderId && orders.length > 0) {
      selectedOrderId = orders[0].id;
    }
    renderPanel();
  }

  function renderPanel() {
    const signedIn = Boolean(currentUser);
    panelGuestNotice.classList.toggle("hidden", signedIn);
    panelWorkspace.classList.toggle("hidden", !signedIn);

    if (!signedIn) {
      panelRoleSubtitle.textContent = "Sign in to view and manage orders.";
      return;
    }

    if (currentUser.role === "USER") {
      panelRoleSubtitle.textContent =
        "Your personal orders. Edit or pay CART orders; Clerks and Managers fulfill subsequent steps.";
    } else if (currentUser.role === "CLERK") {
      panelRoleSubtitle.textContent =
        "All store orders. Review PAID orders and confirm shipment (PAID → SHIPPED).";
    } else {
      panelRoleSubtitle.textContent =
        "All store orders. Oversee logistics and complete delivery (SHIPPED → DELIVERED).";
    }

    const q = orderQuery.trim().toLowerCase();
    const filtered = orders.filter((order) => {
      const statusOk =
        orderStatusFilter === "ALL" || order.status === orderStatusFilter;
      const textOk =
        !q ||
        order.businessKey.toLowerCase().includes(q) ||
        order.title.toLowerCase().includes(q) ||
        order.ownerUsername.toLowerCase().includes(q);
      return statusOk && textOk;
    });

    ordersEmpty.classList.toggle("hidden", filtered.length > 0);
    if (filtered.length === 0) {
      ordersEmptyText.textContent =
        currentUser.role === "USER"
          ? "You have no orders matching this filter. Add products from the catalog to start one."
          : "No store orders match this filter.";
    }

    orderList.replaceChildren();
    for (const order of filtered) {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = `order-row-btn${order.id === selectedOrderId ? " selected" : ""}`;

      const top = document.createElement("div");
      top.className = "order-row-top";
      const keySpan = document.createElement("span");
      keySpan.className = "mono-id";
      keySpan.textContent = order.businessKey;
      const statusSpan = document.createElement("span");
      statusSpan.className = `status-label status-${order.status}`;
      statusSpan.textContent = order.status;
      top.append(keySpan, statusSpan);

      const titleSpan = document.createElement("span");
      titleSpan.className = "order-row-title";
      titleSpan.textContent = order.title;

      const meta = document.createElement("div");
      meta.className = "order-row-meta";
      const ownerSpan = document.createElement("span");
      ownerSpan.textContent = `Customer: ${order.ownerUsername}`;
      const sep = document.createElement("span");
      sep.textContent = "·";
      const totalSpan = document.createElement("span");
      totalSpan.className = "tabular-num";
      totalSpan.textContent = formatMoney(order.totalAmount);
      meta.append(ownerSpan, sep, totalSpan);

      btn.append(top, titleSpan, meta);
      btn.addEventListener("click", () => {
        selectedOrderId = order.id;
        renderPanel();
      });
      orderList.append(btn);
    }

    renderOrderDetail();
  }

  function renderOrderDetail() {
    const order = orders.find((o) => o.id === selectedOrderId) || null;
    detailEmpty.classList.toggle("hidden", Boolean(order));
    detailBody.classList.toggle("hidden", !order);
    if (!order) {
      return;
    }

    detailKey.textContent = order.businessKey;
    detailTitle.textContent = order.title;
    detailStatusLabel.textContent = order.status;
    detailStatusLabel.className = `status-label status-${order.status}`;

    // Lifecycle stepper
    detailStepper.replaceChildren();
    const activeIdx = STAGES.indexOf(order.status);
    STAGES.forEach((stage, idx) => {
      const node = document.createElement("div");
      let cls = "step-node";
      if (idx < activeIdx) cls += " done";
      if (idx === activeIdx) cls += " current";
      node.className = cls;

      const bar = document.createElement("div");
      bar.className = "step-bar";
      const label = document.createElement("span");
      label.textContent = stage;
      node.append(bar, label);
      detailStepper.append(node);
    });

    detailOwner.textContent = order.ownerUsername;
    detailTotal.textContent = formatMoney(order.totalAmount);
    detailShippedBy.textContent = order.shippedBy || "—";
    detailDeliveredBy.textContent = order.deliveredBy || "—";
    detailAddress.textContent = order.deliveryAddress || "Not provided yet";

    detailItemsList.replaceChildren();
    if (order.items && order.items.length > 0) {
      for (const item of order.items) {
        const li = document.createElement("li");
        const left = document.createElement("span");
        left.textContent = `${item.name} × ${item.quantity}`;
        const right = document.createElement("span");
        right.className = "tabular-num";
        right.textContent = formatMoney(item.unitPrice * item.quantity);
        li.append(left, right);
        detailItemsList.append(li);
      }
    } else {
      const li = document.createElement("li");
      li.textContent = "Custom order (no catalog line items)";
      detailItemsList.append(li);
    }

    const isUserOwnerCart =
      currentUser?.role === "USER" &&
      order.ownerUsername === currentUser.username &&
      order.status === "CART";

    editTitle.value = order.title;
    editAddress.value = order.deliveryAddress || "";
    editDescription.value = order.description || "";
    editTitle.disabled = !isUserOwnerCart;
    editAddress.disabled = !isUserOwnerCart;
    editDescription.disabled = !isUserOwnerCart;
    btnSaveOrder.disabled = !isUserOwnerCart;
    btnDeleteOrder.disabled = !isUserOwnerCart;
    editOrderForm.classList.toggle("hidden", currentUser?.role !== "USER");

    btnPayOrder.classList.add("hidden");
    btnShipOrder.classList.add("hidden");
    btnDeliverOrder.classList.add("hidden");

    if (currentUser?.role === "USER") {
      if (order.status === "CART") {
        btnPayOrder.classList.remove("hidden");
        roleActionHint.textContent =
          "Customer action: Pay this cart order to submit it for Clerk verification (CART → PAID).";
      } else if (order.status === "PAID") {
        roleActionHint.textContent =
          "Payment confirmed. Waiting for a Clerk to verify and ship this order.";
      } else if (order.status === "SHIPPED") {
        roleActionHint.textContent =
          "Order has been shipped by a Clerk. Waiting for Manager delivery confirmation.";
      } else {
        roleActionHint.textContent = "Order has been delivered.";
      }
    } else if (currentUser?.role === "CLERK") {
      if (order.status === "PAID") {
        btnShipOrder.classList.remove("hidden");
        roleActionHint.textContent =
          "Clerk action: Verify order details and confirm shipment (PAID → SHIPPED).";
      } else if (order.status === "CART") {
        roleActionHint.textContent =
          "Customer has not paid for this cart yet. Clerks process PAID orders.";
      } else if (order.status === "SHIPPED") {
        roleActionHint.textContent =
          "Confirmed and shipped. Awaiting Manager delivery completion.";
      } else {
        roleActionHint.textContent = "Order is delivered.";
      }
    } else if (currentUser?.role === "MANAGER") {
      if (order.status === "SHIPPED") {
        btnDeliverOrder.classList.remove("hidden");
        roleActionHint.textContent =
          "Manager action: Confirm final delivery to customer (SHIPPED → DELIVERED).";
      } else if (order.status === "PAID") {
        roleActionHint.textContent =
          "Awaiting Clerk shipment confirmation (PAID → SHIPPED) before Manager delivery.";
      } else if (order.status === "CART") {
        roleActionHint.textContent = "Open customer cart (unpaid).";
      } else {
        roleActionHint.textContent = "Order lifecycle completed (DELIVERED).";
      }
    }
  }

  // Profile & Auth
  async function checkBootstrapStatus() {
    const { response, body } = await api("/api/v1/auth/bootstrap-status");
    if (response.ok) {
      bootstrapCard.classList.toggle("hidden", !body?.needsInitialManager);
    }
  }

  function renderProfileView() {
    const signedIn = Boolean(currentUser);
    authGuestLayout.classList.toggle("hidden", signedIn);
    profileSignedIn.classList.toggle("hidden", !signedIn);
    if (!signedIn) {
      checkBootstrapStatus();
      return;
    }
    profileUsername.textContent = currentUser.username;
    profileRole.textContent = currentUser.role;
    profileTtl.textContent = `${currentUser.expiresIn || 900}s`;
    profileOrderCount.textContent = String(orders.length);

    if (currentUser.role === "USER") {
      profilePermissions.textContent = "Browse Catalog, Manage Cart, Pay Orders (CATALOG → CART → PAID)";
    } else if (currentUser.role === "CLERK") {
      profilePermissions.textContent = "Inspect Store Orders, Confirm Shipment (PAID → SHIPPED)";
    } else {
      profilePermissions.textContent =
        "Complete Delivery (SHIPPED → DELIVERED), Manage Catalog, Provision Staff";
    }
  }

  function setLoggedOut() {
    accessToken = null;
    currentUser = null;
    cartOrder = null;
    orders = [];
    selectedOrderId = null;
    adminUsers = [];
    closeCartDrawer();
    updateHeaderAndRoleVisibility();
    renderCatalogGrid();
    renderPanel();
    renderProfileView();
    if (activeRoute === "admin") {
      navigate("home");
    }
  }

  async function refreshSession(expiresIn) {
    const { response, body } = await api("/api/me");
    if (!response.ok) {
      showToast(formatError(response.status, body), "error");
      setLoggedOut();
      return;
    }
    const role = (body.roles && body.roles[0]) || "USER";
    currentUser = {
      username: body.username,
      role,
      authorities: body.authorities || [],
      expiresIn,
    };
    updateHeaderAndRoleVisibility();
    renderCatalogGrid();
    renderProfileView();
    await loadCart();
    await loadOrders();
    showToast(`Signed in as ${currentUser.username} (${currentUser.role}).`, "success");
    navigate(role === "USER" ? "home" : "panel");
  }

  // Admin Panel
  function renderAdminCatalogTable() {
    if (!adminProductsTbody) return;
    adminProductCount.textContent = `${catalog.length} products`;
    adminProductsTbody.replaceChildren();
    for (const product of catalog) {
      const tr = document.createElement("tr");
      const tdSku = document.createElement("td");
      tdSku.className = "mono-id";
      tdSku.textContent = product.sku;

      const tdName = document.createElement("td");
      tdName.textContent = product.name;

      const tdPrice = document.createElement("td");
      tdPrice.className = "tabular-num";
      tdPrice.textContent = formatMoney(product.price);

      const tdStock = document.createElement("td");
      tdStock.textContent = product.inStock ? "In Stock" : "Out of Stock";

      const tdAct = document.createElement("td");
      const editBtn = document.createElement("button");
      editBtn.type = "button";
      editBtn.className = "btn-secondary btn-compact";
      editBtn.textContent = "Edit";
      editBtn.addEventListener("click", () => startEditAdminProduct(product));
      tdAct.append(editBtn);

      tr.append(tdSku, tdName, tdPrice, tdStock, tdAct);
      adminProductsTbody.append(tr);
    }
  }

  function startEditHomeProduct(product) {
    editingHomeProductId = product.id;
    homeProdFormTitle.textContent = `Edit Product: ${product.sku}`;
    homeProdSubmit.textContent = "Save Product Changes";
    document.getElementById("home-prod-sku").value = product.sku;
    document.getElementById("home-prod-name").value = product.name;
    document.getElementById("home-prod-category").value = product.category;
    document.getElementById("home-prod-price").value = String(product.price);
    document.getElementById("home-prod-image").value = product.imageUrl || "";
    document.getElementById("home-prod-desc").value = product.description;
    document.getElementById("home-prod-instock").checked = Boolean(product.inStock);
    homeAddProductForm.classList.remove("hidden");
    homeAddProductForm.scrollIntoView({ behavior: "smooth", block: "nearest" });
  }

  function resetHomeProductForm() {
    editingHomeProductId = null;
    homeProdFormTitle.textContent = "Add New Catalog Product";
    homeProdSubmit.textContent = "Publish to Catalog";
    homeAddProductForm.reset();
    document.getElementById("home-prod-instock").checked = true;
  }

  function startEditAdminProduct(product) {
    editingAdminProductId = product.id;
    adminProdFormTitle.textContent = `Edit Product: ${product.sku}`;
    adminProdSubmit.textContent = "Save Product Changes";
    btnAdminCancelEdit.classList.remove("hidden");
    document.getElementById("admin-prod-sku").value = product.sku;
    document.getElementById("admin-prod-category").value = product.category;
    document.getElementById("admin-prod-name").value = product.name;
    document.getElementById("admin-prod-price").value = String(product.price);
    document.getElementById("admin-prod-image").value = product.imageUrl || "";
    document.getElementById("admin-prod-desc").value = product.description;
    document.getElementById("admin-prod-instock").checked = Boolean(product.inStock);
    adminProductForm.scrollIntoView({ behavior: "smooth", block: "nearest" });
  }

  function resetAdminProductForm() {
    editingAdminProductId = null;
    adminProdFormTitle.textContent = "Add Catalog Product";
    adminProdSubmit.textContent = "Add Product";
    btnAdminCancelEdit.classList.add("hidden");
    adminProductForm.reset();
    document.getElementById("admin-prod-instock").checked = true;
  }

  async function loadAdminUsers() {
    const { response, body } = await api("/api/v1/admin/users");
    if (!response.ok) {
      showToast(formatError(response.status, body), "error");
      return;
    }
    adminUsers = Array.isArray(body) ? body : [];
    adminUserCount.textContent = `${adminUsers.length} accounts`;
    adminUsersTbody.replaceChildren();
    for (const user of adminUsers) {
      const tr = document.createElement("tr");
      const tdName = document.createElement("td");
      tdName.textContent = user.username;
      const tdRole = document.createElement("td");
      tdRole.className = "mono-id";
      tdRole.textContent = (user.roles || []).join(", ");
      const tdStatus = document.createElement("td");
      tdStatus.textContent = user.enabled ? "Active" : "Disabled";
      const tdCreated = document.createElement("td");
      tdCreated.className = "tabular-num";
      tdCreated.textContent = user.createdAt ? user.createdAt.slice(0, 10) : "—";
      tr.append(tdName, tdRole, tdStatus, tdCreated);
      adminUsersTbody.append(tr);
    }
    renderAdminCatalogTable();
  }

  async function saveCatalogProduct(fields, productId) {
    const isEdit = Boolean(productId);
    const url = isEdit ? `/api/v1/catalog/${productId}` : "/api/v1/catalog";
    const method = isEdit ? "PUT" : "POST";
    const { response, body } = await api(url, {
      method,
      body: JSON.stringify(fields),
    });
    if (!response.ok) {
      showToast(formatError(response.status, body), "error");
      return false;
    }
    await loadCatalog();
    showToast(
      isEdit
        ? `Updated ${body.name} in catalog.`
        : `Added ${body.name} to the marketplace catalog.`,
      "success"
    );
    return true;
  }

  // Event Wiring
  navButtons.forEach((btn) => {
    btn.addEventListener("click", () => navigate(btn.dataset.route));
  });

  document.getElementById("nav-brand").addEventListener("click", (e) => {
    e.preventDefault();
    navigate("home");
  });

  document.getElementById("btn-hero-panel").addEventListener("click", () => navigate("panel"));
  document.getElementById("btn-panel-signin").addEventListener("click", () => navigate("profile"));
  document.getElementById("btn-orders-go-catalog").addEventListener("click", () => navigate("home"));
  document.getElementById("btn-toast-close").addEventListener("click", hideToast);

  topbarCta.addEventListener("click", () => {
    if (!currentUser) {
      navigate("profile");
    } else if (currentUser.role === "USER") {
      openCartDrawer();
    } else {
      setLoggedOut();
      showToast("Signed out.", "success");
    }
  });

  document.getElementById("btn-close-cart").addEventListener("click", closeCartDrawer);
  cartBackdrop.addEventListener("click", closeCartDrawer);
  document.getElementById("btn-cart-pay").addEventListener("click", handlePayCartFromDrawer);

  catalogSearch.addEventListener("input", () => {
    catalogQuery = catalogSearch.value;
    renderCatalogGrid();
  });

  document.getElementById("btn-reset-catalog-filter").addEventListener("click", () => {
    activeCategory = "All";
    catalogQuery = "";
    catalogSearch.value = "";
    renderCategoryTabs();
    renderCatalogGrid();
  });

  btnToggleAddProduct.addEventListener("click", () => {
    if (homeAddProductForm.classList.contains("hidden")) {
      resetHomeProductForm();
      homeAddProductForm.classList.remove("hidden");
    } else {
      resetHomeProductForm();
      homeAddProductForm.classList.add("hidden");
    }
  });

  document.getElementById("btn-cancel-add-product").addEventListener("click", () => {
    resetHomeProductForm();
    homeAddProductForm.classList.add("hidden");
  });

  btnAdminCancelEdit.addEventListener("click", () => {
    resetAdminProductForm();
  });

  homeAddProductForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    const ok = await saveCatalogProduct(
      {
        sku: document.getElementById("home-prod-sku").value.trim(),
        name: document.getElementById("home-prod-name").value.trim(),
        category: document.getElementById("home-prod-category").value.trim(),
        price: Number(document.getElementById("home-prod-price").value),
        imageUrl: document.getElementById("home-prod-image").value.trim(),
        description: document.getElementById("home-prod-desc").value.trim(),
        inStock: document.getElementById("home-prod-instock").checked,
      },
      editingHomeProductId
    );
    if (ok) {
      resetHomeProductForm();
      homeAddProductForm.classList.add("hidden");
    }
  });

  adminProductForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    const ok = await saveCatalogProduct(
      {
        sku: document.getElementById("admin-prod-sku").value.trim(),
        name: document.getElementById("admin-prod-name").value.trim(),
        category: document.getElementById("admin-prod-category").value.trim(),
        price: Number(document.getElementById("admin-prod-price").value),
        imageUrl: document.getElementById("admin-prod-image").value.trim(),
        description: document.getElementById("admin-prod-desc").value.trim(),
        inStock: document.getElementById("admin-prod-instock").checked,
      },
      editingAdminProductId
    );
    if (ok) {
      resetAdminProductForm();
    }
  });

  // Order status tabs & search
  orderStatusTabs.addEventListener("click", (e) => {
    const target = e.target;
    if (!(target instanceof HTMLButtonElement) || !target.dataset.status) return;
    orderStatusFilter = target.dataset.status;
    Array.from(orderStatusTabs.querySelectorAll(".seg-btn")).forEach((b) =>
      b.classList.toggle("active", b.dataset.status === orderStatusFilter)
    );
    renderPanel();
  });

  orderSearch.addEventListener("input", () => {
    orderQuery = orderSearch.value;
    renderPanel();
  });

  // Order actions in Panel
  editOrderForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!selectedOrderId) return;
    const { response, body } = await api(`/api/v1/orders/${selectedOrderId}`, {
      method: "PUT",
      body: JSON.stringify({
        title: editTitle.value.trim(),
        deliveryAddress: editAddress.value.trim(),
        description: editDescription.value.trim(),
      }),
    });
    if (!response.ok) {
      showToast(formatError(response.status, body), "error");
      return;
    }
    await loadCart();
    await loadOrders();
    showToast(`Saved changes to ${body.businessKey}.`, "success");
  });

  btnDeleteOrder.addEventListener("click", async () => {
    if (!selectedOrderId) return;
    const { response, body } = await api(`/api/v1/orders/${selectedOrderId}`, {
      method: "DELETE",
    });
    if (!response.ok) {
      showToast(formatError(response.status, body), "error");
      return;
    }
    selectedOrderId = null;
    await loadCart();
    await loadOrders();
    showToast("Cart order deleted.", "success");
  });

  btnPayOrder.addEventListener("click", async () => {
    if (!selectedOrderId) return;
    const deliveryAddress = editAddress.value.trim();
    if (!deliveryAddress) {
      showToast("Please enter a delivery address before paying.", "error");
      editAddress.focus();
      return;
    }
    const { response, body } = await api(`/api/v1/orders/${selectedOrderId}/pay`, {
      method: "POST",
      body: JSON.stringify({ deliveryAddress }),
    });
    if (!response.ok) {
      showToast(formatError(response.status, body), "error");
      return;
    }
    await loadCart();
    await loadOrders();
    showToast(`Order ${body.businessKey} is now PAID.`, "success");
  });

  btnShipOrder.addEventListener("click", async () => {
    if (!selectedOrderId) return;
    const { response, body } = await api(`/api/v1/orders/${selectedOrderId}/ship`, {
      method: "POST",
    });
    if (!response.ok) {
      showToast(formatError(response.status, body), "error");
      return;
    }
    await loadOrders();
    showToast(`Order ${body.businessKey} confirmed and SHIPPED.`, "success");
  });

  btnDeliverOrder.addEventListener("click", async () => {
    if (!selectedOrderId) return;
    const { response, body } = await api(`/api/v1/orders/${selectedOrderId}/deliver`, {
      method: "POST",
    });
    if (!response.ok) {
      showToast(formatError(response.status, body), "error");
      return;
    }
    await loadOrders();
    showToast(`Order ${body.businessKey} marked DELIVERED.`, "success");
  });

  // Auth forms
  document.getElementById("login-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const username = document.getElementById("login-username").value.trim();
    const password = document.getElementById("login-password").value;
    const { response, body } = await api("/api/v1/auth/login", {
      method: "POST",
      body: JSON.stringify({ username, password }),
    });
    if (!response.ok) {
      accessToken = null;
      showToast(formatError(response.status, body), "error");
      return;
    }
    document.getElementById("login-password").value = "";
    accessToken = body.accessToken;
    await refreshSession(body.expiresIn);
  });

  document.getElementById("register-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const username = document.getElementById("reg-username").value.trim();
    const password = document.getElementById("reg-password").value;
    const { response, body } = await api("/api/v1/auth/register", {
      method: "POST",
      body: JSON.stringify({ username, password }),
    });
    if (!response.ok) {
      showToast(formatError(response.status, body), "error");
      return;
    }
    document.getElementById("reg-password").value = "";
    document.getElementById("login-username").value = username;
    showToast(`Account ${body.username} created as USER. Sign in to shop.`, "success");
  });

  document.getElementById("bootstrap-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const username = document.getElementById("boot-username").value.trim();
    const password = document.getElementById("boot-password").value;
    const { response, body } = await api("/api/v1/auth/bootstrap-manager", {
      method: "POST",
      body: JSON.stringify({ username, password }),
    });
    if (!response.ok) {
      showToast(formatError(response.status, body), "error");
      await checkBootstrapStatus();
      return;
    }
    document.getElementById("boot-password").value = "";
    document.getElementById("login-username").value = username;
    await checkBootstrapStatus();
    showToast(`Initial Manager "${body.username}" created. Sign in now.`, "success");
  });

  document.getElementById("btn-logout").addEventListener("click", () => {
    setLoggedOut();
    showToast("Signed out.", "success");
  });

  // Admin: Add Staff Account
  document.getElementById("admin-user-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const username = document.getElementById("staff-username").value.trim();
    const password = document.getElementById("staff-password").value;
    const role = document.getElementById("staff-role").value;
    const { response, body } = await api("/api/v1/admin/users", {
      method: "POST",
      body: JSON.stringify({ username, password, role }),
    });
    if (!response.ok) {
      showToast(formatError(response.status, body), "error");
      return;
    }
    e.target.reset();
    await loadAdminUsers();
    showToast(`Created ${role} account "${body.username}".`, "success");
  });

  // Initial load
  updateHeaderAndRoleVisibility();
  renderProfileView();
  loadCatalog();
})();
