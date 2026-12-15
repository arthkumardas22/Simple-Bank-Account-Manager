import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Coordinates bank account operations, sorting, searching, and transfers
 * backed by an {@link AccountList}.
 */
public class BankManager {
    private final AccountList accounts = new AccountList();

    public boolean createAccount(long number, String name, BigDecimal opening) {
        if (accounts.searchByNumber(number) != null)
            throw new IllegalArgumentException("Account number " + number + " already exists.");
        accounts.insertAtEnd(new BankAccount(number, name, opening));
        return true;
    }

    public BankAccount find(long number) {
        return accounts.searchByNumber(number);
    }

    /** Returns all accounts whose holder name contains {@code query} (case-insensitive). */
    public BankAccount[] searchByName(String query) {
        if (query == null || query.trim().isEmpty())
            throw new IllegalArgumentException("Search query cannot be empty.");
        String needle = query.trim().toLowerCase(Locale.ROOT);
        List<BankAccount> matches = new ArrayList<>();
        for (BankAccount account : accounts.toArray()) {
            if (account.getHolderName().toLowerCase(Locale.ROOT).contains(needle)) {
                matches.add(account);
            }
        }
        return matches.toArray(new BankAccount[0]);
    }

    public BigDecimal deposit(long number, BigDecimal amount) {
        BankAccount account = requireAccount(number);
        account.deposit(amount);
        return account.getBalance();
    }

    public BigDecimal withdraw(long number, BigDecimal amount) {
        BankAccount account = requireAccount(number);
        account.withdraw(amount);
        return account.getBalance();
    }

    /** Atomically transfers {@code amount} from one account to another. */
    public void transfer(long fromNumber, long toNumber, BigDecimal amount) {
        if (fromNumber == toNumber)
            throw new IllegalArgumentException("Source and destination accounts must be different.");
        BankAccount source = find(fromNumber);
        if (source == null) throw new IllegalArgumentException("Source account not found.");
        BankAccount destination = find(toNumber);
        if (destination == null) throw new IllegalArgumentException("Destination account not found.");

        BigDecimal normalized = BankAccount.normalizeTransactionAmount(amount);
        source.withdraw(normalized);
        destination.deposit(normalized);
    }

    public BigDecimal balance(long number) {
        return requireAccount(number).getBalance();
    }

    /** Returns the sum of all account balances formatted to 2 decimal places. */
    public BigDecimal totalBalance() {
        BigDecimal total = BigDecimal.ZERO;
        for (BankAccount account : accounts.toArray()) {
            total = total.add(account.getBalance());
        }
        return BankAccount.money(total);
    }

    public void updateName(long number, String name) {
        requireAccount(number).setHolderName(name);
    }

    public boolean closeAccount(long number) {
        return accounts.deleteByNumber(number);
    }

    public BankAccount[] listAccounts() {
        return accounts.toArray();
    }

    public int size() { return accounts.size(); }

    public void sortAccounts(int choice) {
        Comparator<BankAccount> comparator = comparatorFor(choice);
        accounts.sort(comparator);
    }

    public BankAccount binarySearchByNumber(long number) {
        BankAccount[] snapshot = accounts.toArray();
        Comparator<BankAccount> byNumber = Comparator.comparingLong(BankAccount::getAccountNumber);
        accounts.insertionSort(snapshot, byNumber);

        int low = 0, high = snapshot.length - 1;
        while (low <= high) {
            int mid = low + (high - low) / 2;
            long current = snapshot[mid].getAccountNumber();
            if (current == number) return snapshot[mid];
            if (current < number) low = mid + 1;
            else high = mid - 1;
        }
        return null;
    }

    public void insertionSortSnapshot(BankAccount[] snapshot, int choice) {
        accounts.insertionSort(snapshot, comparatorFor(choice));
    }

    public void loadAccounts(BankAccount[] loaded) {
        if (loaded == null) return;
        for (BankAccount account : loaded) {
            if (account != null && find(account.getAccountNumber()) == null) accounts.insertAtEnd(account);
        }
    }

    private BankAccount requireAccount(long number) {
        BankAccount account = find(number);
        if (account == null) throw new IllegalArgumentException("Account not found.");
        return account;
    }

    private Comparator<BankAccount> comparatorFor(int choice) {
        return switch (choice) {
            case 1 -> Comparator.comparingLong(BankAccount::getAccountNumber);
            case 2 -> Comparator.comparing(BankAccount::getHolderName, String.CASE_INSENSITIVE_ORDER)
                    .thenComparingLong(BankAccount::getAccountNumber);
            case 3 -> Comparator.comparing(BankAccount::getBalance)
                    .thenComparingLong(BankAccount::getAccountNumber);
            default -> throw new IllegalArgumentException("Invalid sorting option.");
        };
    }
}
