package my.um.wix1002.rentTracker;

import java.util.Scanner;

public class TextMenu {

    private final Scanner scanner;

    public TextMenu(Scanner scanner) {
        this.scanner = scanner;
    }

    public int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine();
            try {
                return Integer.parseInt(line.trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid integer.");
            }
        }
    }

    public double readDouble(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine();
            try {
                return Double.parseDouble(line.trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }

    public String readNonEmptyString(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine();
            if (line != null && !line.trim().isEmpty()) {
                return line.trim();
            }
            System.out.println("Input cannot be empty. Please try again.");
        }
    }

    public void printMainMenu() {
        System.out.println("\n=== RENT TRACKER MENU ===");
        System.out.println("1. Add Property");
        System.out.println("2. List All Properties");
        System.out.println("3. Record Rent Payment");
        System.out.println("4. View Payment History");
        System.out.println("5. Save Data");
        System.out.println("6. Ask AI Assistant");
        System.out.println("0. Exit");
    }
}