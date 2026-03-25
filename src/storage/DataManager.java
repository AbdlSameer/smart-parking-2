package storage;

import java.util.ArrayList;
import model.Admin;
import model.ParkingSlot;
import model.SlotType;
import model.Ticket;
import model.User;
import model.Vehicle;

public class DataManager {

    public static ArrayList<ParkingSlot> parkingSlots = new ArrayList<>();
    public static ArrayList<Ticket> tickets = new ArrayList<>();
    public static ArrayList<Ticket> ticketHistory = new ArrayList<>();
    public static ArrayList<Ticket> activeTickets = new ArrayList<>();
    public static ArrayList<Vehicle> registeredVehicles = new ArrayList<>();
    public static ArrayList<User> users = new ArrayList<>();

    // Auto-increment IDs
    public static int nextUserID = 1;
    public static int nextTicketID = 1;

    /**
     * Seeds the system with initial data:
     * - A default admin account
     * - A set of parking slots of various types
     */
    public static void seedData() {
        // Default admin
        Admin admin = new Admin(nextUserID++, "Admin", "User", "admin@park.com", "admin123");
        users.add(admin);

        // Parking slots: 5 COMPACT, 3 LARGE, 3 BIKE, 2 BICYCLE, 2 ELECTRIC
        int slotNum = 1;
        for (int i = 0; i < 5; i++) {
            parkingSlots.add(new ParkingSlot(slotNum++, false, null, SlotType.COMPACT));
        }
        for (int i = 0; i < 3; i++) {
            parkingSlots.add(new ParkingSlot(slotNum++, false, null, SlotType.LARGE));
        }
        for (int i = 0; i < 3; i++) {
            parkingSlots.add(new ParkingSlot(slotNum++, false, null, SlotType.BIKE));
        }
        for (int i = 0; i < 2; i++) {
            parkingSlots.add(new ParkingSlot(slotNum++, false, null, SlotType.Bicycle));
        }
        for (int i = 0; i < 2; i++) {
            parkingSlots.add(new ParkingSlot(slotNum++, false, null, SlotType.ELECTRIC));
        }

        System.out.println(
                "[System] Data seeded: " + users.size() + " user(s), " + parkingSlots.size() + " parking slot(s).");
    }
}
