package cli;

import java.util.Scanner;
import model.Admin;
import model.User;
import util.ConsoleInput;

public class NavigationHandler {

    // ── Welcome / entry screen ────────────────────────────────────────────────

    public static void welcome(Scanner scanner) {
        System.out.println("\n========================================");
        System.out.println("   Smart Parking Management System");
        System.out.println("========================================");
        System.out.println("1. Login");
        System.out.println("2. Create New Account");
        System.out.println("3. Exit");
        System.out.print("Choice: ");

        int input = ConsoleInput.readInt(scanner);
        switch (input) {
            case 1:
                Auth.login(scanner);
                break;
            case 2:
                Auth.createNewAccount(scanner);
                welcome(scanner); // return to welcome after account creation
                break;
            case 3:
                exit();
                break;
            default:
                System.out.println("Invalid option. Please try again.");
                welcome(scanner);
        }
    }

    // ── Post-login menu (role-aware) ──────────────────────────────────────────

    public static void showMenu(Scanner scanner, User user) {
        boolean isAdmin = user instanceof Admin;

        System.out.println("\n========================================");
        System.out.println("  Logged in as: " + user.getFullName()
                + " [" + (isAdmin ? "Admin" : "Client") + "]");
        System.out.println("========================================");

        if (isAdmin) {
            showAdminMenu(scanner, user);
        } else {
            showClientMenu(scanner, user);
        }
    }

    // ── Client menu ───────────────────────────────────────────────────────────

    private static void showClientMenu(Scanner scanner, User user) {
        System.out.println("1. View Available Parking Slots");
        System.out.println("2. Park My Vehicle");
        System.out.println("3. Check Out");
        System.out.println("4. View My Ticket History");
        System.out.println("5. Logout");
        System.out.print("Choice: ");

        int input = ConsoleInput.readInt(scanner);
        switch (input) {
            case 1:
                ParkingService.viewSlots(scanner);
                break;
            case 2:
                ParkingService.parkVehicle(scanner, user);
                break;
            case 3:
                ParkingService.checkOut(scanner, user);
                break;
            case 4:
                ParkingService.viewMyTickets(scanner, user);
                break;
            case 5:
                System.out.println("Logging out...");
                welcome(scanner);
                return;
            default:
                System.out.println("Invalid option. Please try again.");
        }
        // Loop back to the client menu
        showClientMenu(scanner, user);
    }

    // ── Admin menu ────────────────────────────────────────────────────────────

    private static void showAdminMenu(Scanner scanner, User user) {
        System.out.println("1. View All Parking Slots");
        System.out.println("2. Park a Vehicle");
        System.out.println("3. Check Out a Vehicle");
        System.out.println("4. View All Tickets (History)");
        System.out.println("5. Add Parking Slot");
        System.out.println("6. Remove Parking Slot");
        System.out.println("7. View All Users");
        System.out.println("8. Logout");
        System.out.print("Choice: ");

        int input = ConsoleInput.readInt(scanner);
        switch (input) {
            case 1:
                ParkingService.viewSlots(scanner);
                break;
            case 2:
                ParkingService.parkVehicle(scanner, user);
                break;
            case 3:
                ParkingService.checkOut(scanner, user);
                break;
            case 4:
                ParkingService.viewAllTicketHistory(scanner);
                break;
            case 5:
                ParkingService.addSlot(scanner);
                break;
            case 6:
                ParkingService.removeSlot(scanner);
                break;
            case 7:
                ParkingService.viewAllUsers(scanner);
                break;
            case 8:
                System.out.println("Logging out...");
                welcome(scanner);
                return;
            default:
                System.out.println("Invalid option. Please try again.");
        }
        // Loop back to the admin menu
        showAdminMenu(scanner, user);
    }

    // ── Exit ──────────────────────────────────────────────────────────────────

    public static void exit() {
        System.out.println("\nThank you for using the Smart Parking Management System. Goodbye!");
        System.exit(0);
    }
}
