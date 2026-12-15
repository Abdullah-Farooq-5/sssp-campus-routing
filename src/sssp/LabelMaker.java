package sssp;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Turns places.csv (name,lat,lon) into labels.csv (vertex,name) using the nearest junction. */
public final class LabelMaker {
    public static void main(String[] args) throws Exception {
        Path dir = Path.of("data/campus");
        List<String[]> vertices = Files.readAllLines(dir.resolve("vertices.csv")).stream()
                .skip(1).map(l -> l.split(",")).toList();
        List<String> out = new ArrayList<>(List.of("vertex,name"));
        for (String line : Files.readAllLines(dir.resolve("places.csv"))) {
            if (line.isBlank() || line.startsWith("name,")) continue;
            int b = line.lastIndexOf(','), a = line.lastIndexOf(',', b - 1);
            String name = line.substring(0, a).trim();
            var target = new CampusBuilder.Point(0, Double.parseDouble(line.substring(a + 1, b).trim()),
                    Double.parseDouble(line.substring(b + 1).trim()));
            int best = 0;
            double bestMetres = Double.MAX_VALUE;
            for (int v = 0; v < vertices.size(); v++) {
                double m = CampusBuilder.distance(target, new CampusBuilder.Point(0,
                        Double.parseDouble(vertices.get(v)[2]), Double.parseDouble(vertices.get(v)[3])));
                if (m < bestMetres) { bestMetres = m; best = v; }
            }
            out.add(best + "," + name);
            System.out.printf(Locale.ROOT, "%-28s -> junction %d (%.0f m away)%s%n", name, best, bestMetres,
                    bestMetres > 40 ? "   <-- far, check the coordinates" : "");
        }
        Files.write(dir.resolve("labels.csv"), out);
        System.out.println("saved data/campus/labels.csv");
    }
}