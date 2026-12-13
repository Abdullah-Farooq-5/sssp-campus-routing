package sssp;

import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** Turns an OpenStreetMap XML export into a road graph: junctions and dead ends become vertices. */
public final class CampusBuilder {
    /** Road types an e-bike can use. Footways, paths, steps and tracks are left out. */
    private static final Set<String> RIDEABLE = Set.of(
            "primary", "primary_link", "secondary", "secondary_link", "tertiary", "tertiary_link",
            "unclassified", "residential", "living_street", "service", "road", "cycleway");

    public record Point(long osmId, double lat, double lon) {}
    public record Road(int from, int to, double metres, String type, String name) {}
    public record Campus(List<Point> vertices, List<Road> roads) {}
    private record Way(List<Long> nodes, String type, String name, boolean forward, boolean backward) {}

    public static Campus load(Path osm) throws Exception {
        var doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(osm.toFile());

        Map<Long, Point> points = new HashMap<>();
        NodeList nodes = doc.getElementsByTagName("node");
        for (int i = 0; i < nodes.getLength(); i++) {
            Element e = (Element) nodes.item(i);
            long id = Long.parseLong(e.getAttribute("id"));
            points.put(id, new Point(id, Double.parseDouble(e.getAttribute("lat")),
                    Double.parseDouble(e.getAttribute("lon"))));
        }

        List<Way> ways = new ArrayList<>();
        Map<String, Integer> skipped = new TreeMap<>();
        NodeList wayList = doc.getElementsByTagName("way");
        for (int i = 0; i < wayList.getLength(); i++) {
            Element e = (Element) wayList.item(i);
            Map<String, String> tags = new HashMap<>();
            NodeList tagList = e.getElementsByTagName("tag");
            for (int t = 0; t < tagList.getLength(); t++) {
                Element tag = (Element) tagList.item(t);
                tags.put(tag.getAttribute("k"), tag.getAttribute("v"));
            }
            String type = tags.getOrDefault("highway", "");
            if (!RIDEABLE.contains(type)) {
                skipped.merge(type, 1, Integer::sum);
                continue;
            }
            List<Long> refs = new ArrayList<>();
            NodeList nd = e.getElementsByTagName("nd");
            for (int k = 0; k < nd.getLength(); k++) {
                long ref = Long.parseLong(((Element) nd.item(k)).getAttribute("ref"));
                if (points.containsKey(ref)) refs.add(ref);
            }
            if (refs.size() < 2) continue;
            String oneway = tags.getOrDefault("oneway", "");
            boolean roundabout = "roundabout".equals(tags.get("junction")) && !oneway.equals("no");
            boolean forward = !oneway.equals("-1");
            boolean backward = !(oneway.equals("yes") || oneway.equals("true") || oneway.equals("1") || roundabout);
            ways.add(new Way(refs, type, tags.getOrDefault("name", ""), forward, backward));
        }
        System.out.println("rideable ways: " + ways.size() + ", skipped by type: " + skipped);

        // A point used twice or more is a junction; way ends count as 2 so they are always kept.
        Map<Long, Integer> uses = new HashMap<>();
        for (Way w : ways) {
            for (int k = 0; k < w.nodes().size(); k++) {
                boolean end = k == 0 || k == w.nodes().size() - 1;
                uses.merge(w.nodes().get(k), end ? 2 : 1, Integer::sum);
            }
        }

        List<Point> vertices = new ArrayList<>();
        Map<Long, Integer> index = new HashMap<>();
        List<Road> roads = new ArrayList<>();
        for (Way w : ways) {
            long start = w.nodes().get(0);
            double metres = 0;
            for (int k = 1; k < w.nodes().size(); k++) {
                long here = w.nodes().get(k);
                metres += distance(points.get(w.nodes().get(k - 1)), points.get(here));
                if (uses.get(here) < 2) continue;                 // just a bend in the road
                int u = vertex(start, points, index, vertices);
                int v = vertex(here, points, index, vertices);
                if (u != v) {
                    if (w.forward()) roads.add(new Road(u, v, metres, w.type(), w.name()));
                    if (w.backward()) roads.add(new Road(v, u, metres, w.type(), w.name()));
                }
                start = here;
                metres = 0;
            }
        }
        return largestConnectedPart(vertices, roads);
    }

    private static int vertex(long id, Map<Long, Point> points, Map<Long, Integer> index, List<Point> vertices) {
        return index.computeIfAbsent(id, key -> {
            vertices.add(points.get(key));
            return vertices.size() - 1;
        });
    }

    /** Haversine distance in metres. */
    static double distance(Point a, Point b) {
        double lat = Math.toRadians(b.lat() - a.lat()), lon = Math.toRadians(b.lon() - a.lon());
        double h = Math.pow(Math.sin(lat / 2), 2)
                + Math.cos(Math.toRadians(a.lat())) * Math.cos(Math.toRadians(b.lat()))
                * Math.pow(Math.sin(lon / 2), 2);
        return 2 * 6_371_000 * Math.asin(Math.sqrt(h));
    }

    /** Keeps the biggest set of vertices that can all reach each other (strongly connected). */
    private static Campus largestConnectedPart(List<Point> vertices, List<Road> roads) {
        int n = vertices.size();
        List<List<Integer>> out = new ArrayList<>(), in = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(new ArrayList<>());
            in.add(new ArrayList<>());
        }
        for (Road r : roads) {
            out.get(r.from()).add(r.to());
            in.get(r.to()).add(r.from());
        }
        boolean[] assigned = new boolean[n];
        List<Integer> best = new ArrayList<>();
        for (int s = 0; s < n; s++) {
            if (assigned[s]) continue;
            boolean[] reachable = reach(s, out), reaching = reach(s, in);
            List<Integer> part = new ArrayList<>();
            for (int v = 0; v < n; v++)
                if (reachable[v] && reaching[v]) {
                    part.add(v);
                    assigned[v] = true;
                }
            if (part.size() > best.size()) best = part;
        }
        int[] renumber = new int[n];
        java.util.Arrays.fill(renumber, -1);
        List<Point> keptVertices = new ArrayList<>();
        for (int v : best) {
            renumber[v] = keptVertices.size();
            keptVertices.add(vertices.get(v));
        }
        List<Road> keptRoads = new ArrayList<>();
        for (Road r : roads)
            if (renumber[r.from()] >= 0 && renumber[r.to()] >= 0)
                keptRoads.add(new Road(renumber[r.from()], renumber[r.to()], r.metres(), r.type(), r.name()));
        System.out.println("junctions before cleanup: " + n + ", dropped as cut off: " + (n - best.size()));
        return new Campus(keptVertices, keptRoads);
    }

    private static boolean[] reach(int s, List<List<Integer>> next) {
        boolean[] seen = new boolean[next.size()];
        var queue = new ArrayDeque<Integer>();
        seen[s] = true;
        queue.add(s);
        while (!queue.isEmpty())
            for (int v : next.get(queue.poll()))
                if (!seen[v]) {
                    seen[v] = true;
                    queue.add(v);
                }
        return seen;
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: CampusBuilder <file.osm> <output folder>");
            System.exit(2);
        }
        Campus c = load(Path.of(args[0]));
        Path dir = Path.of(args[1]);
        Files.createDirectories(dir);
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(dir.resolve("vertices.csv")))) {
            w.println("vertex,osm_id,lat,lon");
            for (int i = 0; i < c.vertices().size(); i++) {
                Point p = c.vertices().get(i);
                w.printf(Locale.ROOT, "%d,%d,%.7f,%.7f%n", i, p.osmId(), p.lat(), p.lon());
            }
        }
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(dir.resolve("roads.csv")))) {
            w.println("from,to,metres,type,name");
            for (Road r : c.roads())
                w.printf(Locale.ROOT, "%d,%d,%.2f,%s,%s%n",
                        r.from(), r.to(), r.metres(), r.type(), r.name().replace(',', ' '));
        }
        double km = c.roads().stream().mapToDouble(Road::metres).sum() / 1000;
        System.out.printf("graph: %d vertices, %d directed edges, %.1f km of directed road%n",
                c.vertices().size(), c.roads().size(), km);
    }
}