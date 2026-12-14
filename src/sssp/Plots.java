package sssp;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.knowm.xchart.BitmapEncoder;
import org.knowm.xchart.XYChart;
import org.knowm.xchart.XYChartBuilder;
import org.knowm.xchart.style.Styler;

/** Draws the report figures from results/summary.csv. */
public final class Plots {
    private record Line(String label, String experiment, String family, String algorithm) {}

    private static List<String[]> rows;

    private static void chart(String file, String title, String xTitle, int xColumn, Line... lines) throws Exception {
        XYChart chart = new XYChartBuilder().width(800).height(500)
                .title(title).xAxisTitle(xTitle).yAxisTitle("Median time (ms, log scale)").build();
        chart.getStyler().setXAxisLogarithmic(true);
        chart.getStyler().setYAxisLogarithmic(true);
        chart.getStyler().setLegendPosition(Styler.LegendPosition.InsideNW);
        for (Line line : lines) {
            List<Double> x = new ArrayList<>(), y = new ArrayList<>();
            for (String[] r : rows) {
                if (r[0].equals(line.experiment()) && r[1].equals(line.family()) && r[4].equals(line.algorithm())) {
                    x.add(Double.parseDouble(r[xColumn]));
                    y.add(Double.parseDouble(r[5]));
                }
            }
            chart.addSeries(line.label(), x, y);
        }
        BitmapEncoder.saveBitmapWithDPI(chart, "results/" + file, BitmapEncoder.BitmapFormat.PNG, 200);
        System.out.println("saved results/" + file + ".png");
    }

    private static void threeAlgorithms(String file, String title, String xTitle, int xColumn,
            String experiment, String family) throws Exception {
        chart(file, title, xTitle, xColumn,
                new Line("Heap Dijkstra", experiment, family, "heap"),
                new Line("Array Dijkstra", experiment, family, "array"),
                new Line("Bellman-Ford", experiment, family, "bellman-ford"));
    }

    public static void main(String[] args) throws Exception {
        rows = Files.readAllLines(Path.of("results/summary.csv")).stream().skip(1).map(l -> l.split(",")).toList();
        int v = 2, e = 3;   // column numbers in summary.csv

        threeAlgorithms("fig1_sparse", "Sparse random graphs (E = 4V)", "Vertices", v, "size", "sparse");
        threeAlgorithms("fig2_complete", "Complete graphs", "Vertices", v, "size", "complete");
        threeAlgorithms("fig3_grid", "Grid graphs", "Vertices", v, "size", "grid");
        threeAlgorithms("fig4_density", "Effect of density (V = 2000)", "Edges", e, "density", "random");
        chart("fig5_decreasekey", "decreaseKey worst case", "Vertices", v,
                new Line("Heap Dijkstra", "worst", "decreaseKey", "heap"),
                new Line("Array Dijkstra", "worst", "decreaseKey", "array"));
        chart("fig6_cycle", "Bellman-Ford on dense graphs", "Vertices", v,
                new Line("No negative cycle", "size", "dense", "bellman-ford"),
                new Line("Negative cycle", "cycle", "dense", "bellman-ford"));
    }
}