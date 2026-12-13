package sssp;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.StringTokenizer;

/** Format: "V E source" on the first line, then E lines "u v w". '#' starts a comment. */
public final class GraphIO {
    public record Input(Graph graph, int source) {}

    public static Input read(Path file) throws IOException {
        try (BufferedReader in = Files.newBufferedReader(file)) {
            StringTokenizer head = next(in);
            if (head == null) throw new IOException("empty graph file");
            int n = Integer.parseInt(head.nextToken()), m = Integer.parseInt(head.nextToken());
            int source = Integer.parseInt(head.nextToken());
            Graph g = new Graph(n, m);
            for (int i = 0; i < m; i++) {
                StringTokenizer t = next(in);
                if (t == null) throw new IOException("expected " + m + " edges, found " + i);
                g.addEdge(Integer.parseInt(t.nextToken()), Integer.parseInt(t.nextToken()),
                        Double.parseDouble(t.nextToken()));
            }
            if (next(in) != null) throw new IOException("more edge lines than the header says");
            return new Input(g, source);
        }
    }

    public static void write(Graph g, int source, Path file) throws IOException {
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file))) {
            out.println(g.n + " " + g.edgeCount() + " " + source);
            for (int e = 0; e < g.edgeCount(); e++) out.println(g.from(e) + " " + g.to(e) + " " + g.weight(e));
        }
    }

    private static StringTokenizer next(BufferedReader in) throws IOException {
        for (String line; (line = in.readLine()) != null; ) {
            int hash = line.indexOf('#');
            if (hash >= 0) line = line.substring(0, hash);
            if (!line.isBlank()) return new StringTokenizer(line);
        }
        return null;
    }
}