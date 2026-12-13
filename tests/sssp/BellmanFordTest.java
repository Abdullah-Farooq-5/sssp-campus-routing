package sssp;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BellmanFordTest {
    @Test void handlesNegativeEdge() {
        Graph g = new Graph(4);
        g.addEdge(0, 1, 2);
        g.addEdge(0, 2, 5);
        g.addEdge(2, 1, -4);
        g.addEdge(1, 3, 1);

        Result r = BellmanFord.solve(g, 0);

        assertNull(r.negativeCycle);
        assertArrayEquals(new double[] {0, 1, 5, 2}, r.dist);
        assertEquals(2, r.rounds);
    }

    @Test void findsNegativeCycle() {
        Graph g = new Graph(4);
        g.addEdge(0, 1, 1);
        g.addEdge(1, 2, 1);
        g.addEdge(2, 1, -3);
        g.addEdge(2, 3, 1);

        Result r = BellmanFord.solve(g, 0);

        assertNotNull(r.negativeCycle);
        assertEquals(2, r.negativeCycle.size());
    }
}