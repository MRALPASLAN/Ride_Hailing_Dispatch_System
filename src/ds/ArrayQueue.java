package ds;

public class ArrayQueue<E> {
    private static final int INITIAL_CAPACITY = 16;
    private Object[] data;
    private int front;
    private int size;

    public ArrayQueue() {
        this.data = new Object[INITIAL_CAPACITY];
        this.front = 0;
        this.size = 0;
    }

    public void enqueue(E element) {
        if (size == data.length) {
            resize(data.length * 2);
        }
        int rear = (front + size) % data.length;
        data[rear] = element;
        size++;
    }

    @SuppressWarnings("unchecked")
    public E dequeue() {
        if (size == 0) {
            return null;
        }
        E removed = (E) data[front];
        data[front] = null;
        front = (front + 1) % data.length;
        size--;
        return removed;
    }

    @SuppressWarnings("unchecked")
    public E peek() {
        if (size == 0) {
            return null;
        }
        return (E) data[front];
    }

    @SuppressWarnings("unchecked")
    public E getAt(int offset) {
        int index = (front + offset) % data.length;
        return (E) data[index];
    }

    private void resize(int newCapacity) {
        Object[] newData = new Object[newCapacity];

        for (int i = 0; i < size; i++) {
            int oldIndex = (front + i) % data.length;
            newData[i] = data[oldIndex];
        }
        data = newData;
        front = 0;
    }

    public int getSize() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        for (int i = 0; i < size; i++) {
            int index = (front + i) % data.length;
            data[index] = null;
        }
        front = 0;
        size = 0;
    }
}
