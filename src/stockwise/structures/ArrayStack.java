package stockwise.structures;

/** A Last-In, First-Out stack used by StockWise's Undo feature. */
public class ArrayStack<T> {
    private final DynamicArray<T> items;

    public ArrayStack() {
        items = new DynamicArray<T>();
    }

    /** Places an item on top of the stack. */
    public void push(T item) {
        // The dynamic array's last element represents the top of this stack.
        items.add(item);
    }

    /** Removes and returns the newest item. */
    public T pop() {
        if (isEmpty()) {
            throw new IllegalStateException("Action history is empty.");
        }
        // Remove the last item so the most recently pushed item is returned first (LIFO).
        return items.remove(items.size() - 1);
    }

    /** Reads the newest item without removing it. */
    public T peek() {
        if (isEmpty()) {
            throw new IllegalStateException("Action history is empty.");
        }
        return items.get(items.size() - 1);
    }

    /** Removes all entries, used when a new action invalidates the redo history. */
    public void clear() {
        while (!isEmpty()) pop();
    }

    public boolean isEmpty() { return items.isEmpty(); }
    public int size() { return items.size(); }
}
