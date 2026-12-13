package sssp;

import java.util.Arrays;

/** Directed weighted graph on vertices 0..n-1, stored as an edge list. */
public final class Graph {
    public final int n;
    private int m;
    private int[] from, to;
    private double[] weight;
    private int[] start, adjTo;
    private double[] adjWeight;
    private double[][] matrix;

    public Graph(int n) { this(n, 16); }

    public Graph(int n, int expectedEdges) {
        if (n <= 0) throw new IllegalArgumentException("graph needs at least one vertex");
        this.n = n;
        int cap = Math.max(1, expectedEdges);
        from = new int[cap];
        to = new int[cap];
        weight = new double[cap];
    }

    public void addEdge(int u, int v, double w) {
        if (u < 0 || u >= n || v < 0 || v >= n) throw new IllegalArgumentException("vertex out of range: " + u + " " + v);
        if (!Double.isFinite(w)) throw new IllegalArgumentException("weight must be finite");
        if (m == from.length) {
            int cap = m + (m >> 1) + 1;
            from = Arrays.copyOf(from, cap);
            to = Arrays.copyOf(to, cap);
            weight = Arrays.copyOf(weight, cap);
        }
        from[m] = u;
        to[m] = v;
        weight[m++] = w;
        start = null;   // cached forms are now out of date
        matrix = null;
    }

    public int edgeCount() { return m; }
    public int from(int e) { return from[e]; }
    public int to(int e) { return to[e]; }
    public double weight(int e) { return weight[e]; }
    int[] fromArray() { return from; }
    int[] toArray() { return to; }
    double[] weightArray() { return weight; }

    public boolean hasNegativeEdge() {
        for (int e = 0; e < m; e++) if (weight[e] < 0) return true;
        return false;
    }

    /** Adjacency lists packed into arrays; used by heap Dijkstra. */
    public void buildAdjacency() {
        if (start != null) return;
        int[] s = new int[n + 1];
        for (int e = 0; e < m; e++) s[from[e] + 1]++;
        for (int i = 0; i < n; i++) s[i + 1] += s[i];
        int[] next = Arrays.copyOf(s, n);
        adjTo = new int[m];
        adjWeight = new double[m];
        for (int e = 0; e < m; e++) {
            int slot = next[from[e]]++;
            adjTo[slot] = to[e];
            adjWeight[slot] = weight[e];
        }
        start = s;
    }

    /** V x V matrix for array Dijkstra. Parallel edges keep the cheapest. */
    public void buildMatrix() {
        if (matrix != null) return;
        double[][] a = new double[n][n];
        for (double[] row : a) Arrays.fill(row, Double.POSITIVE_INFINITY);
        for (int e = 0; e < m; e++) a[from[e]][to[e]] = Math.min(a[from[e]][to[e]], weight[e]);
        matrix = a;
    }

    int[] adjStart() { buildAdjacency(); return start; }
    int[] adjTo() { buildAdjacency(); return adjTo; }
    double[] adjWeight() { buildAdjacency(); return adjWeight; }
    double[][] matrix() { buildMatrix(); return matrix; }
}