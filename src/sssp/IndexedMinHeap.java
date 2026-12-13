package sssp;

import java.util.Arrays;

/**
 * Binary min-heap of vertex ids keyed by distance. pos[v] records where v sits,
 * so decreaseKey finds it in O(1) and repairs the heap in O(log V).
 */
public final class IndexedMinHeap {
    private final int[] heap, pos;
    private final double[] key;
    private int size;
    long swaps;

    public IndexedMinHeap(int capacity) {
        heap = new int[capacity];
        pos = new int[capacity];
        key = new double[capacity];
        Arrays.fill(pos, -1);
    }

    public boolean isEmpty() { return size == 0; }
    public boolean contains(int v) { return pos[v] >= 0; }

    public void insert(int v, double k) {
        if (contains(v)) throw new IllegalStateException("already queued: " + v);
        heap[size] = v;
        pos[v] = size;
        key[v] = k;
        siftUp(size++);
    }

    public void decreaseKey(int v, double k) {
        if (!contains(v) || k > key[v]) throw new IllegalStateException("bad decreaseKey on " + v);
        key[v] = k;
        siftUp(pos[v]);
    }

    public int extractMin() {
        if (size == 0) throw new IllegalStateException("empty heap");
        int min = heap[0];
        swap(0, --size);
        pos[min] = -1;
        siftDown(0);
        return min;
    }

    private void siftUp(int i) {
        while (i > 0) {
            int p = (i - 1) / 2;
            if (key[heap[p]] <= key[heap[i]]) return;
            swap(i, p);
            swaps++;
            i = p;
        }
    }

    private void siftDown(int i) {
        while (2 * i + 1 < size) {
            int c = 2 * i + 1;
            if (c + 1 < size && key[heap[c + 1]] < key[heap[c]]) c++;
            if (key[heap[i]] <= key[heap[c]]) return;
            swap(i, c);
            swaps++;
            i = c;
        }
    }

    private void swap(int i, int j) {
        int a = heap[i], b = heap[j];
        heap[i] = b;
        heap[j] = a;
        pos[b] = i;
        pos[a] = j;
    }
}