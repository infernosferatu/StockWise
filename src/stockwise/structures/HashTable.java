package stockwise.structures;

/** A separate-chaining hash table that grows by rehashing when its load is high. */
public class HashTable<K, V> {
    private static final int DEFAULT_CAPACITY = 17;
    private static final double MAX_LOAD_FACTOR = 0.75d;

    private Entry<K, V>[] buckets;
    private int size;

    public HashTable() {
        this(DEFAULT_CAPACITY);
    }

    @SuppressWarnings("unchecked")
    public HashTable(int initialCapacity) {
        if (initialCapacity < 1) throw new IllegalArgumentException("Initial capacity must be positive.");
        buckets = (Entry<K, V>[]) new Entry[initialCapacity];
    }

    public V get(K key) {
        Entry<K, V> entry = find(key);
        return entry == null ? null : entry.value;
    }

    public void put(K key, V value) {
        if (key == null || value == null) throw new IllegalArgumentException("Keys and values cannot be null.");

        int bucket = bucketIndex(key, buckets.length);
        for (Entry<K, V> entry = buckets[bucket]; entry != null; entry = entry.next) {
            if (entry.key.equals(key)) {
                entry.value = value;
                return;
            }
        }

        if ((double) (size + 1) / buckets.length > MAX_LOAD_FACTOR) {
            rehash(nextCapacity());
            bucket = bucketIndex(key, buckets.length);
        }
        buckets[bucket] = new Entry<K, V>(key, value, buckets[bucket]);
        size++;
    }

    public V remove(K key) {
        if (key == null) return null;
        int bucket = bucketIndex(key, buckets.length);
        Entry<K, V> previous = null;
        Entry<K, V> current = buckets[bucket];
        while (current != null) {
            if (current.key.equals(key)) {
                if (previous == null) buckets[bucket] = current.next;
                else previous.next = current.next;
                size--;
                return current.value;
            }
            previous = current;
            current = current.next;
        }
        return null;
    }

    public int size() { return size; }
    public int capacity() { return buckets.length; }
    public double loadFactor() { return (double) size / buckets.length; }
    public double maximumLoadFactor() { return MAX_LOAD_FACTOR; }

    private Entry<K, V> find(K key) {
        if (key == null) return null;
        for (Entry<K, V> entry = buckets[bucketIndex(key, buckets.length)]; entry != null; entry = entry.next) {
            if (entry.key.equals(key)) return entry;
        }
        return null;
    }

    private int nextCapacity() {
        if (buckets.length > (Integer.MAX_VALUE - 1) / 2) {
            throw new IllegalStateException("Hash table cannot grow beyond the maximum array size.");
        }
        return buckets.length * 2 + 1;
    }

    @SuppressWarnings("unchecked")
    private void rehash(int newCapacity) {
        Entry<K, V>[] newBuckets = (Entry<K, V>[]) new Entry[newCapacity];
        for (Entry<K, V> bucket : buckets) {
            Entry<K, V> current = bucket;
            while (current != null) {
                Entry<K, V> next = current.next;
                int index = bucketIndex(current.key, newCapacity);
                current.next = newBuckets[index];
                newBuckets[index] = current;
                current = next;
            }
        }
        buckets = newBuckets;
    }

    private int bucketIndex(K key, int capacity) {
        return (key.hashCode() & 0x7fffffff) % capacity;
    }

    private static final class Entry<K, V> {
        private final K key;
        private V value;
        private Entry<K, V> next;

        private Entry(K key, V value, Entry<K, V> next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }
}
