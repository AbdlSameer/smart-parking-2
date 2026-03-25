import java.util.Scanner;
import cli.NavigationHandler;
import storage.DataManager;

public class Main {
    public static void main(String[] args) throws Exception {
        DataManager.seedData();

        boolean webMode = args.length > 0 && args[0].equalsIgnoreCase("--web");

        if (webMode) {
            // Start the HTTP server; serve frontend from web/ directory
            server.ParkingServer.start();
            // Keep the main thread alive
            Thread.currentThread().join();
        } else {
            // Original CLI mode
            System.out.println("\nDefault admin credentials:");
            System.out.println("  Email   : admin@park.com");
            System.out.println("  Password: admin123");
            System.out.println("  (Tip: run with --web to start the web server)\n");
            Scanner scanner = new Scanner(System.in);
            NavigationHandler.welcome(scanner);
            scanner.close();
        }
    }
}
