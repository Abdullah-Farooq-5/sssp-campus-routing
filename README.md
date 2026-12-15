# Battery-efficient e-bike routes on the NUST campus

CS-251 Design and Analysis of Algorithms, topic T3 (single-source shortest paths), Group 15.

We compare heap Dijkstra, array Dijkstra and Bellman-Ford in Java, on made-up graphs and on the real NUST road map.
New to the project? Read [GUIDE.md](GUIDE.md) first.

## You need
- Java 21 or newer (`java -version`)
- Maven (`mvn -version`)
- Git
- Python 3 (only for `scripts/find_places.py`, which finds campus places on OpenStreetMap)

## Get it and test it
    git clone https://github.com/Abdullah-Farooq-5/sssp-campus-routing.git
    cd sssp-campus-routing
    mvn test

Expected: `Tests run: 21, Failures: 0`. The first run needs internet to download libraries.

The commands below are for Windows PowerShell and are run from the project folder, after `mvn test`.

## Run one algorithm on a graph file
    .\run_algorithm.cmd --algorithm bellman-ford --input tests\samples\dijkstra_trap.txt
    .\run_algorithm.cmd --algorithm heap --input tests\samples\dijkstra_trap.txt            # refuses
    .\run_algorithm.cmd --algorithm heap --input tests\samples\dijkstra_trap.txt --unsafe   # wrong answer on purpose
    .\run_algorithm.cmd --algorithm bellman-ford --input tests\samples\negative_cycle.txt
    .\run_algorithm.cmd --algorithm heap --input tests\samples\campus10.txt                 # 10 campus junctions

Algorithms: `heap`, `array`, `bellman-ford`. File format: first line `V E source`, then `from to weight`.

On Linux/macOS use `java -cp target/classes sssp.Main` in place of `.\run_algorithm.cmd`.

## Campus routes
The map, heights and place names are already in `data/campus`, so these work offline.

Between two named places (names come from `data/campus/places.csv`, capitals do not matter):

    java -cp target\classes sssp.CampusRoutes "Zakariya Hostel" "SEECS"
    java -cp target\classes sssp.CampusRoutes "Gate 10" "Central Library"

Or between two coordinates (latitude, longitude from Google Maps):

    java -cp target\classes sssp.CampusRoutes "33.64614926550297, 72.9816635371111" "33.64061006354251, 72.99439556482484"

Optional extra arguments after the two places: heights file, then regeneration efficiency, e.g. `heights.csv 0.6`.
The output shows the fastest route and the least-battery route, with the places they pass.

All possible trips (the results table in the report):

    java -cp target\classes sssp.RouteSurvey
    java -cp target\classes sssp.RouteSurvey heights.csv
    java -cp target\classes sssp.RouteSurvey heights_smooth.csv 0

A 10-junction piece of campus small enough to solve by hand (writes `tests/samples/campus10.txt`):

    java -cp target\classes sssp.HandCheck

Slope between two points, to sanity-check the heights:

    java -cp target\classes sssp.SlopeCheck "lat, lon" "lat, lon"

## Place names
    python scripts/find_places.py

Looks up the places listed at the top of the script on OpenStreetMap, saves them to `data/campus/places.csv`,
then runs `sssp.LabelMaker`, which attaches each place to its nearest junction (`data/campus/labels.csv`).
Needs internet the first time; the answer is cached in `data/campus/osm_names.json` (`--refresh` downloads again).

If a place is missing or wrong, add a line to `data/campus/places_manual.csv` (first line `name,lat,lon`)
with coordinates from Google Maps, using the same name as in the script, and run it again. Manual lines always win.
Buildings sit back from the road, so a place can be 40-70 m from its junction.

## Rebuild the campus data (only if you need to)
    java -cp target\classes sssp.CampusBuilder data\campus\campus.osm data\campus
    java -cp target\classes sssp.HeightFetcher          # reuses heights.csv if it exists
    java -cp target\classes sssp.HeightSmoother 2       # keep the 2, the default is different

## Timing experiments and figures
**Warning:** the benchmark overwrites the results used in the report. Do not commit your rerun.
(`git restore results data/bench` puts the originals back.)

    java -Xms4g -Xmx4g -cp target\classes sssp.Benchmark            # full run, a few minutes
    java -cp target\classes sssp.Benchmark --quick                  # small sizes only
    mvn compile exec:java "-Dexec.mainClass=sssp.Plots"             # redraws figures

Our machine is described in `results/environment.txt`.

## Folders
| Folder | Contents |
|---|---|
| `src/sssp` | source code |
| `tests` | unit tests and sample graphs |
| `scripts` | Python helper that finds campus places |
| `data` | campus map, heights, place names, raw timings |
| `results` | summary table, figures, machine details |
| `report` | report and slides |

Map data (c) OpenStreetMap contributors. Heights: SRTM 30 m through Open-Topo-Data.