package sssp;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Every start and destination on campus: how often does saving battery mean a different route? */
public final class RouteSurvey {
    private static List<String[]> csv(String file) throws Exception {
        return Files.readAllLines(Path.of("data/campus", file)).stream().skip(1).map(l -> l.split(",")).toList();
    }

    public static void main(String[] args) throws Exception {
        String heightFile = args.length > 0 ? args[0] : "heights_smooth.csv";
        double regen = args.length > 1 ? Double.parseDouble(args[1]) : 0.6;

        List<String[]> vertices = csv("vertices.csv");
        int n = vertices.size();
        double[] height = csv(heightFile).stream().mapToDouble(f -> Double.parseDouble(f[1])).toArray();

        Graph time = new Graph(n), battery = new Graph(n);
        Map<Long, double[]> road = new HashMap<>();   // (u, v) -> {seconds, Wh} of the quickest road
        for (String[] f : csv("roads.csv")) {
            int u = Integer.parseInt(f[0]), v = Integer.parseInt(f[1]);
            double metres = Math.max(Double.parseDouble(f[2]), 0.01), climb = height[v] - height[u];
            double seconds = metres / CampusRoutes.speed(climb / metres);
            double wh = CampusRoutes.wattHours(metres, climb, regen);
            time.addEdge(u, v, seconds);
            battery.addEdge(u, v, wh);
            road.merge((long) u * n + v, new double[] {seconds, wh}, (a, b) -> a[0] <= b[0] ? a : b);
        }

        record Trip(int from, int to, double fastWh, double bestWh) {}
        List<Trip> different = new ArrayList<>();
        long pairs = 0, dijkstraWrong = 0, saveSmall = 0, saveLarge = 0;
        for (int s = 0; s < n; s++) {
            Result fast = HeapDijkstra.solve(time, s);
            Result best = BellmanFord.solve(battery, s);
            Result unsafe = HeapDijkstra.solveUnchecked(battery, s);
            for (int t = 0; t < n; t++) {
                if (t == s || fast.dist[t] == Double.POSITIVE_INFINITY) continue;
                pairs++;
                if (unsafe.dist[t] - best.dist[t] > 1e-6) dijkstraWrong++;
                double fastWh = 0;   // battery used if you simply take the fastest route
                for (int v = t; v != s; v = fast.parent[v]) fastWh += road.get((long) fast.parent[v] * n + v)[1];
                double saving = fastWh - best.dist[t];
                if (saving > 0.05) {
                    saveSmall++;
                    different.add(new Trip(s, t, fastWh, best.dist[t]));
                }
                if (saving > 0.5) saveLarge++;
            }
        }

        System.out.printf(Locale.ROOT, "%s, regen %.2f, %d trips%n", heightFile, regen, pairs);
        System.out.printf(Locale.ROOT, "battery route saves more than 0.05 Wh: %d (%.1f%%)%n",
                saveSmall, 100.0 * saveSmall / pairs);
        System.out.printf(Locale.ROOT, "battery route saves more than 0.5 Wh:  %d (%.1f%%)%n",
                saveLarge, 100.0 * saveLarge / pairs);
        System.out.printf(Locale.ROOT, "Dijkstra wrong on battery weights:     %d (%.2f%%)%n",
                dijkstraWrong, 100.0 * dijkstraWrong / pairs);
        System.out.println("biggest savings:");
        different.stream()
                .sorted((a, b) -> Double.compare(b.fastWh() - b.bestWh(), a.fastWh() - a.bestWh()))
                .limit(5)
                .forEach(t -> System.out.printf(Locale.ROOT, "  %.2f -> %.2f Wh  from \"%s, %s\" to \"%s, %s\"%n",
                        t.fastWh(), t.bestWh(), vertices.get(t.from())[2], vertices.get(t.from())[3],
                        vertices.get(t.to())[2], vertices.get(t.to())[3]));
    }
}