package sssp;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ArrayDijkstraTest {
    @Test void allThreeAgree() {
        Graph g = new Graph(5);      // vertex 4 has no edges, so it is unreachable
        g.addEdge(0, 1, 4);
        g.addEdge(0, 2, 1);
        g.addEdge(2, 1, 2);
        g.addEdge(1, 3, 1);
        g.addEdge(2, 3, 5);

        double[] expected = {0, 3, 1, 4, Double.POSITIVE_INFINITY};

        assertArrayEquals(expected, ArrayDijkstra.solve(g, 0).dist);
        assertArrayEquals(expected, HeapDijkstra.solve(g, 0).dist);
        assertArrayEquals(expected, BellmanFord.solve(g, 0).dist);
    }

    @Test void refusesNegativeEdges() {
        Graph g = new Graph(2);
        g.addEdge(0, 1, -1);
        assertThrows(IllegalArgumentException.class, () -> ArrayDijkstra.solve(g, 0));
    }
}