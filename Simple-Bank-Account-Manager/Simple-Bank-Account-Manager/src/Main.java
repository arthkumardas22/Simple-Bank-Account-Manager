import java.math.BigDecimal;
import java.util.Scanner;

/**
 * Console-based menu interface for {@link BankManager} and {@link FileStorage}.
 */
public class Main {
    private static final Scanner INPUT = new Scanner(System.in);
    private static final BankManager BANK = new BankManager();
    private static final FileStorage STORAGE = new FileStorage("data/accounts.txt");

    public static void main(String[] args) {
        try {
            BANK.loadAccounts(STORAGE.load());
            System.out.println("Loaded " + BANK.size() + " account(s).");
        } catch (Exception e) {
            System.out.println("Could not load saved accounts: " + e.getMessage());
        }

        boolean running = true;
        try {
            while (running) {
                showMenu();
                int choice = readInt("Enter choice: ");
                try {
                    switch (choice) {
                        case 1 -> create();
                        case 2 -> deposit();
                        case 3 -> withdraw();
                        case 4 -> showBalance();
                        case 5 -> search();
                        case 6 -> updateName();
                        case 7 -> closeAccount();
                        case 8 -> list();
                        case 9 -> sort();
                        case 10 -> transfer();
                        case 11 -> searchByName();
                        case 0 -> {
                            STORAGE.save(BANK.listAccounts());
                            System.out.println("Accounts saved. Goodbye!");
                            running = false;
                        }
                        default -> System.out.println("Invalid menu choice.");
                    }
                } catch (EndOfInputException e) {
                    throw e;
                } catch (Exception e) {
                    System.out.println("Error: " + e.getMessage());
                }
                System.out.println();
            }
        } catch (EndOfInputException e) {
            System.out.println("\nInput closed. Exiting without saving.");
        }
    }

    private static void showMenu() {
        System.out.println("===== SIMPLE BANK ACCOUNT MANAGER =====");
        System.out.println("1. Create account       2. Deposit");
        System.out.println("3. Withdraw             4. Show balance");
        System.out.println("5. Search account       6. Update name");
        System.out.println("7. Close account        8. List accounts");
        System.out.println("9. Sort accounts       10. Transfer");
        System.out.println("11. Search by name      0. Save and Exit");
    }

    private static void create() {
        long number = readLong("Account number: ");
        if (number <= 0) throw new IllegalArgumentException("Account number must be positive.");
        if (BANK.find(number) != null)
            throw new IllegalArgumentException("Account number " + number + " already exists.");
        String name = readText("Holder name: ");
        if (name.isEmpty()) throw new IllegalArgumentException("Name cannot be empty.");
        BigDecimal opening = readMoney("Opening balance: ");
        BANK.createAccount(number, name, opening);
        System.out.println("Account created successfully.");
    }

    private static void deposit() {
        long number = requireExistingNumber("Account number: ");
        BigDecimal balance = BANK.deposit(number, readMoney("Amount to deposit: "));
        System.out.println("Deposit successful. New balance: " + balance.toPlainString());
    }

    private static void withdraw() {
        long number = requireExistingNumber("Account number: ");
        BigDecimal balance = BANK.withdraw(number, readMoney("Amount to withdraw: "));
        System.out.println("Withdrawal successful. New balance: " + balance.toPlainString());
    }

    private static void transfer() {
        long from = requireExistingNumber("From account number: ");
        long to = requireExistingNumber("To account number: ");
        if (from == to) throw new IllegalArgumentException("Source and destination accounts must be different.");
        BigDecimal amount = readMoney("Amount to transfer: ");
        BANK.transfer(from, to, amount);
        System.out.println("Transfer successful.");
        System.out.println("Source balance: " + BANK.balance(from).toPlainString()
                + " | Destination balance: " + BANK.balance(to).toPlainString());
    }

    private static void showBalance() {
        System.out.println("Balance: " + BANK.balance(readLong("Account number: ")).toPlainString());
    }

    private static void search() {
        BankAccount account = BANK.binarySearchByNumber(readLong("Account number: "));
        printAccount(account);
    }

    private static void searchByName() {
        BankAccount[] matches = BANK.searchByName(readText("Holder name query: "));
        if (matches.length == 0) {
            System.out.println("No matching accounts found.");
            return;
        }
        printTable(matches, false);
    }

    private static void updateName() {
        long number = requireExistingNumber("Account number: ");
        BANK.updateName(number, readText("New holder name: "));
        System.out.println("Account holder name updated.");
    }

    private static void closeAccount() {
        if (BANK.closeAccount(readLong("Account number: ")))
            System.out.println("Account closed successfully.");
        else
            System.out.println("Account not found.");
    }

    private static void list() {
        BankAccount[] accounts = BANK.listAccounts();
        if (accounts.length == 0) {
            System.out.println("No accounts to display.");
            return;
        }
        printTable(accounts, true);
    }

    private static void sort() {
        System.out.println("1. Account number  2. Name  3. Balance");
        BANK.sortAccounts(readInt("Sort option: "));
        System.out.println("Accounts sorted in ascending order.");
        list();
    }

    private static void printAccount(BankAccount account) {
        if (account == null) System.out.println("Account not found.");
        else printTable(new BankAccount[]{account}, false);
    }

    private static void printTable(BankAccount[] accounts, boolean showSummary) {
        System.out.printf("%-14s %-24s %12s%n", "ACCOUNT NO.", "HOLDER NAME", "BALANCE");
        for (BankAccount account : accounts) System.out.println(account);
        if (showSummary) {
            System.out.printf("Total: %d account(s) | Combined balance: %s%n",
                    BANK.size(), BANK.totalBalance().toPlainString());
        }
    }

    private static long requireExistingNumber(String prompt) {
        long number = readLong(prompt);
        if (BANK.find(number) == null) throw new IllegalArgumentException("Account not found.");
        return number;
    }

    private static int readInt(String prompt) {
        while (true) {
            try { return Integer.parseInt(readText(prompt)); }
            catch (NumberFormatException e) { System.out.println("Enter a valid whole number."); }
        }
    }

    private static long readLong(String prompt) {
        while (true) {
            try { return Long.parseLong(readText(prompt)); }
            catch (NumberFormatException e) { System.out.println("Enter a valid account number."); }
        }
    }

    private static BigDecimal readMoney(String prompt) {
        while (true) {
            try { return new BigDecimal(readText(prompt)); }
            catch (NumberFormatException e) { System.out.println("Enter a valid amount, e.g. 2500.50."); }
        }
    }

    private static String readText(String prompt) {
        System.out.print(prompt);
        if (!INPUT.hasNextLine()) throw new EndOfInputException();
        return INPUT.nextLine().trim();
    }

    private static final class EndOfInputException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
