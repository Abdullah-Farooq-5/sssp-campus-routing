package sssp;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CampusBuilderTest {
    /** A T-junction with a bend in one arm, a one-way shortcut and a footway. */
    private static final String MAP = """
            <osm>
              <node id="1" lat="33.0000" lon="73.000"/>
              <node id="2" lat="33.0000" lon="73.001"/>
              <node id="3" lat="33.0000" lon="73.002"/>
              <node id="4" lat="33.0010" lon="73.001"/>
              <node id="5" lat="33.0005" lon="73.0021"/>
              <way id="10"><nd ref="1"/><nd ref="2"/><nd ref="5"/><nd ref="3"/><tag k="highway" v="service"/></way>
              <way id="11"><nd ref="2"/><nd ref="4"/><tag k="highway" v="residential"/></way>
              <way id="12"><nd ref="4"/><nd ref="1"/><tag k="highway" v="service"/><tag k="oneway" v="yes"/></way>
              <way id="13"><nd ref="3"/><nd ref="4"/><tag k="highway" v="footway"/></way>
            </osm>
            """;

    @Test void buildsJunctionGraph() throws Exception {
        Path file = Files.createTempFile("map", ".osm");
        Files.writeString(file, MAP);

        CampusBuilder.Campus c = CampusBuilder.load(file);

        assertEquals(4, c.vertices().size());   // node 5 is only a bend
        assertEquals(7, c.roads().size());      // 3 two-way roads + 1 one-way
    }

    @Test void distanceIsRight() {
        var a = new CampusBuilder.Point(1, 33.0, 73.0);
        var b = new CampusBuilder.Point(2, 33.001, 73.0);
        assertEquals(111.2, CampusBuilder.distance(a, b), 0.1);
    }
}