// api/[...slug].js
// ─────────────────────────────────────────────────────────────────────────────
// Smart Parking System – Vercel Serverless API
// All state is module-level (persists within a warm Lambda instance, resets on
// cold start – same behaviour as restarting the Java server locally).
// ─────────────────────────────────────────────────────────────────────────────

// ── In-Memory Store ───────────────────────────────────────────────────────────
const users = [
  { id: 1, firstName: 'Admin', lastName: 'User',
    email: 'admin@park.com', password: 'admin123', role: 'admin' },
];

const slots = [];
(function seedSlots() {
  if (slots.length) return;
  const types = [
    'COMPACT','COMPACT','COMPACT','COMPACT','COMPACT',
    'LARGE','LARGE','LARGE','LARGE',
    'BIKE','BIKE','BIKE',
    'Bicycle','Bicycle',
    'ELECTRIC',
  ];
  types.forEach((type, i) =>
    slots.push({ slotNumber: i + 1, type, available: true, vehicle: null })
  );
})();

const activeTickets  = [];
const ticketHistory  = [];
const sessions       = {};   // token → userId
let   nextUserId     = 2;
let   nextTicketId   = 1;

// ── Helpers ──────────────────────────────────────────────────────────────────
function formatDT(d) {
  return d.toLocaleDateString('en-US') + ' ' +
         d.toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit' });
}

const FEE_PER_HOUR = {
  car: 3, bike: 2, scooter: 1.5, bicycle: 1,
  van: 4, truck: 5, bus: 6, ev: 2.5,
};

function calcFee(vehicleType, entryMs, exitMs) {
  const hours = Math.max((exitMs - entryMs) / 3_600_000, 1 / 60);
  const rate  = FEE_PER_HOUR[vehicleType.toLowerCase()] ?? 3;
  return parseFloat((hours * rate).toFixed(2));
}

const SLOT_PREFERENCE = {
  car:     ['COMPACT', 'LARGE'],
  ev:      ['ELECTRIC', 'COMPACT', 'LARGE'],
  bike:    ['BIKE'],
  scooter: ['BIKE'],
  bicycle: ['Bicycle'],
  van:     ['LARGE'],
  truck:   ['LARGE'],
  bus:     ['LARGE'],
};

function findSlot(vehicleType) {
  const prefs = SLOT_PREFERENCE[vehicleType.toLowerCase()] ?? ['LARGE'];
  for (const type of prefs) {
    const s = slots.find(s => s.type === type && s.available);
    if (s) return s;
  }
  return null;
}

// ── Route Handlers ────────────────────────────────────────────────────────────
function handleLogin(body) {
  const { email = '', password } = body;
  const user = users.find(
    u => u.email.toLowerCase() === email.toLowerCase() && u.password === password
  );
  if (!user) return { success: false, error: 'Invalid email or password' };
  const token = Math.random().toString(36).slice(2) + Date.now().toString(36);
  sessions[token] = user.id;
  return {
    success: true, token,
    id: user.id,
    name: `${user.firstName} ${user.lastName}`,
    role: user.role,
  };
}

function handleRegister(body) {
  const { firstName, lastName, email, password, role } = body;
  if (!firstName || !lastName || !email || !password)
    return { success: false, error: 'Missing fields' };
  if (users.find(u => u.email.toLowerCase() === email.toLowerCase()))
    return { success: false, error: 'Email already registered' };
  users.push({ id: nextUserId++, firstName, lastName, email, password, role: role ?? 'client' });
  return { success: true, message: 'Account created successfully' };
}

function handleStats() {
  const available = slots.filter(s => s.available).length;
  const revenue   = ticketHistory.reduce((s, t) => s + t.fee, 0);
  return {
    totalSlots:        slots.length,
    available,
    occupied:          slots.length - available,
    activeTickets:     activeTickets.length,
    completedTickets:  ticketHistory.length,
    totalRevenue:      revenue.toFixed(2),
  };
}

function handleSlots() {
  return slots.map(s => ({
    slotNumber: s.slotNumber,
    type:       s.type,
    available:  s.available,
    vehicle:    s.vehicle,
  }));
}

function handlePark(body, userId) {
  const { plate, vehicleType, brand, model, color } = body;
  if (!plate || !vehicleType)
    return { success: false, error: 'Plate and vehicle type are required' };

  const upperPlate = plate.toUpperCase();
  const existing   = activeTickets.find(t => t.plate === upperPlate);
  if (existing)
    return { success: false, error: `Vehicle already parked in slot #${existing.slotNumber}` };

  const slot = findSlot(vehicleType);
  if (!slot)
    return { success: false, error: 'No available slot for this vehicle type' };

  slot.available = false;
  slot.vehicle   = {
    plate: upperPlate,
    brand: brand || 'N/A',
    model: model || 'N/A',
    color: color || 'BLACK',
  };

  const now    = new Date();
  const ticket = {
    id:          nextTicketId++,
    plate:       upperPlate,
    vehicleType: vehicleType,
    brand:       brand  || 'N/A',
    model:       model  || 'N/A',
    slotNumber:  slot.slotNumber,
    slotType:    slot.type,
    userId,
    entryMs:     now.getTime(),
    entryStr:    formatDT(now),
  };
  activeTickets.push(ticket);

  return {
    success:    true,
    ticketId:   ticket.id,
    slotNumber: slot.slotNumber,
    slotType:   slot.type,
    entryTime:  ticket.entryStr,
  };
}

function handleCheckout(body) {
  const { plate } = body;
  if (!plate) return { success: false, error: 'Plate required' };
  const upperPlate = plate.toUpperCase();

  const idx = activeTickets.findIndex(t => t.plate === upperPlate);
  if (idx === -1)
    return { success: false, error: `No active ticket for plate: ${upperPlate}` };

  const ticket  = activeTickets.splice(idx, 1)[0];
  const now     = new Date();
  const fee     = calcFee(ticket.vehicleType, ticket.entryMs, now.getTime());
  ticket.fee    = fee;
  ticket.exitMs  = now.getTime();
  ticket.exitStr = formatDT(now);

  const slot = slots.find(s => s.slotNumber === ticket.slotNumber);
  if (slot) { slot.available = true; slot.vehicle = null; }

  ticketHistory.push(ticket);

  const durationMs = now.getTime() - ticket.entryMs;
  const hours      = Math.floor(durationMs / 3_600_000);
  const minutes    = Math.floor((durationMs % 3_600_000) / 60_000);

  return {
    success:     true,
    ticketId:    ticket.id,
    plate:       upperPlate,
    vehicleType: ticket.vehicleType,
    entry:       ticket.entryStr,
    exit:        ticket.exitStr,
    duration:    `${hours}h ${minutes}m`,
    fee:         fee.toFixed(2),
  };
}

function handleTickets(userId, isAdmin) {
  const mapCompleted = t => ({
    id: t.id, plate: t.plate, brand: t.brand, model: t.model,
    slot: t.slotNumber, entry: t.entryStr, exit: t.exitStr,
    fee: t.fee.toFixed(2), status: 'completed',
  });
  const mapActive = t => ({
    id: t.id, plate: t.plate, brand: t.brand, model: t.model,
    slot: t.slotNumber, entry: t.entryStr, exit: '—',
    fee: 'pending', status: 'active',
  });
  return [
    ...ticketHistory.filter(t => isAdmin || t.userId === userId).map(mapCompleted),
    ...activeTickets.filter(t => isAdmin || t.userId === userId).map(mapActive),
  ];
}

function handleUsers(isAdmin) {
  if (!isAdmin) return { error: 'Admin only' };
  return users.map(u => ({
    id:    u.id,
    name:  `${u.firstName} ${u.lastName}`,
    email: u.email,
    role:  u.role === 'admin' ? 'Admin' : 'Client',
  }));
}

function handleAddSlot(body, isAdmin) {
  if (!isAdmin) return { success: false, error: 'Admin only' };
  const { type } = body;
  const valid = ['COMPACT','LARGE','BIKE','Bicycle','ELECTRIC'];
  if (!valid.includes(type)) return { success: false, error: `Unknown slot type: ${type}` };
  const num = slots.length + 1;
  slots.push({ slotNumber: num, type, available: true, vehicle: null });
  return { success: true, slotNumber: num, type };
}

function handleRemoveSlot(body, isAdmin) {
  if (!isAdmin) return { success: false, error: 'Admin only' };
  const num = parseInt(body.slotNumber);
  if (!num) return { success: false, error: 'slotNumber required' };
  const idx = slots.findIndex(s => s.slotNumber === num);
  if (idx === -1) return { success: false, error: 'Slot not found' };
  if (!slots[idx].available) return { success: false, error: 'Slot is occupied' };
  slots.splice(idx, 1);
  return { success: true, message: `Slot #${num} removed` };
}

// ── Main Export ───────────────────────────────────────────────────────────────
module.exports = async function handler(req, res) {
  function sendJSON(status, obj) {
    res.statusCode = status;
    res.setHeader('Content-Type', 'application/json');
    res.end(JSON.stringify(obj ?? {}));
  }

  // CORS
  res.setHeader('Access-Control-Allow-Origin',  '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET,POST,OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type,X-Auth-Token');
  res.setHeader('Content-Type', 'application/json');

  if (req.method === 'OPTIONS') {
    res.statusCode = 204;
    return res.end();
  }

  // Resolve path. Prefer `req.query.slug` (catch-all), but fall back to `req.url`
  // because some deployments may not populate `slug` as expected.
  let path;
  if (req.query?.slug != null) {
    const slug = Array.isArray(req.query.slug) ? req.query.slug : [req.query.slug];
    path = '/' + slug.join('/');
  } else {
    const urlObj = new URL(req.url, 'http://localhost');
    const pathname = urlObj.pathname; // e.g. "/api/login"
    path = pathname.startsWith('/api/') ? pathname.slice('/api'.length) : pathname;
  }
  if (!path.startsWith('/')) path = '/' + path;

  // Parse body
  let body = {};
  if (req.method === 'POST') {
    try {
      body = typeof req.body === 'string' ? JSON.parse(req.body) : (req.body ?? {});
    } catch { /* ignore */ }
  }

  // Auth
  const token   = req.headers['x-auth-token'];
  const userId  = token ? sessions[token] : null;
  const user    = userId != null ? users.find(u => u.id === userId) : null;
  const isAdmin = user?.role === 'admin';

  const PROTECTED = ['/park', '/checkout', '/tickets', '/users', '/slot/add', '/slot/remove'];
  if (PROTECTED.includes(path) && !user)
    return sendJSON(401, { error: 'Unauthorized' });

  let result;
  switch (path) {
    case '/login':        result = handleLogin(body);                   break;
    case '/register':     result = handleRegister(body);                break;
    case '/stats':        result = handleStats();                       break;
    case '/slots':        result = handleSlots();                       break;
    case '/park':         result = handlePark(body, userId);            break;
    case '/checkout':     result = handleCheckout(body);                break;
    case '/tickets':      result = handleTickets(userId, isAdmin);      break;
    case '/users':        result = handleUsers(isAdmin);                break;
    case '/slot/add':     result = handleAddSlot(body, isAdmin);        break;
    case '/slot/remove':  result = handleRemoveSlot(body, isAdmin);     break;
    default:              return sendJSON(404, { error: 'Not found' });
  }

  return sendJSON(200, result);
}
