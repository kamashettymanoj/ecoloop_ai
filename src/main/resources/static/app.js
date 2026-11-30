let jwtToken = localStorage.getItem("ecoloop_token") || "";
let currentUser = JSON.parse(localStorage.getItem("ecoloop_user") || "null");

function baseUrl() {
    return document.getElementById("apiBase").value.replace(/\/$/, "");
}

function updateAuthUI() {
    const statusEl = document.getElementById("userStatus");
    const logoutBtn = document.getElementById("btnLogout");
    if (currentUser && jwtToken) {
        statusEl.textContent = `Logged in as: ${currentUser.name} (${currentUser.role})`;
        logoutBtn.classList.remove("hidden");
    } else {
        statusEl.textContent = "Not logged in (Guest)";
        logoutBtn.classList.add("hidden");
    }
}

function showTab(tabId, btn) {
    document.querySelectorAll(".tab-panel").forEach(p => p.classList.remove("active"));
    document.querySelectorAll(".tab").forEach(t => t.classList.remove("active"));
    document.getElementById(tabId).classList.add("active");
    btn.classList.add("active");
}

function logWire(method, path, status, data) {
    const log = document.getElementById("wireLog");
    const entry = `[${new Date().toLocaleTimeString()}] ${method} ${path} -> HTTP ${status}\n${JSON.stringify(data, null, 2)}\n${"-".repeat(60)}\n`;
    log.textContent = entry + log.textContent;
}

async function apiFetch(path, options = {}) {
    const headers = options.headers || {};
    if (jwtToken) headers["Authorization"] = `Bearer ${jwtToken}`;
    if (!(options.body instanceof FormData) && !headers["Content-Type"]) {
        headers["Content-Type"] = "application/json";
    }
    const res = await fetch(baseUrl() + path, { ...options, headers });
    const text = await res.text();
    let data = null;
    try { data = text ? JSON.parse(text) : { status: res.status }; } catch { data = text; }
    logWire(options.method || "GET", path, res.status, data);
    if (!res.ok) {
        alert(`Error ${res.status}: ${data.message || JSON.stringify(data)}`);
        throw new Error(data.message || res.status);
    }
    return data;
}

// ---------- 1. AUTH ----------
async function quickLogin(email, password) {
    document.getElementById("loginEmail").value = email;
    document.getElementById("loginPassword").value = password;
    await login();
}

async function login() {
    const email = document.getElementById("loginEmail").value;
    const password = document.getElementById("loginPassword").value;
    const data = await apiFetch("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({ email, password })
    });
    jwtToken = data.token;
    currentUser = data;
    localStorage.setItem("ecoloop_token", jwtToken);
    localStorage.setItem("ecoloop_user", JSON.stringify(currentUser));
    updateAuthUI();
}

function logout() {
    jwtToken = "";
    currentUser = null;
    localStorage.removeItem("ecoloop_token");
    localStorage.removeItem("ecoloop_user");
    updateAuthUI();
}

async function registerUser() {
    const payload = {
        name: document.getElementById("regName").value,
        email: document.getElementById("regEmail").value,
        password: document.getElementById("regPassword").value,
        companyName: document.getElementById("regCompany").value,
        location: document.getElementById("regLocation").value,
        role: document.getElementById("regRole").value
    };
    const data = await apiFetch("/api/auth/register", {
        method: "POST",
        body: JSON.stringify(payload)
    });
    jwtToken = data.token;
    currentUser = data;
    localStorage.setItem("ecoloop_token", jwtToken);
    localStorage.setItem("ecoloop_user", JSON.stringify(currentUser));
    updateAuthUI();
}

async function loadProfile() {
    const data = await apiFetch("/api/users/me");
    document.getElementById("profileOutput").textContent = JSON.stringify(data, null, 2);
}

// ---------- 2. MARKETPLACE & AI ----------
async function loadCategories() {
    const cats = await apiFetch("/api/categories");
    document.getElementById("categoriesList").innerHTML = cats
        .map(c => `<span class="pill">#${c.id} ${c.name}</span>`).join("");
}

async function loadListings() {
    const q = encodeURIComponent(document.getElementById("searchQuery").value.trim());
    const page = await apiFetch(`/api/listings?query=${q}&size=20`);
    const grid = document.getElementById("listingsGrid");
    grid.innerHTML = page.content.map(l => `
    <div class="item-card">
      <strong>#${l.id} — ${l.materialName}</strong> <span class="pill">${l.categoryName || l.classifiedCategory || "General"}</span>
      <p>${l.description || ""}</p>
      <div>Qty: <b>${l.quantity} ${l.unit}</b> | Price: <b>₹${l.pricePerUnit}/${l.unit}</b></div>
      <div>Location: ${l.location || "N/A"} | Status: ${l.availability}</div>
      <div class="row">
        <button class="btn btn-buyer" onclick="inquireListing(${l.id})">Ask Seller</button>
        <button class="btn btn-primary" onclick="prefillBuy(${l.id}, ${l.pricePerUnit})">Buy This</button>
      </div>
    </div>
  `).join("");
}

async function inquireListing(listingId) {
    const message = prompt("Enter your question for the seller:");
    if (!message) return;
    await apiFetch(`/api/inquiries/listing/${listingId}`, {
        method: "POST",
        body: JSON.stringify({ message })
    });
    alert("Inquiry sent! Seller has been notified.");
}

function prefillBuy(id, price) {
    document.getElementById("txListingId").value = id;
    document.getElementById("txPrice").value = price;
    showTab("tab-deals", document.querySelectorAll(".tab")[4]);
}

async function aiClassify() {
    const data = await apiFetch("/api/ai/classify", {
        method: "POST",
        body: JSON.stringify({
            materialName: document.getElementById("aiClassName").value,
            description: document.getElementById("aiClassDesc").value
        })
    });
    document.getElementById("aiClassOut").textContent = JSON.stringify(data, null, 2);
}

async function aiSearch() {
    const data = await apiFetch("/api/ai/search", {
        method: "POST",
        body: JSON.stringify({ query: document.getElementById("aiSearchQuery").value, limit: 10 })
    });
    document.getElementById("aiSearchOut").textContent = JSON.stringify(data, null, 2);
}

async function aiAlternatives() {
    const data = await apiFetch("/api/ai/alternatives", {
        method: "POST",
        body: JSON.stringify({ material: document.getElementById("aiAltMaterial").value })
    });
    document.getElementById("aiAltOut").textContent = JSON.stringify(data, null, 2);
}

// ---------- 3. SELLER STUDIO ----------
async function createListing() {
    const listingPayload = {
        materialName: document.getElementById("listMatName").value,
        categoryId: Number(document.getElementById("listCatId").value) || null,
        description: document.getElementById("listDesc").value,
        quantity: Number(document.getElementById("listQty").value),
        unit: document.getElementById("listUnit").value,
        quality: document.getElementById("listQuality").value,
        pricePerUnit: Number(document.getElementById("listPrice").value),
        currency: "INR",
        location: document.getElementById("listLoc").value,
        latitude: Number(document.getElementById("listLat").value),
        longitude: Number(document.getElementById("listLon").value)
    };
    const fd = new FormData();
    fd.append("listing", new Blob([JSON.stringify(listingPayload)], { type: "application/json" }));
    const files = document.getElementById("listImages").files;
    for (const f of files) fd.append("images", f);

    await apiFetch("/api/listings", { method: "POST", body: fd });
    alert("Listing published! AI classified it & checked buyer requests.");
    loadMyListings();
}

async function loadMyListings() {
    const page = await apiFetch("/api/listings/mine");
    document.getElementById("sellerContent").innerHTML = page.content.map(l => `
    <div class="item-card">
      <b>#${l.id} ${l.materialName}</b> (${l.quantity} ${l.unit} @ ₹${l.pricePerUnit})
      <div>AI Tag: ${l.classifiedMaterial || "None"} (${l.classificationMethod})</div>
      <button class="btn btn-danger" onclick="deleteListing(${l.id})">Delete</button>
    </div>
  `).join("");
}

async function deleteListing(id) {
    await apiFetch(`/api/listings/${id}`, { method: "DELETE" });
    loadMyListings();
}

async function loadSellerInquiries() {
    const list = await apiFetch("/api/inquiries/seller");
    document.getElementById("sellerContent").innerHTML = list.map(i => `
    <div class="item-card">
      <b>Inquiry #${i.id} on ${i.listingTitle}</b> from ${i.buyerName}
      <p>Q: ${i.message}</p>
      <p>Reply: ${i.sellerReply || "<i>No reply yet</i>"}</p>
      <button class="btn btn-seller" onclick="replyInquiry(${i.id})">Reply</button>
    </div>
  `).join("");
}

async function replyInquiry(id) {
    const reply = prompt("Enter your reply to buyer:");
    if (!reply) return;
    await apiFetch(`/api/inquiries/${id}/reply`, {
        method: "POST",
        body: JSON.stringify({ reply })
    });
    loadSellerInquiries();
}

// ---------- 4. BUYER PROCUREMENT & MATCHES ----------
async function createProcurementRequest() {
    const payload = {
        materialName: document.getElementById("reqMatName").value,
        categoryId: Number(document.getElementById("reqCatId").value) || null,
        quantity: Number(document.getElementById("reqQty").value),
        unit: document.getElementById("reqUnit").value,
        maxPricePerUnit: Number(document.getElementById("reqMaxPrice").value),
        maxDistanceKm: Number(document.getElementById("reqMaxDist").value),
        frequency: "ONE_TIME",
        location: document.getElementById("reqLoc").value,
        latitude: Number(document.getElementById("reqLat").value),
        longitude: Number(document.getElementById("reqLon").value)
    };
    await apiFetch("/api/procurement-requests", {
        method: "POST",
        body: JSON.stringify(payload)
    });
    alert("Procurement Request created! Autonomous Agent ran automatically.");
    loadMatches();
}

async function loadMyRequests() {
    const page = await apiFetch("/api/procurement-requests");
    document.getElementById("buyerMatchesArea").innerHTML = page.content.map(r => `
    <div class="item-card">
      <b>Request #${r.id}: ${r.materialName}</b> (${r.quantity} ${r.unit}, max ₹${r.maxPricePerUnit})
      <div>Status: ${r.status} | Matches Found: <b>${r.matchCount}</b></div>
    </div>
  `).join("");
}

async function loadMatches() {
    const matches = await apiFetch("/api/matches");
    document.getElementById("buyerMatchesArea").innerHTML = matches.map(m => `
    <div class="item-card">
      <b>Match #${m.id} — Score: ${m.matchScore}%</b> (${m.status})
      <div>Listing: #${m.listing.id} ${m.listing.materialName} @ ₹${m.listing.pricePerUnit}/${m.listing.unit}</div>
      <div class="row">
        <button class="btn btn-primary" onclick="updateMatch(${m.id}, 'ACCEPTED')">Accept</button>
        <button class="btn btn-danger" onclick="updateMatch(${m.id}, 'REJECTED')">Reject</button>
      </div>
    </div>
  `).join("");
}

async function updateMatch(id, status) {
    await apiFetch(`/api/matches/${id}/status`, {
        method: "PATCH",
        body: JSON.stringify({ status })
    });
    loadMatches();
}

// ---------- 5. TRANSACTIONS & CARBON IMPACT ----------
async function createTransaction() {
    const reqIdVal = document.getElementById("txReqId").value;
    const payload = {
        listingId: Number(document.getElementById("txListingId").value),
        procurementRequestId: reqIdVal ? Number(reqIdVal) : null,
        quantity: Number(document.getElementById("txQty").value),
        pricePerUnit: Number(document.getElementById("txPrice").value)
    };
    await apiFetch("/api/transactions", {
        method: "POST",
        body: JSON.stringify(payload)
    });
    alert("Deal confirmed! Click 'Complete' to calculate Carbon Impact.");
    loadTransactions();
}

async function loadTransactions() {
    const txs = await apiFetch("/api/transactions");
    document.getElementById("transactionsList").innerHTML = txs.map(t => `
    <div class="item-card">
      <b>Tx #${t.id}: ${t.materialName}</b> — ${t.quantity} ${t.unit} (Total: ₹${t.totalAmount})
      <div>Status: <b>${t.status}</b></div>
      <div class="row">
        ${t.status === "CONFIRMED" ? `<button class="btn btn-primary" onclick="completeTx(${t.id})">Mark Complete</button>` : ""}
        ${t.status === "COMPLETED" ? `<button class="btn btn-buyer" onclick="viewCarbon(${t.id})">🌱 View Carbon Impact</button>` : ""}
      </div>
    </div>
  `).join("");
}

async function completeTx(id) {
    await apiFetch(`/api/transactions/${id}/complete`, { method: "POST" });
    loadTransactions();
}

async function viewCarbon(txId) {
    const impact = await apiFetch(`/api/carbon-impact/${txId}`);
    alert(`🌱 Environmental Impact for Transaction #${txId}:\n\n• CO2 Saved: ${impact.co2SavedKg} kg\n• Landfill Reduced: ${impact.landfillReducedKg} kg\n• Trees Equivalent: ${impact.treesEquivalent} trees!`);
}

// ---------- 6. ADMIN & NOTIFICATIONS ----------
async function loadDashboard() {
    const d = await apiFetch("/api/dashboard/me");
    document.getElementById("notifOut").textContent = JSON.stringify(d, null, 2);
}

async function loadNotifications() {
    const n = await apiFetch("/api/notifications");
    document.getElementById("notifOut").textContent = JSON.stringify(n, null, 2);
}

async function markAllRead() {
    await apiFetch("/api/notifications/read-all", { method: "POST" });
    loadNotifications();
}

async function loadAdminAnalytics() {
    const a = await apiFetch("/api/admin/analytics");
    document.getElementById("adminArea").innerHTML = `<pre class="json-box">${JSON.stringify(a, null, 2)}</pre>`;
}

async function loadAdminUsers() {
    const users = await apiFetch("/api/admin/users");
    document.getElementById("adminArea").innerHTML = users.map(u => `
    <div class="item-card">
      <b>#${u.id} ${u.name}</b> (${u.role}) — ${u.email} | Active: ${u.active}
      <button class="btn" onclick="toggleUser(${u.id}, ${!u.active})">${u.active ? "Deactivate" : "Activate"}</button>
    </div>
  `).join("");
}

async function toggleUser(id, active) {
    await apiFetch(`/api/admin/users/${id}/status`, {
        method: "PATCH",
        body: JSON.stringify({ active })
    });
    loadAdminUsers();
}

async function loadAdminListings() {
    const list = await apiFetch("/api/admin/listings");
    document.getElementById("adminArea").innerHTML = list.map(l => `
    <div class="item-card"><b>#${l.id} ${l.materialName}</b> — Status: ${l.status}</div>
  `).join("");
}

// Auto-load public listings on open
updateAuthUI();
loadCategories();
loadListings();