package sssp;

/**
 * Textbook Dijkstra: adjacency lists + indexed binary heap, O((V+E) log V).
 * A vertex is final once extracted, so negative edges can give wrong answers.
 * solve() refuses them; solveUnchecked() exists only to demonstrate the error.
 */
public final class HeapDijkstra {
    public static Result solve(Graph g, int source) {
        if (g.hasNegativeEdge()) throw new IllegalArgumentException("Dijkstra needs non-negative weights");
        return solveUnchecked(g, source);
    }

    public static Result solveUnchecked(Graph g, int source) {
        Result r = new Result(g.n, source);
        int[] start = g.adjStart(), to = g.adjTo();
        double[] w = g.adjWeight();
        boolean[] done = new boolean[g.n];
        IndexedMinHeap q = new IndexedMinHeap(g.n);
        q.insert(source, 0);
        r.inserts++;
        while (!q.isEmpty()) {
            int u = q.extractMin();
            r.extractMins++;
            done[u] = true;
            for (int i = start[u]; i < start[u + 1]; i++) {
                int v = to[i];
                r.relaxations++;
                double d = r.dist[u] + w[i];
                if (done[v] || d >= r.dist[v]) continue;
                r.dist[v] = d;
                r.parent[v] = u;
                if (q.contains(v)) {
                    q.decreaseKey(v, d);
                    r.decreaseKeys++;
                } else {
                    q.insert(v, d);
                    r.inserts++;
                }
            }
        }
        r.heapSwaps = q.swaps;
        return r;
    }
}