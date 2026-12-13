package sssp;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/** Seeded input families. Integer weights keep sums exact. Source is always vertex 0. */
public final class Generators {
    private static int w(Random rnd) { return 1 + rnd.nextInt(100); }

    /** Random spanning tree from 0 (so all vertices are reachable) plus random extra edges. */
    public static Graph random(int n, long m, long seed) {
        if (m < n - 1 || m > (long) n * (n - 1)) throw new IllegalArgumentException("edge count out of range");
        if (m > (long) n * (n - 1) / 4) return dense(n, m, seed);
        Random rnd = new Random(seed);
        Graph g = new Graph(n, (int) m);
        Set<Long> used = new HashSet<>();
        for (int v = 1; v < n; v++) {
            int u = rnd.nextInt(v);
            used.add((long) u * n + v);
            g.addEdge(u, v, w(rnd));
        }
        while (g.edgeCount() < m) {
            int u = rnd.nextInt(n), v = rnd.nextInt(n);
            if (u != v && used.add((long) u * n + v)) g.addEdge(u, v, w(rnd));
        }
        return g;
    }

    /** Picks exactly m of all ordered pairs; keeps a chain 0->1->..->n-1 for reachability. */
    private static Graph dense(int n, long m, long seed) {
        Random rnd = new Random(seed);
        Graph g = new Graph(n, Math.toIntExact(m));
        long need = m - (n - 1), left = (long) n * (n - 1) - (n - 1);
        for (int u = 0; u < n; u++) {
            for (int v = 0; v < n; v++) {
                if (u == v) continue;
                if (v == u + 1) g.addEdge(u, v, w(rnd));
                else if (rnd.nextDouble() * left-- < need) {
                    g.addEdge(u, v, w(rnd));
                    need--;
                }
            }
        }
        return g;
    }

    /** side x side road-like grid, two-way streets. */
    public static Graph grid(int side, long seed) {
        Random rnd = new Random(seed);
        Graph g = new Graph(side * side);
        for (int y = 0; y < side; y++) {
            for (int x = 0; x < side; x++) {
                int v = y * side + x;
                if (x + 1 < side) { g.addEdge(v, v + 1, w(rnd)); g.addEdge(v + 1, v, w(rnd)); }
                if (y + 1 < side) { g.addEdge(v, v + side, w(rnd)); g.addEdge(v + side, v, w(rnd)); }
            }
        }
        return g;
    }

    /**
     * Negative edges but no negative cycle: w'(u,v) = w(u,v) + p(u) - p(v).
     * The p terms cancel around any cycle, so every cycle keeps its positive weight.
     */
    public static Graph withPotentials(Graph g, int[] p) {
        Graph h = new Graph(g.n, g.edgeCount());
        for (int e = 0; e < g.edgeCount(); e++)
            h.addEdge(g.from(e), g.to(e), g.weight(e) + p[g.from(e)] - p[g.to(e)]);
        return h;
    }

    public static int[] potentials(int n, int range, long seed) {
        Random rnd = new Random(seed);
        int[] p = new int[n];
        for (int i = 0; i < n; i++) p[i] = rnd.nextInt(range);
        return p;
    }

    /** Copy of g plus a cycle of the given length and total weight -1, reachable from 0. */
    public static Graph plantNegativeCycle(Graph g, int length, long seed) {
        if (length < 2 || length > g.n) throw new IllegalArgumentException("bad cycle length");
        Random rnd = new Random(seed);
        int[] order = new int[g.n];
        for (int i = 0; i < g.n; i++) order[i] = i;
        for (int i = 0; i < length; i++) {          // partial shuffle: distinct vertices
            int j = i + rnd.nextInt(g.n - i), t = order[i];
            order[i] = order[j];
            order[j] = t;
        }
        Set<Long> onCycle = new HashSet<>();
        for (int i = 0; i < length; i++) onCycle.add((long) order[i] * g.n + order[(i + 1) % length]);
        Graph h = new Graph(g.n, g.edgeCount() + length);
        for (int e = 0; e < g.edgeCount(); e++)     // drop originals so the cycle weight is exact
            if (!onCycle.contains((long) g.from(e) * g.n + g.to(e))) h.addEdge(g.from(e), g.to(e), g.weight(e));
        for (int i = 0; i < length; i++)
            h.addEdge(order[i], order[(i + 1) % length], i == 0 ? -1 : 0);
        if (order[0] != 0) h.addEdge(0, order[0], 1);
        return h;
    }

    /** Bellman-Ford worst case: a path with edges listed from the far end. */
    public static Graph backwardsPath(int n) {
        Graph g = new Graph(n, n);
        for (int u = n - 2; u >= 0; u--) g.addEdge(u, u + 1, 1);
        return g;
    }

    /**
     * Heap worst case. Edges u->v for all u<v. Settling u lowers every later key below
     * all keys in the heap, so each decreaseKey sifts up to the root.
     */
    public static Graph decreaseKeyWorstCase(int n) {
        Graph g = new Graph(n, Math.toIntExact((long) n * (n - 1) / 2));
        double big = 2.0 * n * n;
        for (int u = n - 2; u >= 0; u--) {
            for (int v = n - 1; v > u + 1; v--) g.addEdge(u, v, big - (double) u * n + v - u);
            g.addEdge(u, u + 1, 1);
        }
        return g;
    }
}