import java.util.Comparator;

/**
 * Custom singly linked list storing {@link BankAccount} records with O(1) tail append,
 * O(n log n) merge sort on nodes, and O(n^2) insertion sort on array snapshots.
 */
public class AccountList {
    private Node head;
    private Node tail;
    private int size;

    public int size() { return size; }
    public boolean isEmpty() { return head == null; }

    /** Appends an account to the end of the list in O(1) time. */
    public void insertAtEnd(BankAccount account) {
        if (account == null) throw new IllegalArgumentException("Account cannot be null.");
        Node node = new Node(account);
        if (head == null) {
            head = node;
            tail = node;
        } else {
            tail.next = node;
            tail = node;
        }
        size++;
    }

    public BankAccount searchByNumber(long number) {
        Node current = head;
        while (current != null) {
            if (current.data.getAccountNumber() == number) return current.data;
            current = current.next;
        }
        return null;
    }

    public boolean deleteByNumber(long number) {
        if (head == null) return false;
        if (head.data.getAccountNumber() == number) {
            head = head.next;
            if (head == null) tail = null;
            size--;
            return true;
        }

        Node previous = head;
        Node current = head.next;
        while (current != null) {
            if (current.data.getAccountNumber() == number) {
                previous.next = current.next;
                if (current == tail) tail = previous;
                size--;
                return true;
            }
            previous = current;
            current = current.next;
        }
        return false;
    }

    public void clear() {
        head = null;
        tail = null;
        size = 0;
    }

    public BankAccount[] toArray() {
        BankAccount[] result = new BankAccount[size];
        Node current = head;
        int i = 0;
        while (current != null) {
            result[i++] = current.data;
            current = current.next;
        }
        return result;
    }

    /** Sorts the linked list in-place using O(n log n) merge sort. */
    public void sort(Comparator<BankAccount> comparator) {
        if (comparator == null) throw new IllegalArgumentException("Comparator cannot be null.");
        head = mergeSort(head, comparator);
        tail = head;
        if (tail != null) {
            while (tail.next != null) tail = tail.next;
        }
    }

    private Node mergeSort(Node node, Comparator<BankAccount> comparator) {
        if (node == null || node.next == null) return node;

        Node middle = middle(node);
        Node right = middle.next;
        middle.next = null;

        Node leftSorted = mergeSort(node, comparator);
        Node rightSorted = mergeSort(right, comparator);
        return merge(leftSorted, rightSorted, comparator);
    }

    private Node middle(Node node) {
        Node slow = node, fast = node.next;
        while (fast != null && fast.next != null) {
            slow = slow.next;
            fast = fast.next.next;
        }
        return slow;
    }

    private Node merge(Node a, Node b, Comparator<BankAccount> comparator) {
        Node dummy = new Node(null);
        Node tail = dummy;

        while (a != null && b != null) {
            if (comparator.compare(a.data, b.data) <= 0) {
                tail.next = a;
                a = a.next;
            } else {
                tail.next = b;
                b = b.next;
            }
            tail = tail.next;
        }
        tail.next = (a != null) ? a : b;
        return dummy.next;
    }

    public void insertionSort(BankAccount[] array, Comparator<BankAccount> comparator) {
        if (array == null) throw new IllegalArgumentException("Array cannot be null.");
        if (comparator == null) throw new IllegalArgumentException("Comparator cannot be null.");
        for (int i = 1; i < array.length; i++) {
            BankAccount key = array[i];
            int j = i - 1;
            while (j >= 0 && comparator.compare(array[j], key) > 0) {
                array[j + 1] = array[j];
                j--;
            }
            array[j + 1] = key;
        }
    }
}
