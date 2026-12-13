package sssp;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Fastest and least-battery e-bike routes between two points on campus. */
public final class CampusRoutes {
    // Assumed typical values; state them in the report.
    static final double MASS = 100;            // kg, rider plus bike
    static final double ROLLING = 0.008;       // rolling resistance coefficient
    static final double AIR = 0.5 * 1.15 * 0.6; // 0.5 * air density * drag area
    static final double POWER = 250;           // W available at the wheel
    static final double TOP_SPEED = 25 / 3.6;  // m/s
    static final double MOTOR = 0.8;           // motor efficiency
    static final double G = 9.81;

    /** Speed in m/s on a slope: as fast as the power allows, capped at the top speed. */
    static double speed(double grade) {
        double low = 0.1, high = TOP_SPEED;
        for (int i = 0; i < 50; i++) {
            double v = (low + high) / 2;
            double force = MASS * G * (ROLLING + grade) + AIR * v * v;
            if (force * v > POWER) high = v; else low = v;
        }
        return low;
    }

    /** Battery used on a road in watt-hours; negative means the battery gains charge. */
    static double wattHours(double metres, double climb, double regen) {
        double v = speed(climb / metres);
        double joules = (MASS * G * ROLLING + AIR * v * v) * metres + MASS * G * climb;
        return (joules >= 0 ? joules / MOTOR : joules * regen) / 3600;
    }

    private record Road(int from, int to, double metres, double climb) {}

    private static List<String[]> csv(String file) throws Exception {
        return Files.readAllLines(Path.of("data/campus", file)).stream().skip(1).map(l -> l.split(",")).toList();
    }

    private static int nearest(List<CampusBuilder.Point> points, double lat, double lon) {
        var target = new CampusBuilder.Point(0, lat, lon);
        int best = 0;
        for (int v = 1; v < points.size(); v++)
            if (CampusBuilder.distance(points.get(v), target) < CampusBuilder.distance(points.get(best), target)) best = v;
        System.out.printf(Locale.ROOT, "snapped to junction %d (%.0f m away)%n",
                best, CampusBuilder.distance(points.get(best), target));
        return best;
    }

    private static void describe(String title, List<Road> roads, Graph g, Result r, int from, int to, double regen) {
        if (r.negativeCycle != null) throw new IllegalStateException("unexpected negative cycle");
        if (r.dist[to] == Double.POSITIVE_INFINITY) {
            System.out.println(title + ": no route");
            return;
        }
        double metres = 0, seconds = 0, energy = 0;
        List<Integer> path = new ArrayList<>(List.of(to));
        for (int v = to; v != from; v = r.parent[v]) {
            int p = r.parent[v];
            for (int e = 0; e < g.edgeCount(); e++) {   // find the road the algorithm used
                if (g.from(e) == p && g.to(e) == v && Math.abs(r.dist[p] + g.weight(e) - r.dist[v]) < 1e-6) {
                    Road road = roads.get(e);
                    metres += road.metres();
                    seconds += road.metres() / speed(road.climb() / road.metres());
                    energy += wattHours(road.metres(), road.climb(), regen);
                    break;
                }
            }
            path.add(0, p);
        }
        System.out.printf(Locale.ROOT, "%-14s %.0f m, %.1f min, %.2f Wh, %d junctions%n",
                title, metres, seconds / 60, energy, path.size());
        System.out.println("  via " + path);
    }

    public static void main(String[] args) throws Exception {
        String[] n = String.join(" ", args).trim().split("[,\\s]+");
        if (n.length < 4) {
            System.err.println("usage: CampusRoutes lat1,lon1 lat2,lon2 [heights file] [regen 0..1]");
            System.exit(2);
        }
        String heightFile = n.length > 4 ? n[4] : "heights_smooth.csv";
        double regen = n.length > 5 ? Double.parseDouble(n[5]) : 0.6;

        List<CampusBuilder.Point> points = csv("vertices.csv").stream()
                .map(f -> new CampusBuilder.Point(Long.parseLong(f[1]),
                        Double.parseDouble(f[2]), Double.parseDouble(f[3])))
                .toList();
        double[] height = csv(heightFile).stream().mapToDouble(f -> Double.parseDouble(f[1])).toArray();
        List<Road> roads = csv("roads.csv").stream().map(f -> {
            int u = Integer.parseInt(f[0]), v = Integer.parseInt(f[1]);
            return new Road(u, v, Math.max(Double.parseDouble(f[2]), 0.01), height[v] - height[u]);
        }).toList();

        Graph time = new Graph(points.size()), battery = new Graph(points.size());
        int negative = 0;
        for (Road road : roads) {
            time.addEdge(road.from(), road.to(), road.metres() / speed(road.climb() / road.metres()));
            double wh = wattHours(road.metres(), road.climb(), regen);
            battery.addEdge(road.from(), road.to(), wh);
            if (wh < 0) negative++;
        }

        int from = nearest(points, Double.parseDouble(n[0]), Double.parseDouble(n[1]));
        int to = nearest(points, Double.parseDouble(n[2]), Double.parseDouble(n[3]));
        System.out.printf("%s, regen %.2f: %d of %d roads recharge the battery%n",
                heightFile, regen, negative, roads.size());

        describe("fastest", roads, time, HeapDijkstra.solve(time, from), from, to, regen);
        Result correct = BellmanFord.solve(battery, from);
        describe("least battery", roads, battery, correct, from, to, regen);

        Result unsafe = HeapDijkstra.solveUnchecked(battery, from);
        int wrong = 0;
        for (int v = 0; v < points.size(); v++)
            if (unsafe.dist[v] - correct.dist[v] > 1e-6) wrong++;
        System.out.printf("Dijkstra on battery weights is wrong for %d of %d destinations%n", wrong, points.size());
    }
}