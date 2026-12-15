import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Persists {@link BankAccount} records to a UTF-8 CSV/Base64 file using atomic temp-file replacement.
 */
public class FileStorage {
    private final Path file;

    public FileStorage(String fileName) {
        if (fileName == null || fileName.trim().isEmpty())
            throw new IllegalArgumentException("Storage file path cannot be empty.");
        this.file = Paths.get(fileName);
    }

    public void save(BankAccount[] accounts) throws IOException {
        if (accounts == null) throw new IllegalArgumentException("Accounts array cannot be null.");

        Path absoluteFile = file.toAbsolutePath();
        Path parent = absoluteFile.getParent();
        if (parent != null) Files.createDirectories(parent);

        Path tempDir = (parent != null) ? parent : Paths.get(".").toAbsolutePath();
        Path tempFile = Files.createTempFile(tempDir, file.getFileName().toString() + ".", ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(tempFile, StandardCharsets.UTF_8)) {
                for (BankAccount account : accounts) {
                    if (account == null) continue;
                    // Base64 keeps names containing commas, newlines, or Unicode safe in this text format.
                    String encodedName = Base64.getEncoder()
                            .encodeToString(account.getHolderName().getBytes(StandardCharsets.UTF_8));
                    writer.write(account.getAccountNumber() + "," + encodedName + ","
                            + account.getBalance().toPlainString());
                    writer.newLine();
                }
            }
            moveReplacing(tempFile, absoluteFile);
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private void moveReplacing(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ignored) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public BankAccount[] load() throws IOException {
        if (!Files.exists(file)) return new BankAccount[0];

        List<BankAccount> result = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) continue;
                try {
                    String[] parts = line.split(",", 3);
                    if (parts.length != 3) throw new IllegalArgumentException("Expected 3 fields.");
                    long number = Long.parseLong(parts[0].trim());
                    String name = new String(Base64.getDecoder().decode(parts[1].trim()), StandardCharsets.UTF_8);
                    BigDecimal balance = new BigDecimal(parts[2].trim());
                    result.add(new BankAccount(number, name, balance));
                } catch (RuntimeException ex) {
                    throw new IOException("Invalid account data at line " + lineNumber, ex);
                }
            }
        }
        return result.toArray(new BankAccount[0]);
    }
}
