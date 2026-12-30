package ds;

public class MyPriorityQueue<E extends Comparable<E>> {
    private final MyArrayList<E> heap = new MyArrayList<>();

    public void enqueue(E element) {
        heap.add(element);
        siftUp(heap.size() - 1);
    }

    public E dequeue() {
        if (heap.isEmpty()) {
            return null;
        }

        E minElement = heap.get(0);
        E lastElement = heap.removeLast();

        if (!heap.isEmpty()) {
            heap.set(0, lastElement);
            siftDown(0);
        }
        return minElement;
    }

    private void siftUp(int currentIndex) {
        while (currentIndex > 0) {
            int parentIndex = (currentIndex - 1) / 2;
            E current = heap.get(currentIndex);
            E parent = heap.get(parentIndex);

            if (current.compareTo(parent) < 0) {
                swap(currentIndex, parentIndex);
                currentIndex = parentIndex;
            } else {
                break;
            }
        }
    }

    private void siftDown(int currentIndex) {
        int heapSize = heap.size();
        while (true) {
            int leftChild = 2 * currentIndex + 1;
            int rightChild = 2 * currentIndex + 2;
            int smallestIndex = currentIndex;

            if (leftChild < heapSize && heap.get(leftChild).compareTo(heap.get(smallestIndex)) < 0) {
                smallestIndex = leftChild;
            }
            if (rightChild < heapSize && heap.get(rightChild).compareTo(heap.get(smallestIndex)) < 0) {
                smallestIndex = rightChild;
            }

            if (smallestIndex == currentIndex) {
                break;
            }
            swap(currentIndex, smallestIndex);
            currentIndex = smallestIndex;
        }
    }

    private void swap(int i, int j) {
        E temp = heap.get(i);
        heap.set(i, heap.get(j));
        heap.set(j, temp);
    }

    public int getSize() {
        return heap.size();
    }

    public boolean isEmpty() {
        return heap.isEmpty();
    }

    public void clear() {
        heap.clear();
    }
}
