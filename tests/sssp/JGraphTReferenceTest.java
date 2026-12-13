package sssp;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.util.Random;
import org.jgrapht.alg.shortestpath.BellmanFordShortestPath;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.jgrapht.graph.DirectedWeightedPseudograph;
import org.junit.jupiter.api.Test;

class JGraphTReferenceTest {
    @Test void heapDijkstraMatchesJGraphT() {
        Random rnd = new Random(15);
        for (int t = 0; t < 300; t++) {
            int n = 2 + rnd.nextInt(30);
            Graph g = Generators.random(n, n - 1 + rnd.nextInt((n - 1) * (n - 1) + 1), t);
            var j = new DirectedWeightedPseudograph<Integer, DefaultWeightedEdge>(DefaultWeightedEdge.class);
            for (int v = 0; v < n; v++) j.addVertex(v);
            for (int e = 0; e < g.edgeCount(); e++) j.setEdgeWeight(j.addEdge(g.from(e), g.to(e)), g.weight(e));
            var paths = new BellmanFordShortestPath<>(j).getPaths(0);
            double[] ref = new double[n];
            for (int v = 0; v < n; v++) ref[v] = paths.getWeight(v);
            assertArrayEquals(ref, HeapDijkstra.solve(g, 0).dist, 1e-9);
        }
    }
}