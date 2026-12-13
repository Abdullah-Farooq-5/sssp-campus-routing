package sssp;

import java.util.Arrays;
import java.util.List;

/** Output of one shortest-path run. */
public final class Result {
    public final double[] dist;
    public final int[] parent;
    /** A reachable negative cycle in edge order, or null. If set, dist and parent are meaningless. */
    public List<Integer> negativeCycle;
    public long relaxations;   // edges examined
    public long inserts, extractMins, decreaseKeys, heapSwaps;
    public long scans;         // entries checked while searching for the minimum
    public long rounds;        // Bellman-Ford passes

    Result(int n, int source) {
        if (source < 0 || source >= n) throw new IllegalArgumentException("bad source " + source);
        dist = new double[n];
        parent = new int[n];
        Arrays.fill(dist, Double.POSITIVE_INFINITY);
        Arrays.fill(parent, -1);
        dist[source] = 0;
    }
}   