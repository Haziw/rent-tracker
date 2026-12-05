package my.um.wix1002.rentTracker;

import java.util.Scanner;

/**
 * Console text menu using Scanner to interact with Rent Tracker without requiring passwords.
 */
public class TextMenu {
    private final RentalManager rentalManager;
    private final FileStorage fileStorage;
    private final AIHelper aiHelper;

    public TextMenu(RentalManager rentalManager, FileStorage fileStorage, AIHelper aiHelper) {
        this.rentalManager = rentalManager;
        this.fileStorage = fileStorage;
        this.aiHelper = aiHelper;
    }

    public void start() {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        while (running) {
            System.out.println("\n=== RENT TRACKER TEXT MENU ===");
            System.out.println("1. List all units");
            System.out.println("2. Add House unit");
            System.out.println("3. Add Apartment unit");
            System.out.println("4. View unit details");
            System.out.println("5. Ask AI");
            System.out.println("6. Save data");
            System.out.println("0. Exit");
            System.out.print("Choose option: ");

            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1":
                    listUnits();
                    break;
                case "2":
                    addUnitFromConsole(scanner, true);
                    break;
                case "3":
                    addUnitFromConsole(scanner, false);
                    break;
                case "4":
                    viewUnitById(scanner);
                    break;
                case "5":
                    askAiFromConsole(scanner);
                    break;
                case "6":
                    saveDataSafely();
                    break;
                case "0":
                    saveDataSafely();
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice. Please enter a valid menu option.");
                    break;
            }
        }
    }

    private void listUnits() {
        Property[] units = rentalManager.getUnits();
        int count = rentalManager.getUnitCount();
        if (units == null || count == 0) {
            System.out.println("No rental units found.");
            return;
        }
        for (int i = 0; i < count; i++) {
            if (units[i] != null) {
                System.out.println((i + 1) + ". " + units[i].getSummary());
            }
        }
    }

    private void addUnitFromConsole(Scanner scanner, boolean isHouse) {
        try {
            System.out.print("Enter unit ID: ");
            String unitId = scanner.nextLine().trim();

            System.out.print("Enter tenant name: ");
            String tenantName = scanner.nextLine().trim();

            System.out.print("Enter monthly rent (RM): ");
            String rentInput = scanner.nextLine().trim();
            double rent = Double.parseDouble(rentInput);

            // Default internal access key for text mode without prompting user password
            Property unit = isHouse
                    ? new House(unitId, "0000", rent, tenantName)
                    : new Apartment(unitId, "0000", rent, tenantName);

            rentalManager.addUnit(unit);
            saveDataSafely();
            System.out.println("Unit added: " + unit.getSummary());
        } catch (NumberFormatException ex) {
            System.out.println("Invalid number format for monthly rent.");
        } catch (Exception ex) {
            System.out.println("Could not add unit: " + ex.getMessage());
        }
    }

    private void viewUnitById(Scanner scanner) {
        System.out.print("Enter unit ID to inspect: ");
        String unitId = scanner.nextLine().trim();
        Property found = rentalManager.findUnitById(unitId);
        if (found == null) {
            System.out.println("Unit not found: " + unitId);
            return;
        }
        System.out.println(found.getSummary());
        System.out.println("Payment records: " + found.getPaymentCount());
    }

    private void askAiFromConsole(Scanner scanner) {
        System.out.print("Enter unit ID for context (or leave blank for general): ");
        String unitId = scanner.nextLine().trim();
        Property unit = unitId.isEmpty() ? null : rentalManager.findUnitById(unitId);

        System.out.print("Enter your question: ");
        String question = scanner.nextLine().trim();

        String fullPrompt = (unit == null)
                ? question
                : "Context -> " + unit.getSummary() + " | Question -> " + question;

        String output;
        try {
            output = aiHelper.ask(fullPrompt);
        } catch (AIServiceException ex) {
            output = (unit != null)
                    ? "Fallback summary (" + ex.getMessage() + "): " + unit.getSummary()
                    : "Fallback notice (" + ex.getMessage() + "): AI service unavailable. Total units: "
                      + rentalManager.getUnitCount();
        }
        System.out.println("\nAI Response:\n" + output);
        if (aiHelper != null) {
            aiHelper.logReply(unitId, question, output);
        }
    }

    private void saveDataSafely() {
        try {
            fileStorage.saveUnits(rentalManager.getUnits());
            System.out.println("Data saved.");
        } catch (Exception ex) {
            System.out.println("Failed to save data: " + ex.getMessage());
        }
    }
}