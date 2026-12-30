package ds;

public class MyHashMap<K, V> {
    private static class Entry<K, V> {
        final K key;
        V value;
        Entry<K, V> next;

        Entry(K key, V value, Entry<K, V> next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    private static final int INITIAL_CAPACITY = 16;
    private static final float MAX_LOAD_FACTOR = 0.75f;

    private Entry<K, V>[] table;
    private int size;

    @SuppressWarnings("unchecked")
    public MyHashMap() {
        this.table = (Entry<K, V>[]) new Entry[INITIAL_CAPACITY];
        this.size = 0;
    }

    private int bucketIndex(K key, int capacity) {
        int h = key.hashCode();
        h ^= (h >>> 20) ^ (h >>> 12);
        h ^= (h >>> 7) ^ (h >>> 4);
        return h & (capacity - 1);
    }

    public V put(K key, V value) {
        int index = bucketIndex(key, table.length);

        Entry<K, V> current = table[index];
        while (current != null) {
            if (current.key.equals(key)) {
                V oldValue = current.value;
                current.value = value;
                return oldValue;
            }
            current = current.next;
        }

        if (size + 1 > table.length * MAX_LOAD_FACTOR) {
            rehash();
            index = bucketIndex(key, table.length);
        }

        table[index] = new Entry<>(key, value, table[index]);
        size++;
        return null;
    }

    public V get(K key) {
        if (key == null) {
            return null;
        }
        int index = bucketIndex(key, table.length);
        Entry<K, V> current = table[index];
        while (current != null) {
            if (current.key.equals(key)) {
                return current.value;
            }
            current = current.next;
        }
        return null;
    }

    public boolean containsKey(K key) {
        return get(key) != null;
    }

    public V remove(K key) {
        if (key == null) {
            return null;
        }
        int index = bucketIndex(key, table.length);
        Entry<K, V> current = table[index];
        Entry<K, V> previous = null;

        while (current != null) {
            if (current.key.equals(key)) {
                if (previous == null) {
                    table[index] = current.next;
                } else {
                    previous.next = current.next;
                }
                size--;
                return current.value;
            }
            previous = current;
            current = current.next;
        }
        return null;
    }

    public MyArrayList<V> values() {
        MyArrayList<V> result = new MyArrayList<>();
        for (int i = 0; i < table.length; i++) {
            Entry<K, V> current = table[i];
            while (current != null) {
                result.add(current.value);
                current = current.next;
            }
        }
        return result;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    @SuppressWarnings("unchecked")
    public void clear() {
        table = (Entry<K, V>[]) new Entry[INITIAL_CAPACITY];
        size = 0;
    }

    @SuppressWarnings("unchecked")
    private void rehash() {
        int newCapacity = table.length * 2;
        Entry<K, V>[] newTable = (Entry<K, V>[]) new Entry[newCapacity];

        for (int i = 0; i < table.length; i++) {
            Entry<K, V> current = table[i];
            while (current != null) {
                Entry<K, V> nextEntry = current.next;
                int newIndex = bucketIndex(current.key, newCapacity);
                current.next = newTable[newIndex];
                newTable[newIndex] = current;
                current = nextEntry;
            }
        }
        table = newTable;
    }
}
