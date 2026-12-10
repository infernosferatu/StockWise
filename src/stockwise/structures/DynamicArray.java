package stockwise.structures;

/**
 * A simple generic dynamic array made for this project.
 * size = records currently stored; capacity = slots in the internal array.
 */
public class DynamicArray<T> {
    private Object[] elements;
    private int size;

    public DynamicArray() {
        this(3); // Small starting size lets us demonstrate resizing.
    }

    public DynamicArray(int initialCapacity) {
        if (initialCapacity < 1) {
            throw new IllegalArgumentException("Capacity must be positive.");
        }
        elements = new Object[initialCapacity];
        size = 0;
    }

    public int size() { return size; }
    public int capacity() { return elements.length; }
    public boolean isEmpty() { return size == 0; }

    /** Adds an item at the end of the stored records. */
    public void add(T item) {
        insert(size, item);
    }

    /** Inserts an item at a valid position and shifts later items to the right. */
    public void insert(int index, T item) {
        if (item == null) {
            throw new IllegalArgumentException("Null records are not allowed.");
        }
        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException("Invalid insertion position.");
        }

        // Ensure there is a free slot, then shift items right so the requested index is open.
        makeRoomIfNeeded();

        for (int i = size; i > index; i--) {
            elements[i] = elements[i - 1];
        }
        elements[index] = item;
        size++;
    }

    @SuppressWarnings("unchecked")
    public T get(int index) {
        checkIndex(index);
        return (T) elements[index];
    }

    @SuppressWarnings("unchecked")
    public T remove(int index) {
        checkIndex(index);
        T removedItem = (T) elements[index];

        // Shift following records left to close the empty gap.
        for (int i = index; i < size - 1; i++) {
            elements[i] = elements[i + 1];
        }
        size--;
        elements[size] = null;
        return removedItem;
    }

    public void set(int index, T item) {
        checkIndex(index);
        if (item == null) {
            throw new IllegalArgumentException("Null records are not allowed.");
        }
        elements[index] = item;
    }

    /** Doubles capacity and copies records only when the array is full. */
    private void makeRoomIfNeeded() {
        if (size < elements.length) {
            return;
        }
        // Copy into an array twice as large, then replace the old backing array.
        Object[] largerArray = new Object[elements.length * 2];
        for (int i = 0; i < size; i++) {
            largerArray[i] = elements[i];
        }
        elements = largerArray;
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Invalid array index.");
        }
    }
}
