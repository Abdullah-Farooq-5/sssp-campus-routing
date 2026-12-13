package sssp;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class HeapDijkstraTest {
    @Test void matchesBellmanFord() {
        Graph g = new Graph(4);
        g.addEdge(0, 1, 4);
        g.addEdge(0, 2, 1);
        g.addEdge(2, 1, 2);
        g.addEdge(1, 3, 1);
        g.addEdge(2, 3, 5);

        Result r = HeapDijkstra.solve(g, 0);

        assertArrayEquals(new double[] {0, 3, 1, 4}, r.dist);
        assertArrayEquals(BellmanFord.solve(g, 0).dist, r.dist);
        assertEquals(2, r.decreaseKeys);
    }

    @Test void negativeEdgeBreaksDijkstra() {
        Graph g = new Graph(4);
        g.addEdge(0, 1, 2);
        g.addEdge(0, 2, 5);
        g.addEdge(2, 1, -4);
        g.addEdge(1, 3, 1);

        assertThrows(IllegalArgumentException.class, () -> HeapDijkstra.solve(g, 0));
        assertEquals(3, HeapDijkstra.solveUnchecked(g, 0).dist[3]);   // correct answer is 2
    }
}