import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Represents a bank account with a positive unique account number,
 * a non-empty holder name, and a 2-decimal-place balance.
 */
public class BankAccount {
    private static final int MONEY_SCALE = 2;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    private final long accountNumber;
    private String holderName;
    private BigDecimal balance;

    public BankAccount(long accountNumber, String holderName, BigDecimal openingBalance) {
        if (accountNumber <= 0) throw new IllegalArgumentException("Account number must be positive.");
        setHolderName(holderName);
        if (openingBalance == null || openingBalance.signum() < 0)
            throw new IllegalArgumentException("Opening balance cannot be negative.");
        this.accountNumber = accountNumber;
        this.balance = money(openingBalance);
    }

    /** Rounds a monetary value to 2 decimal places using HALF_UP. */
    public static BigDecimal money(BigDecimal amount) {
        return amount.setScale(MONEY_SCALE, ROUNDING);
    }

    public long getAccountNumber() { return accountNumber; }
    public String getHolderName() { return holderName; }
    public BigDecimal getBalance() { return balance; }

    public void setHolderName(String name) {
        if (name == null || name.trim().isEmpty())
            throw new IllegalArgumentException("Name cannot be empty.");
        holderName = name.trim();
    }

    public void deposit(BigDecimal amount) {
        BigDecimal normalized = normalizeTransactionAmount(amount);
        balance = money(balance.add(normalized));
    }

    public void withdraw(BigDecimal amount) {
        BigDecimal normalized = normalizeTransactionAmount(amount);
        if (normalized.compareTo(balance) > 0)
            throw new IllegalArgumentException("Insufficient balance. Available: " + balance.toPlainString());
        balance = money(balance.subtract(normalized));
    }

    /** Normalizes a transaction amount and ensures it is at least 0.01 after rounding. */
    public static BigDecimal normalizeTransactionAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0)
            throw new IllegalArgumentException("Amount must be greater than zero.");
        BigDecimal normalized = money(amount);
        if (normalized.signum() <= 0)
            throw new IllegalArgumentException("Amount must be at least 0.01.");
        return normalized;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof BankAccount)) return false;
        return accountNumber == ((BankAccount) other).accountNumber;
    }

    @Override
    public int hashCode() {
        return Objects.hash(accountNumber);
    }

    @Override
    public String toString() {
        return String.format("%-14d %-24s %12s", accountNumber, holderName, balance.toPlainString());
    }
}
