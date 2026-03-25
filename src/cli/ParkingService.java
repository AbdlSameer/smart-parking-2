package cli;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Scanner;

import model.Bicycle;
import model.Bike;
import model.Bus;
import model.Car;
import model.Color;
import model.EV;
import model.ParkingSlot;
import model.Scooter;
import model.SlotType;
import model.Ticket;
import model.Truck;
import model.User;
import model.Van;
import model.Vehicle;
import storage.DataManager;
import util.ConsoleInput;

public class ParkingService {

    // ════════════════════════════════════════════════════════════════════════
    // VIEW SLOTS
    // ════════════════════════════════════════════════════════════════════════

    public static void viewSlots(Scanner scanner) {
        System.out.println("\n╔══ Parking Slots ═══════════════════════════════════════╗");
        System.out.printf("║ %-5s %-12s %-10s %-20s ║%n", "Slot#", "Type", "Status", "Vehicle");
        System.out.println("╠════════════════════════════════════════════════════════╣");
        for (ParkingSlot slot : DataManager.parkingSlots) {
            String status = slot.isAvailable() ? "Available" : "Occupied";
            String vehicle = slot.isAvailable() ? "-" : slot.getVehicle().toString();
            System.out.printf("║ %-5d %-12s %-10s %-20s ║%n",
                    slot.getSlotNumber(),
                    slot.getType(),
                    status,
                    vehicle.length() > 20 ? vehicle.substring(0, 17) + "..." : vehicle);
        }
        System.out.println("╚════════════════════════════════════════════════════════╝");
    }

    // ════════════════════════════════════════════════════════════════════════
    // PARK A VEHICLE
    // ════════════════════════════════════════════════════════════════════════

    public static void parkVehicle(Scanner scanner, User user) {
        System.out.println("\n--- Park a Vehicle ---");

        System.out.print("Enter plate number: ");
        String plate = ConsoleInput.readString(scanner).toUpperCase();

        // Check if vehicle already parked
        for (Ticket t : DataManager.activeTickets) {
            if (t.getVehicle().getPlateNumber().equalsIgnoreCase(plate)) {
                System.out.println("This vehicle is already parked (Slot #" + t.getSlotNumber() + ").");
                return;
            }
        }

        System.out.println("Vehicle type:");
        System.out.println("  1. Car");
        System.out.println("  2. Bike");
        System.out.println("  3. Scooter");
        System.out.println("  4. Bicycle");
        System.out.println("  5. Van");
        System.out.println("  6. Truck");
        System.out.println("  7. Bus");
        System.out.println("  8. Electric Vehicle (EV)");
        System.out.print("Choice: ");
        int typeChoice = ConsoleInput.readInt(scanner);

        System.out.print("Brand: ");
        String brand = ConsoleInput.readString(scanner);
        System.out.print("Model: ");
        String model = ConsoleInput.readString(scanner);

        System.out.println("Color:");
        Color[] colors = Color.values();
        for (int i = 0; i < colors.length; i++) {
            System.out.println("  " + (i + 1) + ". " + colors[i]);
        }
        System.out.print("Choice: ");
        int colorChoice = ConsoleInput.readInt(scanner);
        Color color = (colorChoice >= 1 && colorChoice <= colors.length)
                ? colors[colorChoice - 1]
                : Color.BLACK;

        Vehicle vehicle = createVehicle(typeChoice, plate, user.getID(), model, brand, color);
        if (vehicle == null) {
            System.out.println("Invalid vehicle type selected.");
            return;
        }

        // Find available slot
        ParkingSlot slot = findSlot(vehicle);
        if (slot == null) {
            System.out.println("Sorry, no available parking slots for this vehicle type right now.");
            return;
        }

        // Assign slot and create ticket
        slot.setOccupied(true);
        slot.setVehicle(vehicle);
        DataManager.registeredVehicles.add(vehicle);

        Ticket ticket = new Ticket(
                DataManager.nextTicketID++,
                vehicle,
                LocalDateTime.now(),
                null,
                0.0,
                slot.getSlotNumber());
        DataManager.activeTickets.add(ticket);
        DataManager.tickets.add(ticket);

        System.out.println("\n✔ Vehicle parked successfully!");
        System.out.println("  Ticket ID : #" + ticket.getID());
        System.out.println("  Slot      : #" + slot.getSlotNumber() + " (" + slot.getType() + ")");
        System.out.println("  Entry Time: " + ticket.getEntryDate() + " " + ticket.getEntryTimeToString());
    }

    // ════════════════════════════════════════════════════════════════════════
    // CHECK OUT
    // ════════════════════════════════════════════════════════════════════════

    public static void checkOut(Scanner scanner, User user) {
        System.out.println("\n--- Check Out ---");
        System.out.print("Enter plate number: ");
        String plate = ConsoleInput.readString(scanner).toUpperCase();

        Ticket ticket = null;
        for (Ticket t : DataManager.activeTickets) {
            if (t.getVehicle().getPlateNumber().equalsIgnoreCase(plate)) {
                ticket = t;
                break;
            }
        }

        if (ticket == null) {
            System.out.println("No active parking record found for plate: " + plate);
            return;
        }

        // Set exit time and calculate fee
        LocalDateTime exitTime = LocalDateTime.now();
        ticket.setExitTime(exitTime);

        Duration duration = Duration.between(ticket.getEntryTime(), exitTime);
        // Minimum 1 minute so fee is never 0 on same-second checkout in tests
        if (duration.toMinutes() < 1)
            duration = Duration.ofMinutes(1);

        double fee = ticket.getVehicle().calculateFee(duration);
        ticket.setTotalFee(fee);

        // Free the parking slot
        for (ParkingSlot slot : DataManager.parkingSlots) {
            if (slot.getSlotNumber() == ticket.getSlotNumber()) {
                slot.setOccupied(false);
                slot.setVehicle(null);
                break;
            }
        }

        // Move from active → history
        DataManager.activeTickets.remove(ticket);
        DataManager.ticketHistory.add(ticket);

        long hours = duration.toHours();
        long minutes = duration.toMinutesPart();

        System.out.println("\n╔══ Receipt ═══════════════════════════════╗");
        System.out.printf("║  Ticket ID   : %-27s ║%n", "#" + ticket.getID());
        System.out.printf("║  Plate       : %-27s ║%n", plate);
        System.out.printf("║  Entry       : %-27s ║%n", ticket.getEntryDate() + " " + ticket.getEntryTimeToString());
        System.out.printf("║  Exit        : %-27s ║%n", ticket.getExitDate() + " " + ticket.getExitTimeToString());
        System.out.printf("║  Duration    : %-27s ║%n", hours + "h " + minutes + "m");
        System.out.printf("║  Total Fee   : $%-26.2f ║%n", fee);
        System.out.println("╚══════════════════════════════════════════╝");
    }

    // ════════════════════════════════════════════════════════════════════════
    // VIEW MY TICKETS (client)
    // ════════════════════════════════════════════════════════════════════════

    public static void viewMyTickets(Scanner scanner, User user) {
        System.out.println("\n--- My Ticket History ---");
        boolean found = false;
        for (Ticket t : DataManager.ticketHistory) {
            if (t.getVehicle().getOwnerID() == user.getID()) {
                printTicketSummary(t);
                found = true;
            }
        }
        // Also show currently active tickets
        for (Ticket t : DataManager.activeTickets) {
            if (t.getVehicle().getOwnerID() == user.getID()) {
                System.out.printf("  #%-4d  %-12s  Entry: %s %s  [ACTIVE - Slot #%d]%n",
                        t.getID(),
                        t.getVehicle().getPlateNumber(),
                        t.getEntryDate(),
                        t.getEntryTimeToString(),
                        t.getSlotNumber());
                found = true;
            }
        }
        if (!found) {
            System.out.println("No tickets found.");
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // ADMIN – VIEW ALL TICKET HISTORY
    // ════════════════════════════════════════════════════════════════════════

    public static void viewAllTicketHistory(Scanner scanner) {
        System.out.println("\n--- All Ticket History ---");
        if (DataManager.ticketHistory.isEmpty()) {
            System.out.println("No completed tickets yet.");
        }
        for (Ticket t : DataManager.ticketHistory) {
            printTicketSummary(t);
        }
        System.out.println("\n--- Currently Active ---");
        if (DataManager.activeTickets.isEmpty()) {
            System.out.println("No active tickets.");
        }
        for (Ticket t : DataManager.activeTickets) {
            System.out.printf("  #%-4d  %-12s  Entry: %s %s  [ACTIVE - Slot #%d]%n",
                    t.getID(),
                    t.getVehicle().getPlateNumber(),
                    t.getEntryDate(),
                    t.getEntryTimeToString(),
                    t.getSlotNumber());
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // ADMIN – ADD SLOT
    // ════════════════════════════════════════════════════════════════════════

    public static void addSlot(Scanner scanner) {
        System.out.println("\n--- Add Parking Slot ---");
        System.out.println("Slot type:");
        SlotType[] types = SlotType.values();
        for (int i = 0; i < types.length; i++) {
            System.out.println("  " + (i + 1) + ". " + types[i]);
        }
        System.out.print("Choice: ");
        int choice = ConsoleInput.readInt(scanner);

        if (choice < 1 || choice > types.length) {
            System.out.println("Invalid slot type.");
            return;
        }

        SlotType type = types[choice - 1];
        int newSlotNum = DataManager.parkingSlots.size() + 1;
        DataManager.parkingSlots.add(new ParkingSlot(newSlotNum, false, null, type));
        System.out.println("✔ Added new slot #" + newSlotNum + " of type " + type);
    }

    // ════════════════════════════════════════════════════════════════════════
    // ADMIN – REMOVE SLOT
    // ════════════════════════════════════════════════════════════════════════

    public static void removeSlot(Scanner scanner) {
        System.out.println("\n--- Remove Parking Slot ---");
        viewSlots(scanner);
        System.out.print("Enter slot number to remove: ");
        int num = ConsoleInput.readInt(scanner);

        ParkingSlot target = null;
        for (ParkingSlot slot : DataManager.parkingSlots) {
            if (slot.getSlotNumber() == num) {
                target = slot;
                break;
            }
        }

        if (target == null) {
            System.out.println("Slot #" + num + " not found.");
        } else if (target.isOccupied()) {
            System.out.println("Cannot remove slot #" + num + " — it is currently occupied.");
        } else {
            DataManager.parkingSlots.remove(target);
            System.out.println("✔ Slot #" + num + " removed.");
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // ADMIN – VIEW ALL USERS
    // ════════════════════════════════════════════════════════════════════════

    public static void viewAllUsers(Scanner scanner) {
        System.out.println("\n--- All Users ---");
        System.out.printf("%-5s %-20s %-30s %-8s%n", "ID", "Name", "Email", "Role");
        System.out.println("-".repeat(65));
        for (model.User u : DataManager.users) {
            String role = (u instanceof model.Admin) ? "Admin" : "Client";
            System.out.printf("%-5d %-20s %-30s %-8s%n",
                    u.getID(), u.getFullName(), u.getEmail(), role);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // PRIVATE HELPERS
    // ════════════════════════════════════════════════════════════════════════

    private static Vehicle createVehicle(int typeChoice, String plate, int ownerID,
            String model, String brand, Color color) {
        switch (typeChoice) {
            case 1:
                return new Car(plate, ownerID, model, brand, color);
            case 2:
                return new Bike(plate, ownerID, model, brand, color);
            case 3:
                return new Scooter(plate, ownerID, model, brand, color);
            case 4:
                return new Bicycle(plate, ownerID, model, brand, color);
            case 5:
                return new Van(plate, ownerID, model, brand, color);
            case 6:
                return new Truck(plate, ownerID, model, brand, color);
            case 7:
                return new Bus(plate, ownerID, model, brand, color);
            case 8:
                return new EV(plate, ownerID, model, brand, color);
            default:
                return null;
        }
    }

    private static ParkingSlot findSlot(Vehicle vehicle) {
        SlotType[] preferred;
        if (vehicle instanceof Car)
            preferred = new SlotType[] { SlotType.COMPACT, SlotType.LARGE };
        else if (vehicle instanceof EV)
            preferred = new SlotType[] { SlotType.ELECTRIC, SlotType.COMPACT, SlotType.LARGE };
        else if (vehicle instanceof Bike || vehicle instanceof Scooter)
            preferred = new SlotType[] { SlotType.BIKE };
        else if (vehicle instanceof Bicycle)
            preferred = new SlotType[] { SlotType.Bicycle };
        else
            preferred = new SlotType[] { SlotType.LARGE };

        for (SlotType t : preferred) {
            for (ParkingSlot slot : DataManager.parkingSlots) {
                if (slot.getType() == t && slot.isAvailable()) {
                    return slot;
                }
            }
        }
        return null;
    }

    private static void printTicketSummary(Ticket t) {
        System.out.printf("  #%-4d  %-12s  Entry: %s %s  Exit: %s %s  Fee: $%.2f%n",
                t.getID(),
                t.getVehicle().getPlateNumber(),
                t.getEntryDate(),
                t.getEntryTimeToString(),
                t.getExitDate(),
                t.getExitTimeToString(),
                t.getTotalFee());
    }
}
