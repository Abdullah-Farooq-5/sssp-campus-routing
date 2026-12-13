package sssp;

/** Checks a result from first principles. */
public final class Verifier {
    static final double TOL = 1e-6;

    /** Returns null if the result is correct, otherwise the first problem found. */
    public static String check(Graph g, int source, Result r) {
        if (r.negativeCycle != null) return checkCycle(g, r);
        if (r.dist[source] != 0) return "source distance is " + r.dist[source];
        boolean[] tight = new boolean[g.n];   // some edge parent[v]->v explains dist[v]
        for (int e = 0; e < g.edgeCount(); e++) {
            int u = g.from(e), v = g.to(e);
            if (r.dist[u] == Double.POSITIVE_INFINITY) continue;
            double through = r.dist[u] + g.weight(e);
            if (r.dist[v] > through + TOL) return "edge " + u + "->" + v + " still gives a shorter path";
            if (r.parent[v] == u && Math.abs(through - r.dist[v]) <= TOL) tight[v] = true;
        }
        for (int v = 0; v < g.n; v++) {
            if (v == source || r.dist[v] == Double.POSITIVE_INFINITY) continue;
            if (!tight[v]) return "tree edge into " + v + " is not tight";
            int steps = 0;
            for (int x = v; x != source; x = r.parent[x])
                if (x < 0 || ++steps > g.n) return "parent chain of " + v + " does not reach the source";
        }
        return null;
    }

    private static String checkCycle(Graph g, Result r) {
        int k = r.negativeCycle.size();
        int[] next = new int[g.n];
        double[] best = new double[g.n];
        java.util.Arrays.fill(next, -1);
        java.util.Arrays.fill(best, Double.POSITIVE_INFINITY);
        for (int i = 0; i < k; i++) next[r.negativeCycle.get(i)] = r.negativeCycle.get((i + 1) % k);
        for (int e = 0; e < g.edgeCount(); e++)
            if (next[g.from(e)] == g.to(e)) best[g.from(e)] = Math.min(best[g.from(e)], g.weight(e));
        double sum = 0;
        for (int v : r.negativeCycle) sum += best[v];
        return sum < 0 ? null : "reported cycle has weight " + sum;
    }
}