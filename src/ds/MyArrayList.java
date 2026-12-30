package ds;

public class MyArrayList<E> {
    private static final int INITIAL_CAPACITY = 16;
    private Object[] data;
    private int size;

    public MyArrayList() {
        this.data = new Object[INITIAL_CAPACITY];
        this.size = 0;
    }

    public void add(E element) {
        if (size == data.length) {
            grow();
        }
        data[size] = element;
        size++;
    }

    private void grow() {
        Object[] newData = new Object[data.length * 2];
        for (int i = 0; i < size; i++) {
            newData[i] = data[i];
        }
        data = newData;
    }

    @SuppressWarnings("unchecked")
    public E get(int index) {
        return (E) data[index];
    }

    public void set(int index, E element) {
        data[index] = element;
    }

    @SuppressWarnings("unchecked")
    public E removeLast() {
        size--;
        E lastElement = (E) data[size];
        data[size] = null;
        return lastElement;
    }

    public void removeSwapLast(int index) {
        size--;
        data[index] = data[size];
        data[size] = null;
    }

    public void reverse() {
        int left = 0;
        int right = size - 1;
        while (left < right) {
            Object temp = data[left];
            data[left] = data[right];
            data[right] = temp;
            left++;
            right--;
        }
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        for (int i = 0; i < size; i++) {
            data[i] = null;
        }
        size = 0;
    }
}
