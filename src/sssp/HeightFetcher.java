package sssp;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Downloads a height for every campus vertex (SRTM 30 m via Open-Topo-Data) and reports road slopes. */
public final class HeightFetcher {
    private static final String API = "https://api.opentopodata.org/v1/srtm30m?locations=";
    private static final int BATCH = 100;   // public API limit, at most 1 request per second
    private static final Pattern ELEVATION = Pattern.compile("\"elevation\"\\s*:\\s*(null|-?[0-9.]+)");

    static List<Double> parse(String json) {
        List<Double> heights = new ArrayList<>();
        var m = ELEVATION.matcher(json);
        while (m.find()) {
            if (m.group(1).equals("null")) throw new IllegalStateException("a point has no height data");
            heights.add(Double.parseDouble(m.group(1)));
        }
        return heights;
    }

    private static List<Double> fetch(List<String> locations) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newHttpClient();
        List<Double> all = new ArrayList<>();
        for (int i = 0; i < locations.size(); i += BATCH) {
            List<String> batch = locations.subList(i, Math.min(i + BATCH, locations.size()));
            URI uri = URI.create(API + String.join("%7C", batch));   // %7C is the | separator
            var response = client.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200)
                throw new IOException("API error " + response.statusCode() + ": " + response.body());
            List<Double> heights = parse(response.body());
            if (heights.size() != batch.size()) throw new IOException("unexpected reply: " + response.body());
            all.addAll(heights);
            System.out.println("fetched " + all.size() + "/" + locations.size());
            Thread.sleep(1100);
        }
        return all;
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of(args.length > 0 ? args[0] : "data/campus");
        Path file = dir.resolve("heights.csv");

        if (!Files.exists(file)) {   // download once, then reuse the saved copy
            List<String> locations = new ArrayList<>();
            for (String line : Files.readAllLines(dir.resolve("vertices.csv")).stream().skip(1).toList()) {
                String[] f = line.split(",");
                locations.add(f[2] + "," + f[3]);
            }
            List<Double> heights = fetch(locations);
            List<String> out = new ArrayList<>(List.of("vertex,height_m"));
            for (int v = 0; v < heights.size(); v++) out.add(v + "," + heights.get(v));
            Files.write(file, out);
        }

        double[] h = Files.readAllLines(file).stream().skip(1)
                .mapToDouble(line -> Double.parseDouble(line.split(",")[1])).toArray();
        report(h, Files.readAllLines(dir.resolve("roads.csv")).stream().skip(1).toList());
    }

    private static void report(double[] h, List<String> roads) {
        var range = java.util.Arrays.stream(h).summaryStatistics();
        System.out.printf(Locale.ROOT, "heights: %.0f m to %.0f m%n", range.getMin(), range.getMax());

        record Slope(int from, int to, double metres, double grade) {}
        List<Slope> slopes = new ArrayList<>();
        for (String line : roads) {
            String[] f = line.split(",");
            int u = Integer.parseInt(f[0]), v = Integer.parseInt(f[1]);
            double metres = Double.parseDouble(f[2]);
            slopes.add(new Slope(u, v, metres, (h[v] - h[u]) / metres));
        }
        for (double limit : new double[] {0.018, 0.05, 0.10, 0.20}) {
            long count = slopes.stream().filter(s -> Math.abs(s.grade()) > limit).count();
            System.out.printf(Locale.ROOT, "edges steeper than %.1f%%: %d of %d%n", limit * 100, count, slopes.size());
        }
        System.out.println("steepest edges:");
        slopes.stream()
                .filter(s -> s.grade() > 0)
                .sorted((a, b) -> Double.compare(b.grade(), a.grade()))
                .limit(8)
                .forEach(s -> System.out.printf(Locale.ROOT, "  %d -> %d: %.0f m long, climbs %.0f m (%.0f%%)%n",
                        s.from(), s.to(), s.metres(), h[s.to()] - h[s.from()], s.grade() * 100));
    }
}