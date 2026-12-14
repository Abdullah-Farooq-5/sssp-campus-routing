package sssp;

import java.io.PrintWriter;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** Runs every timing experiment and writes one line per run and one summary line per input and algorithm. */
public final class Benchmark {
    private static final long SEED = 42;
    private static final int REPS = 10, WARMUPS = 5;
    private static final String HEAP = "heap", ARRAY = "array", BF = "bellman-ford";
    private static final com.sun.management.ThreadMXBean THREADS =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();

    private static PrintWriter raw, summary;
    private static boolean quick;

    private static Result solve(String algorithm, Graph g) {
        return switch (algorithm) {
            case HEAP -> HeapDijkstra.solve(g, 0);
            case ARRAY -> ArrayDijkstra.solve(g, 0);
            default -> BellmanFord.solve(g, 0);
        };
    }

    /** Times each algorithm on the same graph. Building the graph and its structures is not timed. */
    private static void run(String experiment, String family, Supplier<Graph> input, String... algorithms) {
        Graph g = input.get();
        double[] reference = null;
        for (String algorithm : algorithms) {
            if (algorithm.equals(HEAP)) g.buildAdjacency();
            if (algorithm.equals(ARRAY)) g.buildMatrix();
            System.gc();

            for (int i = 0; i < WARMUPS; i++) solve(algorithm, g);
            double[] ms = new double[REPS];
            Result r = null;
            long allocated = 0;
            for (int i = 0; i < REPS; i++) {
                long bytes = THREADS.getCurrentThreadAllocatedBytes();
                long start = System.nanoTime();
                r = solve(algorithm, g);
                ms[i] = (System.nanoTime() - start) / 1e6;
                allocated = THREADS.getCurrentThreadAllocatedBytes() - bytes;
                raw.printf(Locale.ROOT, "%s,%s,%d,%d,%s,%d,%.6f%n",
                        experiment, family, g.n, g.edgeCount(), algorithm, i + 1, ms[i]);
            }

            String agrees = "first";
            if (r.negativeCycle != null) agrees = "cycle";
            else if (reference == null) reference = r.dist;
            else agrees = Arrays.equals(reference, r.dist) ? "yes" : "NO";

            double inputMb = switch (algorithm) {
                case HEAP -> ((g.n + 1) * 4.0 + g.edgeCount() * 12.0) / 1e6;   // adjacency lists
                case ARRAY -> (double) g.n * g.n * 8 / 1e6;                    // matrix
                default -> g.edgeCount() * 16.0 / 1e6;                         // edge list
            };
            Arrays.sort(ms);
            double median = (ms[4] + ms[5]) / 2;
            summary.printf(Locale.ROOT, "%s,%s,%d,%d,%s,%.6f,%.6f,%.6f,%d,%d,%d,%d,%d,%d,%d,%.1f,%.3f,%s%n",
                    experiment, family, g.n, g.edgeCount(), algorithm, median, ms[2], ms[7],
                    r.relaxations, r.inserts, r.extractMins, r.decreaseKeys, r.heapSwaps, r.scans, r.rounds,
                    allocated / 1024.0, inputMb, agrees);
            summary.flush();
            System.out.printf(Locale.ROOT, "%-10s %-14s V=%-6d E=%-9d %-13s %10.3f ms  %s%n",
                    experiment, family, g.n, g.edgeCount(), algorithm, median, agrees);
        }
    }

    private static Graph negativeEdges(Graph g) {
        return Generators.withPotentials(g, Generators.potentials(g.n, 200, SEED + 1));
    }

    private static List<Integer> sizes(Integer... all) {
        return Arrays.stream(all).filter(n -> !quick || n <= 500).toList();
    }

    private static void experiments() {
        // 1. growing size, three graph shapes
        for (int n : sizes(100, 250, 500, 1000, 2000, 5000, 10000)) {
            String[] algorithms = n <= 5000 ? new String[] {HEAP, ARRAY, BF} : new String[] {HEAP, BF};
            run("size", "sparse", () -> Generators.random(n, 4L * n, SEED), algorithms);
        }
        for (int n : sizes(100, 250, 500, 1000, 2000, 5000)) {
            run("size", "dense", () -> Generators.random(n, (long) n * (n - 1) / 2, SEED), HEAP, ARRAY, BF);
            run("size", "complete", () -> Generators.random(n, (long) n * (n - 1), SEED), HEAP, ARRAY, BF);
        }
        for (int side : quick ? new int[] {10, 22} : new int[] {10, 22, 32, 45, 71, 100}) {
            String[] algorithms = side <= 71 ? new String[] {HEAP, ARRAY, BF} : new String[] {HEAP, BF};
            run("size", "grid", () -> Generators.grid(side, SEED), algorithms);
        }

        // 2. density sweep at a fixed size
        int v = quick ? 500 : 2000;
        long all = (long) v * (v - 1);
        for (long m : new long[] {4L * v, all / 100, all / 20, all / 10, all / 4, all / 2, all * 3 / 4, all})
            run("density", "random", () -> Generators.random(v, m, SEED), HEAP, ARRAY, BF);

        // 3. worst cases
        for (int n : sizes(100, 250, 500, 1000, 2000, 5000))
            run("worst", "decreaseKey", () -> Generators.decreaseKeyWorstCase(n), HEAP, ARRAY);
        for (int n : sizes(100, 250, 500, 1000, 2000, 5000, 10000))
            run("worst", "backwardsPath", () -> Generators.backwardsPath(n), BF);

        // 4. negative edges (no cycle), and with a planted negative cycle
        for (int n : sizes(100, 250, 500, 1000, 2000, 5000)) {
            run("negative", "sparse", () -> negativeEdges(Generators.random(n, 4L * n, SEED)), BF);
            run("negative", "dense", () -> negativeEdges(Generators.random(n, (long) n * (n - 1) / 2, SEED)), BF);
        }
        for (int n : sizes(100, 250, 500, 1000, 2000, 5000, 10000))
            run("cycle", "sparse", () -> Generators.plantNegativeCycle(Generators.random(n, 4L * n, SEED), 10, SEED), BF);
        for (int n : sizes(100, 250, 500, 1000, 2000))   // all V rounds on a dense graph: capped
            run("cycle", "dense", () -> Generators.plantNegativeCycle(
                    Generators.random(n, (long) n * (n - 1) / 2, SEED), 10, SEED), BF);
    }

    public static void main(String[] args) throws Exception {
        quick = args.length > 0 && args[0].equals("--quick");
        Files.createDirectories(Path.of("data/bench"));
        Files.createDirectories(Path.of("results"));
        Files.writeString(Path.of("results/environment.txt"), String.format(
                "date: %s%njava: %s (%s)%nos: %s %s %s%ncpu: %s%nlogical processors: %d%nmax heap: %d MB%n"
                        + "seed: %d%nwarm-up runs: %d%ntimed runs: %d%nmode: %s%n",
                LocalDateTime.now(), System.getProperty("java.version"), System.getProperty("java.vm.name"),
                System.getProperty("os.name"), System.getProperty("os.version"), System.getProperty("os.arch"),
                System.getenv().getOrDefault("PROCESSOR_IDENTIFIER", "fill in by hand"),
                Runtime.getRuntime().availableProcessors(), Runtime.getRuntime().maxMemory() / (1024 * 1024),
                SEED, WARMUPS, REPS, quick ? "quick" : "full"));

        try (PrintWriter a = new PrintWriter(Files.newBufferedWriter(Path.of("data/bench/raw_runs.csv")));
             PrintWriter b = new PrintWriter(Files.newBufferedWriter(Path.of("results/summary.csv")))) {
            raw = a;
            summary = b;
            raw.println("experiment,family,V,E,algorithm,run,ms");
            summary.println("experiment,family,V,E,algorithm,median_ms,q1_ms,q3_ms,relaxations,inserts,"
                    + "extractMins,decreaseKeys,heapSwaps,scans,rounds,allocated_kb,input_mb,agrees");

            // warm up the Java compiler on all code paths before anything is recorded
            Graph w = Generators.random(300, 20000, 1);
            w.buildAdjacency();
            w.buildMatrix();
            for (int i = 0; i < 200; i++)
                for (String algorithm : new String[] {HEAP, ARRAY, BF}) solve(algorithm, w);

            experiments();
        }
        System.out.println("done: results/summary.csv, data/bench/raw_runs.csv, results/environment.txt");
    }
}