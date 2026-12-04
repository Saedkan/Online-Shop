(() => {
  let accessToken = null;
  let manager = false;
  let orders = [];
  let selectedId = null;

  const loginPanel = document.getElementById("login-panel");
  const registerPanel = document.getElementById("register-panel");
  const sessionPanel = document.getElementById("session-panel");
  const resultPanel = document.getElementById("result-panel");
  const resultBody = document.getElementById("result-body");
  const sessionSummary = document.getElementById("session-summary");
  const orderList = document.getElementById("order-list");
  const emptyOrders = document.getElementById("empty-orders");
  const detailEmpty = document.getElementById("detail-empty");
  const detailBody = document.getElementById("detail-body");
  const detailMeta = document.getElementById("detail-meta");
  const roleHint = document.getElementById("role-hint");
  const editTitle = document.getElementById("edit-title");
  const editDescription = document.getElementById("edit-description");
  const saveButton = document.getElementById("btn-save");
  const deleteButton = document.getElementById("btn-delete");
  const payButton = document.getElementById("btn-pay");
  const rememberedKey = "online-shop-order-ids";

  function readIds() {
    try {
      const parsed = JSON.parse(localStorage.getItem(rememberedKey) || "[]");
      return Array.isArray(parsed) ? parsed : [];
    } catch {
      return [];
    }
  }

  function writeIds(ids) {
    localStorage.setItem(rememberedKey, JSON.stringify(ids));
  }

  function remember(id) {
    writeIds([id, ...readIds().filter((stored) => stored !== id)]);
  }

  function forget(id) {
    writeIds(readIds().filter((stored) => stored !== id));
  }

  function correlationId() {
    return crypto.randomUUID();
  }

  function showResult(text, tone) {
    resultPanel.classList.remove("hidden", "error", "warn");
    if (tone) {
      resultPanel.classList.add(tone);
    }
    resultBody.textContent = text;
  }

  function formatError(status, body) {
    if (body && typeof body === "object" && body.code) {
      return [
        `HTTP ${status}`,
        `code: ${body.code}`,
        `message: ${body.message}`,
        `correlationId: ${body.correlationId}`
      ].join("\n");
    }
    return `HTTP ${status}\n${typeof body === "string" ? body : JSON.stringify(body, null, 2)}`;
  }

  async function api(path, options = {}) {
    const headers = Object.assign(
      { "Content-Type": "application/json", "X-Correlation-Id": correlationId() },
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

  function selectedOrder() {
    return orders.find((order) => order.id === selectedId) || null;
  }

  function renderList() {
    orderList.replaceChildren();
    emptyOrders.classList.toggle("hidden", orders.length > 0);
    for (const order of orders) {
      const item = document.createElement("li");
      const button = document.createElement("button");
      button.type = "button";
      if (order.id === selectedId) {
        button.classList.add("selected");
      }
      const key = document.createElement("span");
      key.className = "order-key";
      key.textContent = order.businessKey;
      const title = document.createElement("span");
      title.className = "order-title";
      title.textContent = order.title;
      const status = document.createElement("span");
      status.className = "status";
      status.textContent = order.status;
      button.append(key, title, status);
      button.addEventListener("click", () => selectOrder(order.id));
      item.append(button);
      orderList.append(item);
    }
  }

  function renderDetail() {
    const order = selectedOrder();
    const cart = order && order.status === "CART";
    detailEmpty.classList.toggle("hidden", Boolean(order));
    detailBody.classList.toggle("hidden", !order);
    if (!order) {
      return;
    }
    detailMeta.textContent =
      `number: ${order.businessKey}\n` +
      `status: ${order.status}`;
    editTitle.value = order.title;
    editDescription.value = order.description || "";
    editTitle.disabled = !cart;
    editDescription.disabled = !cart;
    saveButton.disabled = !cart;
    deleteButton.disabled = !cart;
    payButton.disabled = !cart || !manager;
    if (!manager) {
      roleHint.textContent = "CLERK can edit and delete a CART order. Pay stays with MANAGER.";
    } else if (!cart) {
      roleHint.textContent = "This order is already past CART. Edit, delete, and pay are closed.";
    } else {
      roleHint.textContent = "MANAGER can pay this CART order. That moves it to PAID.";
    }
  }

  function selectOrder(id) {
    selectedId = id;
    renderList();
    renderDetail();
  }

  async function loadOrders() {
    const ids = readIds();
    const loaded = [];
    for (const id of ids) {
      const { response, body } = await api(`/api/v1/orders/${id}`);
      if (response.status === 404) {
        continue;
      }
      if (!response.ok) {
        showResult(formatError(response.status, body), "error");
        if (response.status === 401) {
          setLoggedOut();
        }
        return;
      }
      loaded.push(body);
    }
    writeIds(loaded.map((order) => order.id));
    orders = loaded;
    if (selectedId && !orders.some((order) => order.id === selectedId)) {
      selectedId = null;
    }
    renderList();
    renderDetail();
  }

  function setLoggedOut() {
    accessToken = null;
    manager = false;
    orders = [];
    selectedId = null;
    loginPanel.classList.remove("hidden");
    registerPanel.classList.add("hidden");
    sessionPanel.classList.add("hidden");
    document.getElementById("password").value = "";
    renderList();
    renderDetail();
  }

  async function refreshSession(expiresIn) {
    const { response, body } = await api("/api/me");
    if (!response.ok) {
      showResult(formatError(response.status, body), "error");
      setLoggedOut();
      return;
    }
    const authorities = body.authorities || [];
    manager = authorities.includes("ROLE_MANAGER");
    const role = manager ? "MANAGER" : "CLERK";
    sessionSummary.textContent = `${body.username} · ${role} · token ${expiresIn}s`;
    loginPanel.classList.add("hidden");
    registerPanel.classList.add("hidden");
    sessionPanel.classList.remove("hidden");
    await loadOrders();
  }

  document.getElementById("btn-show-register").addEventListener("click", () => {
    loginPanel.classList.add("hidden");
    registerPanel.classList.remove("hidden");
  });

  document.getElementById("btn-show-login").addEventListener("click", () => {
    registerPanel.classList.add("hidden");
    loginPanel.classList.remove("hidden");
  });

  document.getElementById("register-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const username = document.getElementById("reg-username").value.trim();
    const password = document.getElementById("reg-password").value;
    const role = document.getElementById("reg-role").value;

    const { response, body } = await api("/api/v1/auth/register", {
      method: "POST",
      body: JSON.stringify({ username, password, role })
    });

    if (!response.ok) {
      showResult(formatError(response.status, body), "error");
      return;
    }

    document.getElementById("reg-password").value = "";
    document.getElementById("username").value = username;
    registerPanel.classList.add("hidden");
    loginPanel.classList.remove("hidden");
    showResult(`Account stored as ${body.role}. Sign in with the password you chose.`, null);
  });

  document.getElementById("login-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const username = document.getElementById("username").value.trim();
    const password = document.getElementById("password").value;

    const { response, body } = await api("/api/v1/auth/login", {
      method: "POST",
      body: JSON.stringify({ username, password })
    });

    if (!response.ok) {
      accessToken = null;
      showResult(formatError(response.status, body), "error");
      return;
    }

    accessToken = body.accessToken;
    await refreshSession(body.expiresIn);
  });

  document.getElementById("create-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const businessKey = document.getElementById("new-key").value.trim();
    const title = document.getElementById("new-title").value.trim();
    const description = document.getElementById("new-description").value.trim();
    const { response, body } = await api("/api/v1/orders", {
      method: "POST",
      body: JSON.stringify({ businessKey, title, description })
    });
    if (!response.ok) {
      showResult(formatError(response.status, body), response.status === 401 ? "error" : "warn");
      return;
    }
    document.getElementById("new-key").value = "";
    document.getElementById("new-title").value = "";
    document.getElementById("new-description").value = "";
    remember(body.id);
    selectedId = body.id;
    await loadOrders();
    showResult(`Created ${body.businessKey} · ${body.status}`, null);
  });

  document.getElementById("edit-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const order = selectedOrder();
    if (!order) {
      return;
    }
    const { response, body } = await api(`/api/v1/orders/${order.id}`, {
      method: "PUT",
      body: JSON.stringify({
        title: editTitle.value.trim(),
        description: editDescription.value.trim()
      })
    });
    if (!response.ok) {
      showResult(formatError(response.status, body), "error");
      return;
    }
    await loadOrders();
    showResult(`Saved ${body.businessKey}`, null);
  });

  deleteButton.addEventListener("click", async () => {
    const order = selectedOrder();
    if (!order) {
      return;
    }
    const { response, body } = await api(`/api/v1/orders/${order.id}`, { method: "DELETE" });
    if (!response.ok) {
      showResult(formatError(response.status, body), "error");
      return;
    }
    forget(order.id);
    selectedId = null;
    await loadOrders();
    showResult(`Deleted ${order.businessKey}`, null);
  });

  payButton.addEventListener("click", async () => {
    const order = selectedOrder();
    if (!order) {
      return;
    }
    const { response, body } = await api(`/api/v1/orders/${order.id}/pay`, { method: "POST" });
    if (!response.ok) {
      showResult(formatError(response.status, body), "error");
      await loadOrders();
      return;
    }
    await loadOrders();
    showResult(`${order.businessKey} is now ${body.status}`, null);
  });

  document.getElementById("btn-logout").addEventListener("click", () => {
    setLoggedOut();
    showResult("Logged out.", "warn");
  });
})();
