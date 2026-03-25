package util;

import java.util.Scanner;

public class ConsoleInput {

    // ── Single-argument overloads (used throughout the codebase) ──────────────

    public static String readString(Scanner scanner) {
        return scanner.nextLine().trim();
    }

    public static int readInt(Scanner scanner) {
        int value = 0;
        boolean valid = false;
        while (!valid) {
            try {
                String input = scanner.nextLine().trim();
                value = Integer.parseInt(input);
                valid = true;
            } catch (Exception e) {
                System.out.print("Invalid input. Please enter a valid integer: ");
            }
        }
        return value;
    }

    public static double readDouble(Scanner scanner) {
        double value = 0;
        boolean valid = false;
        while (!valid) {
            try {
                String input = scanner.nextLine().trim();
                value = Double.parseDouble(input);
                valid = true;
            } catch (Exception e) {
                System.out.print("Invalid input. Please enter a valid number: ");
            }
        }
        return value;
    }

    // ── Two-argument overloads (with prompt, for future use) ─────────────────

    public static String readString(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return readString(scanner);
    }

    public static int readInt(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return readInt(scanner);
    }

    public static double readDouble(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return readDouble(scanner);
    }

    public static String readLineString(Scanner scanner, String prompt) {
        System.out.print(prompt);
        String line;
        do {
            line = scanner.nextLine().trim();
        } while (line.isEmpty());
        return line;
    }
}
