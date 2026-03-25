package cli;

import java.util.Scanner;
import model.Admin;
import model.Client;
import model.User;
import storage.DataManager;
import util.ConsoleInput;

public class Auth {

    public static void login(Scanner s) {
        System.out.println("\n--- Login ---");
        System.out.print("Email: ");
        String email = ConsoleInput.readString(s);
        System.out.print("Password: ");
        String password = ConsoleInput.readString(s);

        User user = null;
        for (User u : DataManager.users) {
            if (u.getEmail().equals(email) && u.getPassword().equals(password)) {
                user = u;
                break;
            }
        }

        if (user != null) {
            System.out.println("\nLogin successful! Welcome, " + user.getFullName() + "!");
            NavigationHandler.showMenu(s, user);
        } else {
            System.out.println("Invalid email or password. Please try again.");
            login(s);
        }
    }

    public static void createNewAccount(Scanner s) {
        System.out.println("\n--- Create New Account ---");

        System.out.print("First name: ");
        String firstName = ConsoleInput.readString(s);

        System.out.print("Last name: ");
        String lastName = ConsoleInput.readString(s);

        System.out.print("Email: ");
        String email = ConsoleInput.readString(s);

        // Check if email already taken
        for (User u : DataManager.users) {
            if (u.getEmail().equalsIgnoreCase(email)) {
                System.out.println("An account with that email already exists.");
                return;
            }
        }

        // Password with confirmation — variables declared OUTSIDE the loop
        String password = "";
        String confirmPassword = "";
        do {
            System.out.print("Password: ");
            password = ConsoleInput.readString(s);
            System.out.print("Confirm password: ");
            confirmPassword = ConsoleInput.readString(s);
            if (!password.equals(confirmPassword)) {
                System.out.println("Passwords do not match. Please try again.");
            }
        } while (!password.equals(confirmPassword));

        System.out.println("Account type:");
        System.out.println("  1. Client");
        System.out.println("  2. Admin");
        System.out.print("Choice: ");
        int accountType = ConsoleInput.readInt(s);

        int newID = DataManager.nextUserID++;
        User newUser;
        if (accountType == 2) {
            newUser = new Admin(newID, firstName, lastName, email, password);
        } else {
            newUser = new Client(newID, firstName, lastName, email, password);
        }

        DataManager.users.add(newUser);
        System.out.println("Account created successfully! You can now log in.");
    }
}