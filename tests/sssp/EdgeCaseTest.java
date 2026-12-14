package sssp;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class EdgeCaseTest {
    private static void allThreeGive(Graph g, double... expected) {
        assertArrayEquals(expected, BellmanFord.solve(g, 0).dist);
        assertArrayEquals(expected, HeapDijkstra.solve(g, 0).dist);
        assertArrayEquals(expected, ArrayDijkstra.solve(g, 0).dist);
    }

    @Test void singleVertex() {
        allThreeGive(new Graph(1), 0);
    }

    @Test void equalLengthPaths() {
        Graph g = new Graph(4);
        g.addEdge(0, 1, 1);
        g.addEdge(0, 2, 1);
        g.addEdge(1, 3, 1);
        g.addEdge(2, 3, 1);
        allThreeGive(g, 0, 1, 1, 2);
    }

    @Test void parallelEdgesAndZeroWeights() {
        Graph g = new Graph(3);
        g.addEdge(0, 1, 7);
        g.addEdge(0, 1, 3);
        g.addEdge(1, 2, 0);
        allThreeGive(g, 0, 3, 3);
    }

    @Test void positiveSelfLoopChangesNothing() {
        Graph g = new Graph(2);
        g.addEdge(0, 0, 5);
        g.addEdge(0, 1, 2);
        allThreeGive(g, 0, 2);
    }

    @Test void negativeSelfLoopIsACycle() {
        Graph g = new Graph(2);
        g.addEdge(0, 1, 2);
        g.addEdge(1, 1, -1);
        assertEquals(java.util.List.of(1), BellmanFord.solve(g, 0).negativeCycle);
    }
}