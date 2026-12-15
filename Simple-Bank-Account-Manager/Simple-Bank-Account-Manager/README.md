# Simple Bank Account Manager

A console-based, menu-driven Java application demonstrating Data Structures and Algorithms using a custom singly linked list.

## Requirements
- JDK 17 or later
- VS Code, IntelliJ IDEA, Eclipse, or any Java IDE

## Features
- Create, search (by account number or holder name), update, list and close accounts
- Deposit, withdraw, atomic account-to-account transfer, and balance inquiry
- Unique positive account numbers and overdraft prevention
- `BigDecimal` (2-decimal `HALF_UP`) for accurate monetary calculations
- Custom singly linked list with `head`/`tail` pointers (`O(1)` append)
- Merge sort on linked-list nodes (with deterministic tie-breaking)
- Insertion sort on an array snapshot
- Binary search on a sorted array snapshot
- Atomic file persistence in `data/accounts.txt`

## Project structure
```text
src/
  BankAccount.java
  Node.java
  AccountList.java
  BankManager.java
  FileStorage.java
  Main.java
test/
  BankTestSuite.java
data/
  accounts.txt
```

## Compile and run

From the project root:

```bash
javac -d out src/*.java
java -cp out Main
```

On Windows PowerShell, the same commands work when a JDK is added to PATH.

The program loads saved records at startup and saves them atomically when you select **0. Save and Exit**.

## Run tests

From the project root:

```bash
javac -d out src/*.java
javac -cp out -d out-test test/BankTestSuite.java
java -cp "out;out-test" BankTestSuite
```
(On macOS/Linux, use `:` instead of `;` in `-cp "out:out-test"`.)

## Sorting options
1. Account number — ascending
2. Holder name — ascending, case-insensitive
3. Balance — ascending

## DSA concepts demonstrated

| Concept | Implementation | Complexity |
|---|---|---|
| Linked-list append | `AccountList.insertAtEnd` | O(1) |
| Linked-list traversal/search | `AccountList.searchByNumber` | O(n) |
| Linked-list deletion | `AccountList.deleteByNumber` | O(n) |
| Merge sort | `AccountList.mergeSort` | O(n log n) |
| Insertion sort | `AccountList.insertionSort` | O(n²) worst case |
| Binary search | `BankManager.binarySearchByNumber` | O(log n), after snapshot sorting |
| Array snapshot | `AccountList.toArray` | O(n) |

## Important note
This is an academic simulation only. It is not a real banking system and does not implement authentication, encryption, database transactions, networking, or production security.
