package sssp;

/** Textbook Dijkstra: adjacency matrix + linear scan for the minimum, O(V^2) time. */
public final class ArrayDijkstra {
    public static Result solve(Graph g, int source) {
        if (g.hasNegativeEdge()) throw new IllegalArgumentException("Dijkstra needs non-negative weights");
        return solveUnchecked(g, source);
    }

    public static Result solveUnchecked(Graph g, int source) {
        Result r = new Result(g.n, source);
        double[][] a = g.matrix();
        boolean[] done = new boolean[g.n];
        for (int iter = 0; iter < g.n; iter++) {
            int u = -1;
            double best = Double.POSITIVE_INFINITY;
            for (int v = 0; v < g.n; v++) {          // find the closest unfinished vertex
                r.scans++;
                if (!done[v] && r.dist[v] < best) {
                    best = r.dist[v];
                    u = v;
                }
            }
            if (u < 0) break;                        // everything left is unreachable
            done[u] = true;
            r.extractMins++;
            double[] row = a[u];
            for (int v = 0; v < g.n; v++) {          // relax its row of the matrix
                if (row[v] == Double.POSITIVE_INFINITY) continue;
                r.relaxations++;
                if (!done[v] && best + row[v] < r.dist[v]) {
                    r.dist[v] = best + row[v];
                    r.parent[v] = u;
                }
            }
        }
        return r;
    }
}