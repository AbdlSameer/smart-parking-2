package server;

import com.sun.net.httpserver.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

import model.*;
import storage.DataManager;

@SuppressWarnings("restriction")
public class ParkingServer {

    /** token → userID */
    private static final Map<String, Integer> sessions = new ConcurrentHashMap<>();

    public static void start() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        // Static files (frontend)
        server.createContext("/", ParkingServer::serveStatic);

        // Auth (no token required)
        server.createContext("/api/login", ex -> handle(ex, false, ParkingServer::login));
        server.createContext("/api/register", ex -> handle(ex, false, ParkingServer::register));

        // Data (token required for the ones that mutate; GET /api/slots & stats are
        // public)
        server.createContext("/api/stats", ex -> handle(ex, false, ParkingServer::stats));
        server.createContext("/api/slots", ex -> handle(ex, false, ParkingServer::slots));
        server.createContext("/api/park", ex -> handle(ex, true, ParkingServer::park));
        server.createContext("/api/checkout", ex -> handle(ex, true, ParkingServer::checkout));
        server.createContext("/api/tickets", ex -> handle(ex, true, ParkingServer::tickets));

        // Admin only
        server.createContext("/api/users", ex -> handle(ex, true, ParkingServer::users));
        server.createContext("/api/slot/add", ex -> handle(ex, true, ParkingServer::addSlot));
        server.createContext("/api/slot/remove", ex -> handle(ex, true, ParkingServer::removeSlot));

        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║  Smart Parking System  –  Web Server     ║");
        System.out.println("║  http://localhost:8080                    ║");
        System.out.println("║  Press Ctrl+C to stop.                   ║");
        System.out.println("╚══════════════════════════════════════════╝");
    }

    // ────────────────────────────────────────────────────────────────────────
    // MIDDLEWARE
    // ────────────────────────────────────────────────────────────────────────

    @FunctionalInterface
    interface ApiHandler {
        String handle(HttpExchange ex, User user, String body) throws Exception;
    }

    private static void handle(HttpExchange ex, boolean requireAuth, ApiHandler h) {
        try {
            setCors(ex);
            if ("OPTIONS".equals(ex.getRequestMethod())) {
                ex.sendResponseHeaders(204, -1);
                return;
            }
            User user = null;
            if (requireAuth) {
                String token = ex.getRequestHeaders().getFirst("X-Auth-Token");
                Integer uid = token != null ? sessions.get(token) : null;
                if (uid == null) {
                    respond(ex, 401, JsonUtil.obj("error", "Unauthorized"));
                    return;
                }
                for (User u : DataManager.users) {
                    if (u.getID() == uid) {
                        user = u;
                        break;
                    }
                }
                if (user == null) {
                    respond(ex, 401, JsonUtil.obj("error", "User not found"));
                    return;
                }
            }
            String body = JsonUtil.readBody(ex.getRequestBody());
            String result = h.handle(ex, user, body);
            respond(ex, 200, result);
        } catch (Exception e) {
            try {
                respond(ex, 500, JsonUtil.obj("error", e.getMessage()));
            } catch (Exception ignored) {
            }
        }
    }

    private static void setCors(HttpExchange ex) {
        Headers h = ex.getResponseHeaders();
        h.set("Access-Control-Allow-Origin", "*");
        h.set("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
        h.set("Access-Control-Allow-Headers", "Content-Type,X-Auth-Token");
        h.set("Content-Type", "application/json");
    }

    private static void respond(HttpExchange ex, int code, String json) throws IOException {
        byte[] data = json.getBytes("UTF-8");
        ex.sendResponseHeaders(code, data.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(data);
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // STATIC FILE SERVER
    // ────────────────────────────────────────────────────────────────────────

    private static void serveStatic(HttpExchange ex) throws IOException {
        String uriPath = ex.getRequestURI().getPath();
        if (uriPath.equals("/"))
            uriPath = "/index.html";
        // Never serve /api through this handler
        if (uriPath.startsWith("/api")) {
            ex.sendResponseHeaders(404, -1);
            return;
        }

        Path file = Paths.get("web" + uriPath);
        if (!Files.exists(file)) {
            ex.sendResponseHeaders(404, -1);
            return;
        }

        String ct = "text/plain";
        if (uriPath.endsWith(".html"))
            ct = "text/html; charset=UTF-8";
        else if (uriPath.endsWith(".css"))
            ct = "text/css";
        else if (uriPath.endsWith(".js"))
            ct = "application/javascript";
        else if (uriPath.endsWith(".png"))
            ct = "image/png";
        else if (uriPath.endsWith(".svg"))
            ct = "image/svg+xml";

        byte[] data = Files.readAllBytes(file);
        ex.getResponseHeaders().set("Content-Type", ct);
        ex.sendResponseHeaders(200, data.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(data);
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // HANDLERS
    // ────────────────────────────────────────────────────────────────────────

    private static String login(HttpExchange ex, User ignore, String body) {
        String email = JsonUtil.get(body, "email");
        String pass = JsonUtil.get(body, "password");
        for (User u : DataManager.users) {
            if (u.getEmail().equalsIgnoreCase(email) && u.getPassword().equals(pass)) {
                String token = UUID.randomUUID().toString();
                sessions.put(token, u.getID());
                String role = (u instanceof Admin) ? "admin" : "client";
                return JsonUtil.obj("success", true, "token", token,
                        "id", u.getID(), "name", u.getFullName(), "role", role);
            }
        }
        return JsonUtil.obj("success", false, "error", "Invalid email or password");
    }

    private static String register(HttpExchange ex, User ignore, String body) {
        String first = JsonUtil.get(body, "firstName");
        String last = JsonUtil.get(body, "lastName");
        String email = JsonUtil.get(body, "email");
        String pass = JsonUtil.get(body, "password");
        String role = JsonUtil.get(body, "role");
        if (first == null || last == null || email == null || pass == null)
            return JsonUtil.obj("success", false, "error", "Missing fields");
        for (User u : DataManager.users)
            if (u.getEmail().equalsIgnoreCase(email))
                return JsonUtil.obj("success", false, "error", "Email already registered");

        int id = DataManager.nextUserID++;
        User newUser = "admin".equalsIgnoreCase(role)
                ? new Admin(id, first, last, email, pass)
                : new Client(id, first, last, email, pass);
        DataManager.users.add(newUser);
        return JsonUtil.obj("success", true, "message", "Account created successfully");
    }

    private static String stats(HttpExchange ex, User u, String body) {
        long available = DataManager.parkingSlots.stream().filter(ParkingSlot::isAvailable).count();
        long occupied = DataManager.parkingSlots.size() - available;
        double revenue = DataManager.ticketHistory.stream().mapToDouble(Ticket::getTotalFee).sum();
        return JsonUtil.obj(
                "totalSlots", DataManager.parkingSlots.size(),
                "available", available,
                "occupied", occupied,
                "activeTickets", DataManager.activeTickets.size(),
                "completedTickets", DataManager.ticketHistory.size(),
                "totalRevenue", String.format("%.2f", revenue));
    }

    private static String slots(HttpExchange ex, User u, String body) {
        List<String> list = DataManager.parkingSlots.stream().map(slot -> {
            String vehicle = "null";
            if (!slot.isAvailable() && slot.getVehicle() != null) {
                Vehicle v = slot.getVehicle();
                vehicle = JsonUtil.obj("plate", v.getPlateNumber(),
                        "brand", v.getBrand(), "model", v.getModel(),
                        "color", v.getColor().toString());
            }
            return JsonUtil.obj(
                    "slotNumber", slot.getSlotNumber(),
                    "type", slot.getType().toString(),
                    "available", slot.isAvailable(),
                    "vehicle", vehicle);
        }).collect(Collectors.toList());
        return JsonUtil.arr(list);
    }

    private static String park(HttpExchange ex, User user, String body) {
        String plate = JsonUtil.get(body, "plate");
        String type = JsonUtil.get(body, "vehicleType");
        String brand = JsonUtil.get(body, "brand");
        String model = JsonUtil.get(body, "model");
        String color = JsonUtil.get(body, "color");
        if (plate == null || type == null)
            return JsonUtil.obj("success", false, "error", "Plate and vehicle type are required");

        plate = plate.toUpperCase();
        for (Ticket t : DataManager.activeTickets)
            if (t.getVehicle().getPlateNumber().equalsIgnoreCase(plate))
                return JsonUtil.obj("success", false, "error", "Vehicle already parked in slot #" + t.getSlotNumber());

        Color c = parseColor(color);
        Vehicle vehicle = createVehicle(type, plate, user.getID(), model != null ? model : "N/A",
                brand != null ? brand : "N/A", c);
        if (vehicle == null)
            return JsonUtil.obj("success", false, "error", "Unknown vehicle type: " + type);

        ParkingSlot slot = findSlot(vehicle);
        if (slot == null)
            return JsonUtil.obj("success", false, "error", "No available slot for this vehicle type");

        slot.setOccupied(true);
        slot.setVehicle(vehicle);
        DataManager.registeredVehicles.add(vehicle);

        Ticket ticket = new Ticket(DataManager.nextTicketID++, vehicle,
                LocalDateTime.now(), null, 0.0, slot.getSlotNumber());
        DataManager.activeTickets.add(ticket);
        DataManager.tickets.add(ticket);

        return JsonUtil.obj("success", true,
                "ticketId", ticket.getID(),
                "slotNumber", slot.getSlotNumber(),
                "slotType", slot.getType().toString(),
                "entryTime", ticket.getEntryDate() + " " + ticket.getEntryTimeToString());
    }

    private static String checkout(HttpExchange ex, User user, String body) {
        String plate = JsonUtil.get(body, "plate");
        if (plate == null)
            return JsonUtil.obj("success", false, "error", "Plate required");
        plate = plate.toUpperCase();

        Ticket ticket = null;
        for (Ticket t : DataManager.activeTickets)
            if (t.getVehicle().getPlateNumber().equalsIgnoreCase(plate)) {
                ticket = t;
                break;
            }

        if (ticket == null)
            return JsonUtil.obj("success", false, "error", "No active ticket for plate: " + plate);

        LocalDateTime exit = LocalDateTime.now();
        ticket.setExitTime(exit);
        Duration duration = Duration.between(ticket.getEntryTime(), exit);
        if (duration.toMinutes() < 1)
            duration = Duration.ofMinutes(1);
        double fee = ticket.getVehicle().calculateFee(duration);
        ticket.setTotalFee(fee);

        for (ParkingSlot s : DataManager.parkingSlots)
            if (s.getSlotNumber() == ticket.getSlotNumber()) {
                s.setOccupied(false);
                s.setVehicle(null);
                break;
            }

        DataManager.activeTickets.remove(ticket);
        DataManager.ticketHistory.add(ticket);

        long hours = duration.toHours();
        long minutes = duration.toMinutesPart();

        return JsonUtil.obj("success", true,
                "ticketId", ticket.getID(),
                "plate", plate,
                "entry", ticket.getEntryDate() + " " + ticket.getEntryTimeToString(),
                "exit", ticket.getExitDate() + " " + ticket.getExitTimeToString(),
                "duration", hours + "h " + minutes + "m",
                "fee", String.format("%.2f", fee),
                "vehicleType", ticket.getVehicle().getClass().getSimpleName());
    }

    private static String tickets(HttpExchange ex, User user, String body) {
        boolean isAdmin = user instanceof Admin;

        // Completed tickets
        List<String> history = DataManager.ticketHistory.stream()
                .filter(t -> isAdmin || t.getVehicle().getOwnerID() == user.getID())
                .map(t -> JsonUtil.obj(
                        "id", t.getID(), "plate", t.getVehicle().getPlateNumber(),
                        "brand", t.getVehicle().getBrand(), "model", t.getVehicle().getModel(),
                        "entry", t.getEntryDate() + " " + t.getEntryTimeToString(),
                        "exit", t.getExitDate() + " " + t.getExitTimeToString(),
                        "fee", String.format("%.2f", t.getTotalFee()),
                        "slot", t.getSlotNumber(), "status", "completed"))
                .collect(Collectors.toList());

        // Active tickets
        List<String> active = DataManager.activeTickets.stream()
                .filter(t -> isAdmin || t.getVehicle().getOwnerID() == user.getID())
                .map(t -> JsonUtil.obj(
                        "id", t.getID(), "plate", t.getVehicle().getPlateNumber(),
                        "brand", t.getVehicle().getBrand(), "model", t.getVehicle().getModel(),
                        "entry", t.getEntryDate() + " " + t.getEntryTimeToString(),
                        "exit", "—",
                        "fee", "pending",
                        "slot", t.getSlotNumber(), "status", "active"))
                .collect(Collectors.toList());

        history.addAll(active);
        return JsonUtil.arr(history);
    }

    private static String users(HttpExchange ex, User user, String body) {
        if (!(user instanceof Admin))
            return JsonUtil.obj("error", "Admin only");
        List<String> list = DataManager.users.stream().map(u -> JsonUtil.obj("id", u.getID(), "name", u.getFullName(),
                "email", u.getEmail(),
                "role", (u instanceof Admin) ? "Admin" : "Client")).collect(Collectors.toList());
        return JsonUtil.arr(list);
    }

    private static String addSlot(HttpExchange ex, User user, String body) {
        if (!(user instanceof Admin))
            return JsonUtil.obj("success", false, "error", "Admin only");
        String type = JsonUtil.get(body, "type");
        SlotType st;
        try {
            st = SlotType.valueOf(type);
        } catch (Exception e) {
            return JsonUtil.obj("success", false, "error", "Unknown slot type: " + type);
        }
        int num = DataManager.parkingSlots.size() + 1;
        DataManager.parkingSlots.add(new ParkingSlot(num, false, null, st));
        return JsonUtil.obj("success", true, "slotNumber", num, "type", type);
    }

    private static String removeSlot(HttpExchange ex, User user, String body) {
        if (!(user instanceof Admin))
            return JsonUtil.obj("success", false, "error", "Admin only");
        String n = JsonUtil.get(body, "slotNumber");
        if (n == null)
            return JsonUtil.obj("success", false, "error", "slotNumber required");
        int num;
        try {
            num = Integer.parseInt(n);
        } catch (Exception e) {
            return JsonUtil.obj("success", false, "error", "Invalid slot number");
        }
        ParkingSlot target = null;
        for (ParkingSlot s : DataManager.parkingSlots)
            if (s.getSlotNumber() == num) {
                target = s;
                break;
            }
        if (target == null)
            return JsonUtil.obj("success", false, "error", "Slot not found");
        if (target.isOccupied())
            return JsonUtil.obj("success", false, "error", "Slot is occupied");
        DataManager.parkingSlots.remove(target);
        return JsonUtil.obj("success", true, "message", "Slot #" + num + " removed");
    }

    // ────────────────────────────────────────────────────────────────────────
    // HELPERS
    // ────────────────────────────────────────────────────────────────────────

    private static Vehicle createVehicle(String type, String plate, int ownerId,
            String model, String brand, Color color) {
        switch (type.toLowerCase()) {
            case "car":
                return new Car(plate, ownerId, model, brand, color);
            case "bike":
                return new Bike(plate, ownerId, model, brand, color);
            case "scooter":
                return new Scooter(plate, ownerId, model, brand, color);
            case "bicycle":
                return new Bicycle(plate, ownerId, model, brand, color);
            case "van":
                return new Van(plate, ownerId, model, brand, color);
            case "truck":
                return new Truck(plate, ownerId, model, brand, color);
            case "bus":
                return new Bus(plate, ownerId, model, brand, color);
            case "ev":
                return new EV(plate, ownerId, model, brand, color);
            default:
                return null;
        }
    }

    private static ParkingSlot findSlot(Vehicle v) {
        SlotType[] preferred;
        if (v instanceof Car)
            preferred = new SlotType[] { SlotType.COMPACT, SlotType.LARGE };
        else if (v instanceof EV)
            preferred = new SlotType[] { SlotType.ELECTRIC, SlotType.COMPACT, SlotType.LARGE };
        else if (v instanceof Bike || v instanceof Scooter)
            preferred = new SlotType[] { SlotType.BIKE };
        else if (v instanceof Bicycle)
            preferred = new SlotType[] { SlotType.Bicycle };
        else
            preferred = new SlotType[] { SlotType.LARGE };

        for (SlotType t : preferred)
            for (ParkingSlot s : DataManager.parkingSlots)
                if (s.getType() == t && s.isAvailable())
                    return s;
        return null;
    }

    private static Color parseColor(String s) {
        if (s == null)
            return Color.BLACK;
        try {
            return Color.valueOf(s.toUpperCase());
        } catch (Exception e) {
            return Color.BLACK;
        }
    }
}
