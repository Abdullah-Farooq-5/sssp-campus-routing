package sssp;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import org.junit.jupiter.api.Test;

class RandomGraphTest {
    @Test void allAlgorithmsAgreeOnRandomGraphs() {
        Random rnd = new Random(251);
        for (int t = 0; t < 500; t++) {
            int n = 2 + rnd.nextInt(30);
            long m = n - 1 + rnd.nextInt((n - 1) * (n - 1) + 1);
            Graph g = Generators.random(n, m, t);
            Result bf = BellmanFord.solve(g, 0);
            Result heap = HeapDijkstra.solve(g, 0);
            Result array = ArrayDijkstra.solve(g, 0);
            assertArrayEquals(bf.dist, heap.dist, 1e-9, "seed " + t);
            assertArrayEquals(bf.dist, array.dist, 1e-9, "seed " + t);
            for (Result r : new Result[] {bf, heap, array}) assertNull(Verifier.check(g, 0, r), "seed " + t);
        }
    }

    @Test void negativeEdgesWithoutCycles() {
        for (int t = 0; t < 300; t++) {
            int n = 2 + t % 30;
            Graph g = Generators.random(n, Math.min(3L * n, (long) n * (n - 1)), t);
            int[] p = Generators.potentials(n, 200, t);
            double[] original = BellmanFord.solve(g, 0).dist;
            Result r = BellmanFord.solve(Generators.withPotentials(g, p), 0);
            assertNull(r.negativeCycle, "seed " + t);
            for (int v = 0; v < n; v++) assertEquals(original[v] + p[0] - p[v], r.dist[v], 1e-9, "seed " + t);
        }
    }

    @Test void plantedCyclesAreFound() {
        for (int t = 0; t < 300; t++) {
            int n = 2 + t % 40;
            Graph base = Generators.random(n, Math.min(3L * n, (long) n * (n - 1)), t);
            Graph g = Generators.plantNegativeCycle(base, 2 + t % (n - 1), t);
            Result r = BellmanFord.solve(g, 0);
            assertNotNull(r.negativeCycle, "seed " + t);
            assertNull(Verifier.check(g, 0, r), "seed " + t);
        }
    }

    @Test void worstCaseInputsBehaveAsDesigned() {
        int n = 200;
        Result heap = HeapDijkstra.solve(Generators.decreaseKeyWorstCase(n), 0);
        assertEquals((long) (n - 1) * (n - 2) / 2, heap.decreaseKeys);
        assertTrue(heap.heapSwaps > 4 * heap.decreaseKeys);
        assertEquals(n, BellmanFord.solve(Generators.backwardsPath(n), 0).rounds);
    }
}