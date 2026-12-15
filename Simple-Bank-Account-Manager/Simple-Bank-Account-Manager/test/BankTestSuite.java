import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

/**
 * Self-contained unit and integration test suite for Simple Bank Account Manager.
 */
public class BankTestSuite {
    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
        } else {
            failed++;
            System.err.println("FAIL: " + name);
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static void checkThrows(String name, Class<? extends Throwable> expected, ThrowingRunnable action) {
        try {
            action.run();
            failed++;
            System.err.println("FAIL (no exception): " + name);
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                passed++;
            } else {
                failed++;
                System.err.println("FAIL (wrong exception " + t.getClass().getName() + "): " + name);
            }
        }
    }

    public static void main(String[] args) throws Exception {
        testBankAccount();
        testAccountList();
        testBankManager();
        testFileStorage();

        System.out.println("BankTestSuite: " + passed + " passed, " + failed + " failed.");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testBankAccount() {
        BankAccount acc = new BankAccount(1001L, "  Alice Smith  ", new BigDecimal("100.555"));
        check("accountNumber", acc.getAccountNumber() == 1001L);
        check("trimmed holderName", "Alice Smith".equals(acc.getHolderName()));
        check("HALF_UP rounding on opening", new BigDecimal("100.56").compareTo(acc.getBalance()) == 0);

        acc.deposit(new BigDecimal("50.104"));
        check("deposit rounding", new BigDecimal("150.66").compareTo(acc.getBalance()) == 0);

        acc.withdraw(new BigDecimal("150.66"));
        check("withdraw exact full balance", BigDecimal.ZERO.compareTo(acc.getBalance()) == 0);

        acc.deposit(new BigDecimal("10.00"));
        acc.withdraw(new BigDecimal("0.005"));
        check("withdraw 0.005 rounds to 0.01", new BigDecimal("9.99").compareTo(acc.getBalance()) == 0);
        acc.withdraw(new BigDecimal("9.99"));

        acc.setHolderName("  Bob  ");
        check("update holderName trims", "Bob".equals(acc.getHolderName()));

        BankAccount sameId = new BankAccount(1001L, "Other", BigDecimal.ZERO);
        BankAccount diffId = new BankAccount(1002L, "Bob", BigDecimal.ZERO);
        check("equals by accountNumber", acc.equals(sameId) && !acc.equals(diffId));
        check("hashCode consistent with equals", acc.hashCode() == sameId.hashCode());

        checkThrows("non-positive account number (0)", IllegalArgumentException.class,
                () -> new BankAccount(0, "Test", BigDecimal.TEN));
        checkThrows("negative account number", IllegalArgumentException.class,
                () -> new BankAccount(-5, "Test", BigDecimal.TEN));
        checkThrows("empty name", IllegalArgumentException.class,
                () -> new BankAccount(1, "   ", BigDecimal.TEN));
        checkThrows("null name", IllegalArgumentException.class,
                () -> new BankAccount(1, null, BigDecimal.TEN));
        checkThrows("negative opening balance", IllegalArgumentException.class,
                () -> new BankAccount(1, "Test", new BigDecimal("-0.01")));
        checkThrows("null opening balance", IllegalArgumentException.class,
                () -> new BankAccount(1, "Test", null));
        checkThrows("deposit zero", IllegalArgumentException.class,
                () -> acc.deposit(BigDecimal.ZERO));
        checkThrows("deposit sub-cent 0.004", IllegalArgumentException.class,
                () -> acc.deposit(new BigDecimal("0.004")));
        checkThrows("deposit negative", IllegalArgumentException.class,
                () -> acc.deposit(new BigDecimal("-1")));
        checkThrows("withdraw zero", IllegalArgumentException.class,
                () -> acc.withdraw(BigDecimal.ZERO));
        checkThrows("withdraw sub-cent 0.004", IllegalArgumentException.class,
                () -> acc.withdraw(new BigDecimal("0.004")));
        checkThrows("withdraw overdraft", IllegalArgumentException.class,
                () -> acc.withdraw(new BigDecimal("0.01")));
        checkThrows("set empty name", IllegalArgumentException.class,
                () -> acc.setHolderName(" "));
    }

    private static void testAccountList() {
        AccountList list = new AccountList();
        check("initial empty", list.isEmpty() && list.size() == 0);
        check("delete on empty returns false", !list.deleteByNumber(1));
        check("search on empty returns null", list.searchByNumber(1) == null);

        BankAccount a3 = new BankAccount(30, "Charlie", new BigDecimal("300"));
        BankAccount a1 = new BankAccount(10, "alice", new BigDecimal("100"));
        BankAccount a2 = new BankAccount(20, "Bob", new BigDecimal("200"));
        BankAccount a4 = new BankAccount(40, "Diana", new BigDecimal("50"));

        list.insertAtEnd(a3);
        list.insertAtEnd(a1);
        list.insertAtEnd(a2);
        list.insertAtEnd(a4);
        check("size after 4 inserts", list.size() == 4 && !list.isEmpty());
        check("search existing", list.searchByNumber(20) == a2);
        check("search missing", list.searchByNumber(99) == null);

        // Sort updates both head and tail; verify subsequent insertAtEnd appends at the new tail.
        list.sort(Comparator.comparingLong(BankAccount::getAccountNumber));
        BankAccount a5 = new BankAccount(50, "Eve", new BigDecimal("500"));
        list.insertAtEnd(a5);
        BankAccount[] afterSortAndAppend = list.toArray();
        check("mergeSort + tail pointer append", afterSortAndAppend.length == 5
                && afterSortAndAppend[0].getAccountNumber() == 10
                && afterSortAndAppend[1].getAccountNumber() == 20
                && afterSortAndAppend[2].getAccountNumber() == 30
                && afterSortAndAppend[3].getAccountNumber() == 40
                && afterSortAndAppend[4].getAccountNumber() == 50);

        // Delete tail (50), then append 60 to verify tail updated properly on tail deletion.
        check("delete tail (50)", list.deleteByNumber(50) && list.size() == 4);
        list.insertAtEnd(new BankAccount(60, "Frank", new BigDecimal("600")));
        BankAccount[] afterTailDelete = list.toArray();
        check("append after tail deletion", afterTailDelete.length == 5 && afterTailDelete[4].getAccountNumber() == 60);
        check("cleanup 60", list.deleteByNumber(60) && list.size() == 4);

        // Insertion sort on snapshot by balance
        BankAccount[] snap = list.toArray();
        list.insertionSort(snap, Comparator.comparing(BankAccount::getBalance));
        check("insertionSort by balance", snap[0].getAccountNumber() == 40
                && snap[1].getAccountNumber() == 10
                && snap[2].getAccountNumber() == 20
                && snap[3].getAccountNumber() == 30);

        // Delete middle, head, tail, last remaining, then re-insert
        check("delete middle (20)", list.deleteByNumber(20) && list.size() == 3);
        check("delete head (10)", list.deleteByNumber(10) && list.size() == 2);
        check("delete tail (40)", list.deleteByNumber(40) && list.size() == 1);
        check("delete missing (999)", !list.deleteByNumber(999) && list.size() == 1);
        check("delete last remaining (30)", list.deleteByNumber(30) && list.isEmpty() && list.size() == 0);

        list.insertAtEnd(a1);
        check("re-insert after emptying", list.size() == 1 && list.toArray()[0] == a1);
        list.clear();
        check("clear empties list", list.isEmpty() && list.size() == 0);

        checkThrows("insert null account", IllegalArgumentException.class, () -> list.insertAtEnd(null));
        checkThrows("sort null comparator", IllegalArgumentException.class, () -> list.sort(null));
        checkThrows("insertionSort null array", IllegalArgumentException.class,
                () -> list.insertionSort(null, Comparator.comparingLong(BankAccount::getAccountNumber)));
    }

    private static void testBankManager() {
        BankManager mgr = new BankManager();
        check("create account", mgr.createAccount(102, "zoe", new BigDecimal("250")));
        check("create account 2", mgr.createAccount(101, "Adam", new BigDecimal("500")));
        check("create account 3", mgr.createAccount(103, "bob", new BigDecimal("100")));
        checkThrows("duplicate account", IllegalArgumentException.class,
                () -> mgr.createAccount(101, "Other", BigDecimal.ONE));

        check("deposit returns new balance",
                new BigDecimal("300.00").compareTo(mgr.deposit(102, new BigDecimal("50"))) == 0);
        check("withdraw returns new balance",
                new BigDecimal("400.00").compareTo(mgr.withdraw(101, new BigDecimal("100"))) == 0);
        check("balance query",
                new BigDecimal("400.00").compareTo(mgr.balance(101)) == 0);

        // Transfer tests
        mgr.transfer(101, 103, new BigDecimal("150.25"));
        check("transfer source debited",
                new BigDecimal("249.75").compareTo(mgr.balance(101)) == 0);
        check("transfer destination credited",
                new BigDecimal("250.25").compareTo(mgr.balance(103)) == 0);
        check("totalBalance invariant",
                new BigDecimal("800.00").compareTo(mgr.totalBalance()) == 0);

        checkThrows("transfer same account", IllegalArgumentException.class,
                () -> mgr.transfer(101, 101, BigDecimal.TEN));
        checkThrows("transfer insufficient funds leaves balances intact", IllegalArgumentException.class,
                () -> mgr.transfer(101, 103, new BigDecimal("500")));
        check("source balance unchanged after failed transfer",
                new BigDecimal("249.75").compareTo(mgr.balance(101)) == 0);
        check("dest balance unchanged after failed transfer",
                new BigDecimal("250.25").compareTo(mgr.balance(103)) == 0);
        checkThrows("transfer missing source", IllegalArgumentException.class,
                () -> mgr.transfer(999, 103, BigDecimal.ONE));
        checkThrows("transfer missing dest", IllegalArgumentException.class,
                () -> mgr.transfer(101, 999, BigDecimal.ONE));

        mgr.updateName(103, "Bobby");
        check("updateName", "Bobby".equals(mgr.find(103).getHolderName()));

        // Search by name
        BankAccount[] nameMatches = mgr.searchByName("OB");
        check("searchByName case-insensitive", nameMatches.length == 1 && nameMatches[0].getAccountNumber() == 103);
        check("searchByName no match", mgr.searchByName("xyz").length == 0);
        checkThrows("searchByName blank", IllegalArgumentException.class, () -> mgr.searchByName(" "));

        // Binary search
        check("binarySearch existing 101", mgr.binarySearchByNumber(101).getAccountNumber() == 101);
        check("binarySearch existing 103", mgr.binarySearchByNumber(103).getAccountNumber() == 103);
        check("binarySearch missing", mgr.binarySearchByNumber(100) == null);

        // Sort options 1, 2, 3, invalid
        mgr.sortAccounts(1);
        BankAccount[] byNum = mgr.listAccounts();
        check("sortAccounts(1) by number",
                byNum[0].getAccountNumber() == 101 && byNum[1].getAccountNumber() == 102 && byNum[2].getAccountNumber() == 103);

        mgr.sortAccounts(2);
        BankAccount[] byName = mgr.listAccounts();
        check("sortAccounts(2) case-insensitive name",
                byName[0].getHolderName().equals("Adam")
                        && byName[1].getHolderName().equals("Bobby")
                        && byName[2].getHolderName().equals("zoe"));

        mgr.sortAccounts(3);
        BankAccount[] byBal = mgr.listAccounts();
        check("sortAccounts(3) by balance",
                byBal[0].getAccountNumber() == 101 && byBal[1].getAccountNumber() == 103 && byBal[2].getAccountNumber() == 102);

        checkThrows("invalid sort option", IllegalArgumentException.class, () -> mgr.sortAccounts(4));

        // loadAccounts skips duplicates and nulls
        mgr.loadAccounts(null);
        mgr.loadAccounts(new BankAccount[]{
                null,
                new BankAccount(101, "Duplicate", BigDecimal.ZERO),
                new BankAccount(104, "NewUser", new BigDecimal("75"))
        });
        check("loadAccounts size", mgr.size() == 4);
        check("loadAccounts keeps existing 101", "Adam".equals(mgr.find(101).getHolderName()));

        check("closeAccount existing", mgr.closeAccount(104) && mgr.size() == 3);
        check("closeAccount missing", !mgr.closeAccount(999));
    }

    private static void testFileStorage() throws IOException {
        Path tempDir = Files.createTempDirectory("bank-suite-");
        Path dataFile = tempDir.resolve("nested/accounts.txt");
        FileStorage storage = new FileStorage(dataFile.toString());

        check("load missing file returns empty", storage.load().length == 0);

        BankAccount[] input = new BankAccount[]{
                new BankAccount(1, "O'Connor, Alice", new BigDecimal("1234.56")),
                new BankAccount(2, "José Müller", new BigDecimal("0.00"))
        };
        storage.save(input);
        check("file created", Files.exists(dataFile));

        // Ensure no stray temp files remain after atomic save
        long tmpCount;
        try (var stream = Files.list(dataFile.getParent())) {
            tmpCount = stream.filter(p -> p.getFileName().toString().endsWith(".tmp")).count();
        }
        check("no stray tmp files", tmpCount == 0);

        BankAccount[] loaded = storage.load();
        check("loaded count", loaded.length == 2);
        check("comma in name preserved", "O'Connor, Alice".equals(loaded[0].getHolderName()));
        check("balance preserved", new BigDecimal("1234.56").compareTo(loaded[0].getBalance()) == 0);
        check("unicode name preserved", "José Müller".equals(loaded[1].getHolderName()));

        // Malformed lines throw IOException
        Path badFile = tempDir.resolve("bad.txt");
        Files.writeString(badFile, "not-a-number,YWJj,10.00\n");
        checkThrows("malformed number throws IOException", IOException.class,
                () -> new FileStorage(badFile.toString()).load());

        Files.writeString(badFile, "101,onlytwo\n");
        checkThrows("missing field throws IOException", IOException.class,
                () -> new FileStorage(badFile.toString()).load());

        checkThrows("empty storage path", IllegalArgumentException.class, () -> new FileStorage("  "));
        checkThrows("save null array", IllegalArgumentException.class, () -> storage.save(null));

        // Cleanup
        Files.deleteIfExists(badFile);
        Files.deleteIfExists(dataFile);
        Files.deleteIfExists(dataFile.getParent());
        Files.deleteIfExists(tempDir);
    }
}
