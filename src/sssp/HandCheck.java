package sssp;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Cuts a 10-junction piece out of the campus graph, small enough to solve by hand. */
public final class HandCheck {
    private static final int SIZE = 10;

    public static void main(String[] args) throws Exception {
        int start = args.length > 0 ? Integer.parseInt(args[0]) : 0;
        List<String[]> roads = Files.readAllLines(Path.of("data/campus/roads.csv")).stream()
                .skip(1).map(line -> line.split(",")).toList();

        // breadth-first: keep adding neighbours until we have 10 junctions
        List<Integer> chosen = new ArrayList<>(List.of(start));
        for (int i = 0; i < chosen.size() && chosen.size() < SIZE; i++)
            for (String[] r : roads) {
                int u = Integer.parseInt(r[0]), v = Integer.parseInt(r[1]);
                if (u == chosen.get(i) && !chosen.contains(v) && chosen.size() < SIZE) chosen.add(v);
            }

        // roads with both ends inside the piece, renumbered 0..9, whole metres
        Map<Integer, Long> edges = new TreeMap<>();
        for (String[] r : roads) {
            int u = chosen.indexOf(Integer.parseInt(r[0])), v = chosen.indexOf(Integer.parseInt(r[1]));
            if (u < 0 || v < 0 || u == v) continue;
            edges.merge(u * SIZE + v, Math.round(Double.parseDouble(r[2])), Math::min);
        }

        List<String> out = new ArrayList<>(List.of(chosen.size() + " " + edges.size() + " 0"));
        edges.forEach((key, metres) -> out.add(key / SIZE + " " + key % SIZE + " " + metres));
        Files.write(Path.of("tests/samples/campus10.txt"), out);

        System.out.println("new number = campus junction");
        for (int i = 0; i < chosen.size(); i++) System.out.println("  " + i + " = " + chosen.get(i));
        System.out.println("roads (from -> to : metres)");
        edges.forEach((key, metres) -> System.out.println("  " + key / SIZE + " -> " + key % SIZE + " : " + metres));
    }
}