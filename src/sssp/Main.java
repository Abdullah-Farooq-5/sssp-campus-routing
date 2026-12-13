package sssp;

import java.nio.file.Path;

/** run_algorithm --algorithm heap|array|bellman-ford --input FILE [--unsafe] */
public final class Main {
    public static void main(String[] args) {
        String algorithm = null, input = null;
        boolean unsafe = false;
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--algorithm") && i + 1 < args.length) algorithm = args[++i];
            else if (args[i].equals("--input") && i + 1 < args.length) input = args[++i];
            else if (args[i].equals("--unsafe")) unsafe = true;
            else fail("unknown argument " + args[i]);
        }
        if (algorithm == null || input == null)
            fail("usage: run_algorithm --algorithm heap|array|bellman-ford --input FILE [--unsafe]");
        try {
            GraphIO.Input in = GraphIO.read(Path.of(input));
            Graph g = in.graph();
            int s = in.source();
            boolean bf = algorithm.equals("bellman-ford"), array = algorithm.equals("array");
            if (!bf && !array && !algorithm.equals("heap")) fail("unknown algorithm " + algorithm);
            boolean negative = g.hasNegativeEdge();
            if (negative && !bf && !unsafe)
                fail("refused: graph has negative edges, so Dijkstra is not valid. "
                        + "Use bellman-ford, or --unsafe to demonstrate the error.");
            if (array) g.buildMatrix(); else if (!bf) g.buildAdjacency();   // not timed
            long t0 = System.nanoTime();
            Result r = bf ? BellmanFord.solve(g, s)
                    : array ? ArrayDijkstra.solveUnchecked(g, s) : HeapDijkstra.solveUnchecked(g, s);
            long nanos = System.nanoTime() - t0;
            System.out.printf("algorithm: %s%nV=%d E=%d source=%d%n", algorithm, g.n, g.edgeCount(), s);
            if (negative && !bf) System.out.println("WARNING: unsafe run, distances may be wrong");
            if (r.negativeCycle != null) {
                System.out.println("negative cycle reachable from source: " + r.negativeCycle);
            } else {
                for (int v = 0; v < Math.min(g.n, 20); v++)
                    System.out.printf("  d(%d) = %s  parent=%d%n", v, r.dist[v], r.parent[v]);
                if (g.n > 20) System.out.println("  ... (" + (g.n - 20) + " more vertices)");
            }
            System.out.println("relaxations=" + r.relaxations + " inserts=" + r.inserts
                    + " extractMins=" + r.extractMins + " decreaseKeys=" + r.decreaseKeys
                    + " heapSwaps=" + r.heapSwaps + " scans=" + r.scans + " rounds=" + r.rounds);
            System.out.printf("time: %.3f ms (single cold run, not a benchmark)%n", nanos / 1e6);
        } catch (Exception e) {
            fail(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private static void fail(String message) {
        System.err.println(message);
        System.exit(2);
    }
}