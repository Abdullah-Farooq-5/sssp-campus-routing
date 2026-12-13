package sssp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Bellman-Ford over the edge list with early exit, O(VE). */
public final class BellmanFord {
    /** Improvements smaller than this are treated as floating-point noise. */
    static final double EPS = 1e-9;

    public static Result solve(Graph g, int source) {
        Result r = new Result(g.n, source);
        int[] from = g.fromArray(), to = g.toArray();
        double[] w = g.weightArray();
        int m = g.edgeCount();
        for (int round = 1; round <= g.n; round++) {
            int changed = -1;
            r.rounds++;
            for (int e = 0; e < m; e++) {
                r.relaxations++;
                double d = r.dist[from[e]] + w[e];
                if (d < r.dist[to[e]] - EPS) {
                    r.dist[to[e]] = d;
                    r.parent[to[e]] = from[e];
                    changed = to[e];
                }
            }
            if (changed < 0) return r;   // nothing improved, so we're done
            // still improving in round V means there is a negative cycle
            if (round == g.n) r.negativeCycle = extractCycle(r.parent, changed, g.n);
        }
        return r;
    }

    /** Following V parent links from a late update always lands inside the cycle. */
    private static List<Integer> extractCycle(int[] parent, int v, int n) {
        for (int i = 0; i < n; i++) v = parent[v];
        List<Integer> cycle = new ArrayList<>();
        int u = v;
        do {
            cycle.add(u);
            u = parent[u];
        } while (u != v);
        Collections.reverse(cycle);
        return cycle;
    }
}