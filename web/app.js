
const API = '';   // same-origin; server serves this file

// ── State ────────────────────────────────
let token    = localStorage.getItem('sp_token');
let role     = localStorage.getItem('sp_role');
let userName = localStorage.getItem('sp_name');
let allSlotsData = [];

// ── Boot ─────────────────────────────────
window.addEventListener('DOMContentLoaded', () => {
  if (token) {
    showApp();
    loadDashboard();
  }
});

// ════════════════════════════════════════
//  AUTH
// ════════════════════════════════════════

async function doLogin() {
  const email = document.getElementById('login-email').value.trim();
  const pass  = document.getElementById('login-pass').value;
  const errEl = document.getElementById('login-error');
  errEl.style.display = 'none';

  if (!email || !pass) { showErr(errEl, 'Please fill in all fields.'); return; }

  const res = await api('/api/login', 'POST', { email, password: pass });
  if (res.success) {
    token    = res.token;
    role     = res.role;
    userName = res.name;
    localStorage.setItem('sp_token', token);
    localStorage.setItem('sp_role',  role);
    localStorage.setItem('sp_name',  userName);
    showApp();
    loadDashboard();
  } else {
    showErr(errEl, res.error || 'Login failed.');
  }
}

async function doRegister() {
  const errEl = document.getElementById('reg-error');
  errEl.style.display = 'none';
  const body = {
    firstName: document.getElementById('reg-fn').value.trim(),
    lastName:  document.getElementById('reg-ln').value.trim(),
    email:     document.getElementById('reg-email').value.trim(),
    password:  document.getElementById('reg-pass').value,
    role:      document.getElementById('reg-role').value,
  };
  if (!body.firstName || !body.lastName || !body.email || !body.password) {
    showErr(errEl, 'Please fill in all fields.'); return;
  }
  const res = await api('/api/register', 'POST', body);
  if (res.success) {
    showLogin();
    alert('Account created! You can now log in.');
  } else {
    showErr(errEl, res.error || 'Registration failed.');
  }
}

function logout() {
  token = role = userName = null;
  localStorage.removeItem('sp_token');
  localStorage.removeItem('sp_role');
  localStorage.removeItem('sp_name');
  document.getElementById('app').style.display         = 'none';
  document.getElementById('auth-screen').style.display = 'flex';
  document.getElementById('login-email').value = '';
  document.getElementById('login-pass').value  = '';
}

// ════════════════════════════════════════
//  NAVIGATION
// ════════════════════════════════════════

function showApp() {
  document.getElementById('auth-screen').style.display = 'none';
  document.getElementById('app').style.display         = 'flex';

  // Populate sidebar user info
  document.getElementById('sidebar-name').textContent    = userName || 'User';
  document.getElementById('sidebar-role').textContent    = role === 'admin' ? 'Administrator' : 'Client';
  document.getElementById('user-avatar-text').textContent = (userName || 'U')[0].toUpperCase();

  // Show/hide admin-only nav items
  document.querySelectorAll('.admin-only').forEach(el => {
    el.style.display = role === 'admin' ? 'flex' : 'none';
  });
  document.querySelectorAll('.stat-card.admin-only').forEach(el => {
    el.style.display = role === 'admin' ? 'flex' : 'none';
  });
}

function showView(name) {
  document.querySelectorAll('.view').forEach(v => v.classList.remove('active'));
  document.getElementById('view-' + name).classList.add('active');

  document.querySelectorAll('.nav-item').forEach(n => n.classList.remove('active'));
  document.querySelector(`[data-view="${name}"]`)?.classList.add('active');

  // Load data for the view
  if (name === 'dashboard') loadDashboard();
  if (name === 'slots')     loadSlotsTable();
  if (name === 'tickets')   loadTickets();
  if (name === 'users')     loadUsers();
}

function showRegister() {
  document.getElementById('login-form').style.display    = 'none';
  document.getElementById('register-form').style.display = 'block';
}
function showLogin() {
  document.getElementById('register-form').style.display = 'none';
  document.getElementById('login-form').style.display    = 'block';
}

// ════════════════════════════════════════
//  DASHBOARD
// ════════════════════════════════════════

async function loadDashboard() {
  const [stats, slots] = await Promise.all([
    api('/api/stats', 'GET'),
    api('/api/slots', 'GET'),
  ]);

  allSlotsData = slots;

  // Stat cards
  setText('stat-total',   stats.totalSlots);
  setText('stat-avail',   stats.available);
  setText('stat-occ',     stats.occupied);
  setText('stat-active',  stats.activeTickets);
  setText('stat-revenue', '$' + stats.totalRevenue);

  // Slot grid
  renderSlotGrid(slots);
}

function renderSlotGrid(slots) {
  const grid = document.getElementById('slot-grid');
  grid.innerHTML = '';
  const tooltip = document.getElementById('slot-tooltip');

  slots.forEach(slot => {
    const box = document.createElement('div');
    box.className = 'slot-box ' + (slot.available ? 'available' : 'occupied');
    box.innerHTML = `
      <div class="slot-num">${slot.slotNumber}</div>
      <div class="slot-type-label">${shortType(slot.type)}</div>
    `;

    // Tooltip on hover
    box.addEventListener('mouseenter', e => {
      let html = `<strong>Slot #${slot.slotNumber}</strong>`;
      html += `<div>Type: ${slot.type}</div>`;
      html += `<div>Status: ${slot.available ? '✅ Available' : '🔴 Occupied'}</div>`;
      if (!slot.available && slot.vehicle) {
        html += `<div>Plate: ${slot.vehicle.plate}</div>`;
        html += `<div>${slot.vehicle.brand} ${slot.vehicle.model}</div>`;
        html += `<div>Color: ${slot.vehicle.color}</div>`;
      }
      tooltip.innerHTML = html;
      tooltip.style.display = 'block';
      moveTooltip(e);
    });
    box.addEventListener('mousemove', moveTooltip);
    box.addEventListener('mouseleave', () => { tooltip.style.display = 'none'; });

    grid.appendChild(box);
  });
}

function moveTooltip(e) {
  const t = document.getElementById('slot-tooltip');
  t.style.left = (e.clientX + 12) + 'px';
  t.style.top  = (e.clientY + 12) + 'px';
}

// ════════════════════════════════════════
//  SLOTS TABLE
// ════════════════════════════════════════

let currentFilter = 'all';

async function loadSlotsTable() {
  const slots = await api('/api/slots', 'GET');
  allSlotsData = slots;
  renderSlotsTable(slots);
}

function renderSlotsTable(slots) {
  const tbody = document.getElementById('slots-tbody');
  tbody.innerHTML = '';
  const filtered = currentFilter === 'all'
    ? slots
    : slots.filter(s => s.type === currentFilter);

  filtered.forEach(slot => {
    const tr = document.createElement('tr');
    const badge = slot.available
      ? `<span class="badge badge-green">Available</span>`
      : `<span class="badge badge-red">Occupied</span>`;
    const plate  = slot.vehicle ? slot.vehicle.plate : '—';
    const vInfo  = slot.vehicle ? `${slot.vehicle.brand} ${slot.vehicle.model}` : '—';
    tr.innerHTML = `
      <td><strong>#${slot.slotNumber}</strong></td>
      <td><span class="badge badge-cyan">${slot.type}</span></td>
      <td>${badge}</td>
      <td>${plate}</td>
      <td>${vInfo}</td>
    `;
    tbody.appendChild(tr);
  });

  if (filtered.length === 0) {
    tbody.innerHTML = '<tr><td colspan="5" style="text-align:center;color:var(--text-sec);padding:2rem">No slots found.</td></tr>';
  }
}

function filterSlots(type, btn) {
  currentFilter = type;
  document.querySelectorAll('.filter-btn').forEach(b => b.classList.remove('active'));
  btn.classList.add('active');
  renderSlotsTable(allSlotsData);
}

// ════════════════════════════════════════
//  PARK VEHICLE
// ════════════════════════════════════════

async function doPark() {
  const plate = document.getElementById('p-plate').value.trim().toUpperCase();
  const type  = document.getElementById('p-type').value;
  const brand = document.getElementById('p-brand').value.trim();
  const model = document.getElementById('p-model').value.trim();
  const color = document.getElementById('p-color').value;

  const errEl = document.getElementById('park-error');
  const sucEl = document.getElementById('park-success');
  errEl.style.display = 'none';
  sucEl.style.display = 'none';
  document.getElementById('park-ticket').style.display = 'none';

  if (!plate) { showErr(errEl, 'Plate number is required.'); return; }

  const res = await api('/api/park', 'POST', { plate, vehicleType: type, brand, model, color }, true);
  if (res.success) {
    document.getElementById('park-ticket').style.display = 'block';
    document.getElementById('park-ticket-body').innerHTML = `
      <div class="ticket-row"><span class="t-label">Ticket ID</span><span class="t-val">#${res.ticketId}</span></div>
      <div class="ticket-row"><span class="t-label">Plate</span><span class="t-val">${plate}</span></div>
      <div class="ticket-row"><span class="t-label">Vehicle</span><span class="t-val">${brand} ${model}</span></div>
      <div class="ticket-row"><span class="t-label">Slot</span><span class="t-val">#${res.slotNumber} (${res.slotType})</span></div>
      <div class="ticket-row"><span class="t-label">Entry Time</span><span class="t-val">${res.entryTime}</span></div>
    `;
    // Clear the form
    ['p-plate','p-brand','p-model'].forEach(id => document.getElementById(id).value = '');
  } else {
    showErr(errEl, res.error || 'Could not park vehicle.');
  }
}

// ════════════════════════════════════════
//  CHECK OUT
// ════════════════════════════════════════

async function doCheckout() {
  const plate = document.getElementById('co-plate').value.trim().toUpperCase();
  const errEl  = document.getElementById('co-error');
  errEl.style.display = 'none';
  document.getElementById('receipt-card').style.display = 'none';

  if (!plate) { showErr(errEl, 'Plate number is required.'); return; }

  const res = await api('/api/checkout', 'POST', { plate }, true);
  if (res.success) {
    document.getElementById('receipt-card').style.display = 'block';
    document.getElementById('receipt-body').innerHTML = `
      <div class="receipt-row"><span class="r-label">Ticket ID</span><span class="r-val">#${res.ticketId}</span></div>
      <div class="receipt-row"><span class="r-label">Plate</span><span class="r-val">${res.plate}</span></div>
      <div class="receipt-row"><span class="r-label">Vehicle</span><span class="r-val">${res.vehicleType}</span></div>
      <div class="receipt-row"><span class="r-label">Entry</span><span class="r-val">${res.entry}</span></div>
      <div class="receipt-row"><span class="r-label">Exit</span><span class="r-val">${res.exit}</span></div>
      <div class="receipt-row"><span class="r-label">Duration</span><span class="r-val">${res.duration}</span></div>
    `;
    document.getElementById('receipt-total').textContent = 'Total: $' + res.fee;
    document.getElementById('co-plate').value = '';
  } else {
    showErr(errEl, res.error || 'Checkout failed.');
  }
}

function printReceipt() {
  window.print();
}

// ════════════════════════════════════════
//  TICKETS
// ════════════════════════════════════════

async function loadTickets() {
  const tickets = await api('/api/tickets', 'GET', null, true);
  const tbody   = document.getElementById('tickets-tbody');
  tbody.innerHTML = '';

  if (!tickets.length) {
    tbody.innerHTML = '<tr><td colspan="8" style="text-align:center;color:var(--text-sec);padding:2rem">No tickets found.</td></tr>';
    return;
  }

  // Sort: active first, then by id desc
  tickets.sort((a,b) => (a.status === 'active' ? -1 : 1) || (b.id - a.id));

  tickets.forEach(t => {
    const statusBadge = t.status === 'active'
      ? `<span class="badge badge-yellow">🟡 Active</span>`
      : `<span class="badge badge-green">✅ Done</span>`;
    const feeBadge = t.fee === 'pending'
      ? `<span class="badge badge-yellow">Pending</span>`
      : `<span style="color:var(--green);font-weight:600">$${t.fee}</span>`;
    const tr = document.createElement('tr');
    tr.innerHTML = `
      <td><strong>#${t.id}</strong></td>
      <td>${t.plate}</td>
      <td>${t.brand} ${t.model}</td>
      <td>#${t.slot}</td>
      <td>${t.entry}</td>
      <td>${t.exit}</td>
      <td>${feeBadge}</td>
      <td>${statusBadge}</td>
    `;
    tbody.appendChild(tr);
  });
}

// ════════════════════════════════════════
//  USERS (admin)
// ════════════════════════════════════════

async function loadUsers() {
  const users = await api('/api/users', 'GET', null, true);
  const tbody = document.getElementById('users-tbody');
  tbody.innerHTML = '';

  users.forEach(u => {
    const roleBadge = u.role === 'Admin'
      ? `<span class="badge badge-blue">👑 Admin</span>`
      : `<span class="badge badge-cyan">👤 Client</span>`;
    const tr = document.createElement('tr');
    tr.innerHTML = `<td>${u.id}</td><td>${u.name}</td><td>${u.email}</td><td>${roleBadge}</td>`;
    tbody.appendChild(tr);
  });
}

// ════════════════════════════════════════
//  MANAGE SLOTS (admin)
// ════════════════════════════════════════

async function doAddSlot() {
  const type = document.getElementById('add-slot-type').value;
  const res  = await api('/api/slot/add', 'POST', { type }, true);
  const msg  = document.getElementById('manage-msg');
  if (res.success) {
    msg.className = 'alert-success';
    msg.textContent = `✅ Added slot #${res.slotNumber} (${type})`;
  } else {
    msg.className = 'alert-error';
    msg.textContent = '❌ ' + (res.error || 'Could not add slot.');
  }
  msg.style.display = 'block';
  setTimeout(() => { msg.style.display = 'none'; }, 3500);
}

async function doRemoveSlot() {
  const num = document.getElementById('rem-slot-num').value;
  if (!num) { alert('Enter a slot number.'); return; }
  const res = await api('/api/slot/remove', 'POST', { slotNumber: num }, true);
  const msg = document.getElementById('manage-msg');
  if (res.success) {
    msg.className = 'alert-success';
    msg.textContent = '✅ ' + res.message;
    document.getElementById('rem-slot-num').value = '';
  } else {
    msg.className = 'alert-error';
    msg.textContent = '❌ ' + (res.error || 'Could not remove slot.');
  }
  msg.style.display = 'block';
  setTimeout(() => { msg.style.display = 'none'; }, 3500);
}

// ════════════════════════════════════════
//  UTILITIES
// ════════════════════════════════════════

async function api(endpoint, method = 'GET', body = null, auth = false) {
  try {
    const opts = {
      method,
      headers: { 'Content-Type': 'application/json' },
    };
    if (auth && token) opts.headers['X-Auth-Token'] = token;
    if (body)          opts.body = JSON.stringify(body);
    const res  = await fetch(API + endpoint, opts);
    return await res.json();
  } catch (e) {
    console.error('API error:', e);
    return { error: 'Network error. Is the server running?' };
  }
}

function showErr(el, msg) {
  el.textContent = msg;
  el.style.display = 'block';
}

function setText(id, val) {
  const el = document.getElementById(id);
  if (el) el.textContent = val;
}

function shortType(type) {
  const map = { COMPACT: 'Compact', LARGE: 'Large', BIKE: 'Bike', Bicycle: 'Bicycle', ELECTRIC: 'EV' };
  return map[type] || type;
}

// Allow pressing Enter to login
document.addEventListener('keydown', e => {
  if (e.key === 'Enter') {
    const lf = document.getElementById('login-form');
    const rf = document.getElementById('register-form');
    if (lf && lf.style.display !== 'none') doLogin();
    else if (rf && rf.style.display !== 'none') doRegister();
  }
});

// ════════════════════════════════════════
//  COLOR PICKER
// ════════════════════════════════════════
document.addEventListener('DOMContentLoaded', () => {
  const picker = document.getElementById('color-picker');
  if (picker) {
    picker.addEventListener('click', e => {
      const swatch = e.target.closest('.color-swatch');
      if (!swatch) return;
      picker.querySelectorAll('.color-swatch').forEach(s => s.classList.remove('selected'));
      swatch.classList.add('selected');
      document.getElementById('p-color').value = swatch.dataset.color;
    });
  }
});

// ════════════════════════════════════════
//  TOAST NOTIFICATIONS
// ════════════════════════════════════════
function showToast(message, type = 'success') {
  const container = document.getElementById('toast-container');
  if (!container) return;
  const toast = document.createElement('div');
  toast.className = `toast ${type}`;
  toast.innerHTML = `<div class="toast-dot"></div><span>${message}</span>`;
  container.appendChild(toast);
  setTimeout(() => {
    toast.style.animation = 'toastOut 0.3s ease forwards';
    setTimeout(() => toast.remove(), 300);
  }, 3500);
}

// ════════════════════════════════════════
//  ANIMATED COUNTER
// ════════════════════════════════════════
function animateCounter(id, target) {
  const el = document.getElementById(id);
  if (!el || isNaN(target)) { if (el) el.textContent = target; return; }
  const start   = parseInt(el.textContent) || 0;
  const diff    = target - start;
  const dur     = 600;
  const startTs = performance.now();
  function step(ts) {
    const progress = Math.min((ts - startTs) / dur, 1);
    const ease     = 1 - Math.pow(1 - progress, 3);
    el.textContent = Math.round(start + diff * ease);
    if (progress < 1) requestAnimationFrame(step);
  }
  requestAnimationFrame(step);
}

// Patch loadDashboard to use animated counters
const _origLoadDashboard = loadDashboard;
window.loadDashboard = async function () {
  const [stats, slots] = await Promise.all([
    api('/api/stats', 'GET'),
    api('/api/slots', 'GET'),
  ]);
  allSlotsData = slots;

  animateCounter('stat-total',  stats.totalSlots);
  animateCounter('stat-avail',  stats.available);
  animateCounter('stat-occ',    stats.occupied);
  animateCounter('stat-active', stats.activeTickets);
  setText('stat-revenue', '$' + stats.totalRevenue);

  renderSlotGrid(slots);
};

// ════════════════════════════════════════
//  SLOT GRID – staggered entrance animation
// ════════════════════════════════════════
const _origRenderSlotGrid = renderSlotGrid;
window.renderSlotGrid = function(slots) {
  const grid    = document.getElementById('slot-grid');
  grid.innerHTML = '';
  const tooltip = document.getElementById('slot-tooltip');

  slots.forEach((slot, idx) => {
    const box = document.createElement('div');
    box.className = 'slot-box ' + (slot.available ? 'available' : 'occupied');
    box.style.opacity   = '0';
    box.style.transform = 'translateY(12px) scale(0.92)';
    box.style.transition = `opacity 0.35s ease ${idx * 18}ms, transform 0.35s cubic-bezier(0.34,1.56,0.64,1) ${idx * 18}ms`;
    box.innerHTML = `
      <div class="slot-num">${slot.slotNumber}</div>
      <div class="slot-type-label">${shortType(slot.type)}</div>
    `;

    box.addEventListener('mouseenter', e => {
      let html = `<strong>Slot #${slot.slotNumber}</strong>`;
      html += `<div>Type: ${slot.type}</div>`;
      const statusClass = slot.available ? 'available' : 'occupied';
      const statusText  = slot.available ? '✓ Available' : '● Occupied';
      html += `<div class="tt-badge ${statusClass}">${statusText}</div>`;
      if (!slot.available && slot.vehicle) {
        html += `<div style="margin-top:6px">Plate: <strong style="color:var(--text-primary)">${slot.vehicle.plate}</strong></div>`;
        html += `<div>${slot.vehicle.brand} ${slot.vehicle.model}</div>`;
        html += `<div>Color: ${slot.vehicle.color}</div>`;
      }
      tooltip.innerHTML = html;
      tooltip.style.display = 'block';
      moveTooltip(e);
    });
    box.addEventListener('mousemove', moveTooltip);
    box.addEventListener('mouseleave', () => { tooltip.style.display = 'none'; });

    grid.appendChild(box);

    // Trigger animation
    requestAnimationFrame(() => requestAnimationFrame(() => {
      box.style.opacity   = '1';
      box.style.transform = '';
    }));
  });
};
