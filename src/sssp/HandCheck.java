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
        List<String[]> roads = Files.readAllLines(Path.of("data/campus/roads.csv")).stream()
                .skip(1).map(line -> line.split(",")).toList();
        int start = args.length > 0 ? Integer.parseInt(args[0]) : mostLoops(roads);
        List<Integer> chosen = piece(roads, start);
        Map<Integer, Long> edges = roadsInside(roads, chosen);

        List<String> out = new ArrayList<>(List.of(chosen.size() + " " + edges.size() + " 0"));
        edges.forEach((key, metres) -> out.add(key / SIZE + " " + key % SIZE + " " + metres));
        Files.write(Path.of("tests/samples/campus10.txt"), out);

        System.out.println("new number = campus junction");
        for (int i = 0; i < chosen.size(); i++) System.out.println("  " + i + " = " + chosen.get(i));
        System.out.println("roads (from -> to : metres)");
        edges.forEach((key, metres) -> System.out.println("  " + key / SIZE + " -> " + key % SIZE + " : " + metres));
    }

    /** Breadth-first: keep adding neighbours until we have 10 junctions. */
    private static List<Integer> piece(List<String[]> roads, int start) {
        List<Integer> chosen = new ArrayList<>(List.of(start));
        for (int i = 0; i < chosen.size() && chosen.size() < SIZE; i++)
            for (String[] r : roads) {
                int u = Integer.parseInt(r[0]), v = Integer.parseInt(r[1]);
                if (u == chosen.get(i) && !chosen.contains(v) && chosen.size() < SIZE) chosen.add(v);
            }
        return chosen;
    }

    /** Roads with both ends inside the piece, renumbered 0..9, in whole metres. */
    private static Map<Integer, Long> roadsInside(List<String[]> roads, List<Integer> chosen) {
        Map<Integer, Long> edges = new TreeMap<>();
        for (String[] r : roads) {
            int u = chosen.indexOf(Integer.parseInt(r[0])), v = chosen.indexOf(Integer.parseInt(r[1]));
            if (u < 0 || v < 0 || u == v) continue;
            edges.merge(u * SIZE + v, Math.round(Double.parseDouble(r[2])), Math::min);
        }
        return edges;
    }

    /** The start whose 10-junction piece has the most roads, so there are real choices. */
    private static int mostLoops(List<String[]> roads) {
        int best = 0, bestCount = -1;
        for (int start : roads.stream().mapToInt(r -> Integer.parseInt(r[0])).distinct().toArray()) {
            List<Integer> chosen = piece(roads, start);
            int count = roadsInside(roads, chosen).size();
            if (chosen.size() == SIZE && count > bestCount) {
                best = start;
                bestCount = count;
            }
        }
        System.out.println("using starting junction " + best);
        return best;
    }
}