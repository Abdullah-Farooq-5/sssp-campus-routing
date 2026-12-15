# Understand the project in 10 minutes

## The idea
NUST is **dots and lines**: junctions are dots, roads are lines, every line has a cost (seconds or battery).
We ask: from one dot, what is the cheapest way to every other dot?

## The three methods
**Array Dijkstra** - repeatedly pick the nearest unfinished dot by looking through all of them, then improve its neighbours.
**Heap Dijkstra** - the same, but dots wait in a heap (a tree-shaped queue with the nearest on top).
**Bellman-Ford** - go through every road again and again until nothing improves.

## Worked example
Roads: 0->1 costs 2, 0->2 costs 5, 2->1 costs -4, 1->3 costs 1.

| | d0 | d1 | d2 | d3 |
|---|---|---|---|---|
| Correct answer | 0 | 1 | 5 | 2 |
| Dijkstra says | 0 | 2 | 5 | 3 |

Dijkstra finishes dot 1 at cost 2 and never looks back. Later it turns out 5 - 4 = 1 is cheaper.

## Why negative costs are real
Going downhill, an e-bike with regenerative braking charges the battery, so that road costs less than zero.
No loop can give free energy: you end at the same height and regeneration loses some. So there are no negative cycles on campus.

## What we found
- Heap Dijkstra beats array Dijkstra on every random graph except complete (all roads present) ones.
- On a graph built to hammer `decreaseKey`, the array version is about 7 times faster.
- Bellman-Ford stops early, so it is often quick. With a negative cycle it is very slow.
- On campus, the fastest route is usually good enough for the battery too.
- Raw height data is noisy and makes fake downhills, so we smooth it.

## Which file does what
| File | Job |
|---|---|
| Graph, Result | store the map and the answer |
| ArrayDijkstra, HeapDijkstra, BellmanFord | the three methods |
| IndexedMinHeap | the queue for heap Dijkstra |
| Main, GraphIO | run from a text file |
| Generators | make test graphs |
| Verifier | check an answer is correct |
| Benchmark, Plots | timing and graphs |
| LabelMaker, HandCheck, scripts/find_places.py | place names and the 10-junction hand check |
| CampusBuilder | map file to dots and lines |
| HeightFetcher, HeightSmoother, SlopeCheck | heights |
| CampusRoutes, RouteSurvey | battery and fastest routes |

## Viva questions to practise
1. **Why does Dijkstra fail with negative edges?** It assumes a finished dot can't get cheaper.
2. **Time complexity?** Array O(V^2 + E). Heap O((V+E) log V). Bellman-Ford O(VE).
3. **Why V-1 rounds?** A shortest path visits each dot at most once, so has at most V-1 roads.
4. **How do you find a negative cycle?** If round V still improves something, follow the parent links back.
5. **Why can Bellman-Ford beat Dijkstra?** It stops as soon as a round changes nothing, and random graphs need few rounds.
6. **Why did you smooth heights?** 1-2 m of error on a short road looks like a steep hill.