package sssp;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * SRTM heights are noisy over short roads. One pass moves each junction halfway towards the
 * average of its neighbours, giving nearer neighbours more weight (1 / road length).
 */
public final class HeightSmoother {
    record Edge(int from, int to, double metres) {}

    static double[] smooth(double[] height, List<Edge> edges, int passes) {
        double[] h = height.clone();
        for (int p = 0; p < passes; p++) {
            double[] sum = new double[h.length], weight = new double[h.length];
            for (Edge e : edges) {
                double w = 1 / Math.max(e.metres(), 1);
                sum[e.to()] += w * h[e.from()];
                weight[e.to()] += w;
                sum[e.from()] += w * h[e.to()];   // one-way roads still tell us about the ground
                weight[e.from()] += w;
            }
            double[] next = h.clone();
            for (int v = 0; v < h.length; v++)
                if (weight[v] > 0) next[v] = 0.5 * h[v] + 0.5 * sum[v] / weight[v];
            h = next;
        }
        return h;
    }

    private static long steeper(double[] h, List<Edge> edges, double limit) {
        return edges.stream().filter(e -> Math.abs(h[e.to()] - h[e.from()]) / e.metres() > limit).count();
    }

    public static void main(String[] args) throws Exception {
        int chosen = args.length > 0 ? Integer.parseInt(args[0]) : 3;
        Path dir = Path.of("data/campus");
        double[] raw = Files.readAllLines(dir.resolve("heights.csv")).stream().skip(1)
                .mapToDouble(line -> Double.parseDouble(line.split(",")[1])).toArray();
        List<Edge> edges = Files.readAllLines(dir.resolve("roads.csv")).stream().skip(1).map(line -> {
            String[] f = line.split(",");
            return new Edge(Integer.parseInt(f[0]), Integer.parseInt(f[1]), Double.parseDouble(f[2]));
        }).toList();

        System.out.println("passes  >1.8%  >5%  >10%  biggest height change (m)");
        for (int passes : new int[] {0, 1, 2, 3, 5, 10}) {
            double[] h = smooth(raw, edges, passes);
            double moved = 0;
            for (int v = 0; v < h.length; v++) moved = Math.max(moved, Math.abs(h[v] - raw[v]));
            System.out.printf(Locale.ROOT, "%6d  %5d  %3d  %4d  %.1f%n", passes,
                    steeper(h, edges, 0.018), steeper(h, edges, 0.05), steeper(h, edges, 0.10), moved);
        }

        double[] h = smooth(raw, edges, chosen);
        List<String> out = new ArrayList<>(List.of("vertex,height_m"));
        for (int v = 0; v < h.length; v++) out.add(String.format(Locale.ROOT, "%d,%.2f", v, h[v]));
        Files.write(dir.resolve("heights_smooth.csv"), out);
        System.out.println("saved heights_smooth.csv with " + chosen + " passes");
    }
}