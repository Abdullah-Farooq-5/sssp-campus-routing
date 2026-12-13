package sssp;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** Slope between the two campus junctions nearest to two map coordinates. */
public final class SlopeCheck {
    private static List<String> rows(String file) throws Exception {
        return Files.readAllLines(Path.of("data/campus", file)).stream().skip(1).toList();
    }

    private static CampusBuilder.Point point(String row) {
        String[] f = row.split(",");
        return new CampusBuilder.Point(Long.parseLong(f[1]), Double.parseDouble(f[2]), Double.parseDouble(f[3]));
    }

    private static double height(List<String> rows, int v) {
        return Double.parseDouble(rows.get(v).split(",")[1]);
    }

    public static void main(String[] args) throws Exception {
        String[] n = String.join(" ", args).trim().split("[,\\s]+");
        if (n.length != 4) {
            System.err.println("usage: SlopeCheck lat1,lon1 lat2,lon2");
            System.exit(2);
        }
        List<String> vertices = rows("vertices.csv");
        int[] found = new int[2];
        for (int i = 0; i < 2; i++) {
            var target = new CampusBuilder.Point(0, Double.parseDouble(n[2 * i]), Double.parseDouble(n[2 * i + 1]));
            for (int v = 1; v < vertices.size(); v++)
                if (CampusBuilder.distance(point(vertices.get(v)), target)
                        < CampusBuilder.distance(point(vertices.get(found[i])), target)) found[i] = v;
            System.out.printf(Locale.ROOT, "point %d: junction %d, %.0f m from where you clicked%n",
                    i + 1, found[i], CampusBuilder.distance(point(vertices.get(found[i])), target));
        }
        double metres = CampusBuilder.distance(point(vertices.get(found[0])), point(vertices.get(found[1])));
        if (metres < 1) {
            System.out.println("both points snapped to the same junction; pick points further apart");
            return;
        }
        System.out.printf(Locale.ROOT, "straight-line distance: %.0f m%n", metres);
        for (String file : new String[] {"heights.csv", "heights_smooth.csv"}) {
            List<String> h = rows(file);
            double from = height(h, found[0]), to = height(h, found[1]);
            System.out.printf(Locale.ROOT, "%-18s %.1f m -> %.1f m, change %+.1f m, slope %+.1f%%%n",
                    file, from, to, to - from, 100 * (to - from) / metres);
        }
    }
}