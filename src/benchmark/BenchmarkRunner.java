package benchmark;

import core.DispatchSystem;
import ds.MyPriorityQueue;
import ds.TextUtil;
import model.Request;

public class BenchmarkRunner {
    public static void runAll() {
        System.out.println("=== SLIDE-ALIGNED MODULAR EDITION BENCHMARK (Java "
            + System.getProperty("java.version") + ", " + System.getProperty("os.name") + ") ===");

        benchmarkDrivers(2000, true);
        benchmarkQueue(2000, true);
        benchmarkGraph(1000, 4000, true);
        benchmarkDemandZones(2000, true);

        int[] scales = {1000, 10000, 100000};

        System.out.println("\n[1] Drivers (MyHashMap Separate Chaining + MyLinkedList Index):");
        for (int n : scales) {
            benchmarkDrivers(n, false);
        }

        System.out.println("\n[2] Waiting Queue (MyPriorityQueue Binary Heap + O(1) Lazy Cancel):");
        for (int n : scales) {
            benchmarkQueue(n, false);
        }

        System.out.println("\n[3] City Graph (Adjacency List + Forward/Reverse Dijkstra, 50 queries avg):");
        int[][] graphScales = {
            {1000, 4000},
            {5000, 20000},
            {10000, 40000},
            {25000, 100000}
        };
        for (int[] cfg : graphScales) {
            benchmarkGraph(cfg[0], cfg[1], false);
        }

        System.out.println("\n[4] Demand Zones Sliding-Window Aging (ArrayQueue Ring Buffer):");
        for (int n : scales) {
            benchmarkDemandZones(n, false);
        }
    }

    private static void benchmarkDrivers(int count, boolean isWarmup) {
        DispatchSystem sys = new DispatchSystem();
        for (int i = 0; i < 100; i++) {
            sys.addLocation("L" + i, "Loc" + i, "Z" + (i % 10));
        }

        String[] vehicleTypes = {"SEDAN", "SUV", "VAN", "BIKE"};
        long startInsert = System.nanoTime();
        for (int i = 0; i < count; i++) {
            sys.addDriver("D" + i, "Driver" + i, "L" + (i % 100), vehicleTypes[i % 4], 4.0);
        }
        long endInsert = System.nanoTime();

        long seed = 42L + count;
        int foundCount = 0;
        for (int i = 0; i < 10000; i++) {
            seed = nextRandom(seed);
            int randomIndex = (int) ((seed >>> 16) & 0x7FFFFFFFL) % count;
            if (sys.drivers.get("D" + randomIndex) != null) {
                foundCount++;
            }
        }
        long endLookup = System.nanoTime();

        if (!isWarmup && foundCount > 0) {
            double insertMs = (endInsert - startInsert) / 1e6;
            double lookupMs = (endLookup - endInsert) / 1e6;
            double avgLookupUs = ((endLookup - endInsert) / 1e3) / 10000.0;
            System.out.println("  N=" + count
                + " | insert=" + TextUtil.format2(insertMs) + "ms"
                + " | 10k lookups=" + TextUtil.format2(lookupMs) + "ms"
                + " (avg=" + TextUtil.format2(avgLookupUs) + "us)");
        }
    }

    private static void benchmarkQueue(int count, boolean isWarmup) {
        MyPriorityQueue<Request> queue = new MyPriorityQueue<>();
        Request[] requests = new Request[count];

        long startEnqueue = System.nanoTime();
        for (int i = 0; i < count; i++) {
            String serviceClass = (i % 5 == 0) ? "PREMIUM" : "NORMAL";
            requests[i] = new Request("R" + i, "P" + i, "L0", "L1", i % 5000, "SEDAN", serviceClass, i, 1.0);
            queue.enqueue(requests[i]);
        }
        long endEnqueue = System.nanoTime();

        for (int i = 0; i < count / 10; i++) {
            int cancelIndex = (i * 7) % count;
            requests[cancelIndex].cancelled = true;
        }
        long endCancel = System.nanoTime();

        int servedCount = 0;
        while (!queue.isEmpty()) {
            Request req = queue.dequeue();
            if (!req.cancelled) {
                servedCount++;
            }
        }
        long endDequeue = System.nanoTime();

        if (!isWarmup && servedCount > 0) {
            double enqueueMs = (endEnqueue - startEnqueue) / 1e6;
            double cancelMs = (endCancel - endEnqueue) / 1e6;
            double dequeueMs = (endDequeue - endCancel) / 1e6;
            System.out.println("  N=" + count
                + " | enqueue=" + TextUtil.format2(enqueueMs) + "ms"
                + " | cancel10%=" + TextUtil.format2(cancelMs) + "ms"
                + " | dequeueAll=" + TextUtil.format2(dequeueMs) + "ms");
        }
    }

    private static void benchmarkGraph(int numVertices, int targetEdges, boolean isWarmup) {
        DispatchSystem sys = new DispatchSystem();
        int gridSide = (int) Math.ceil(Math.sqrt(numVertices));
        int addedEdges = 0;
        long seed = 777L + numVertices;

        for (int i = 0; i < numVertices; i++) {
            sys.map.addLocation("N" + i, "Loc" + i, "Z" + (i % 20));
        }

        for (int i = 0; i < numVertices; i++) {
            if ((i + 1) % gridSide != 0 && i + 1 < numVertices) {
                if (sys.map.addRoad("N" + i, "N" + (i + 1), 1 + (i % 15), false)) {
                    addedEdges += 2;
                }
            }
            if (i + gridSide < numVertices) {
                if (sys.map.addRoad("N" + i, "N" + (i + gridSide), 1 + ((i * 3) % 15), false)) {
                    addedEdges += 2;
                }
            }
        }

        while (addedEdges < targetEdges) {
            seed = nextRandom(seed);
            int u = (int) ((seed >>> 16) & 0x7FFFFFFFL) % numVertices;
            seed = nextRandom(seed);
            int v = (int) ((seed >>> 16) & 0x7FFFFFFFL) % numVertices;
            if (sys.map.addRoad("N" + u, "N" + v, 5.0, false)) {
                addedEdges += 2;
            }
        }

        for (int i = 0; i < 500; i++) {
            sys.addDriver("D" + i, "Drv" + i, "N" + ((i * 37) % numVertices), "SEDAN", 4.5);
        }

        long startRoute = System.nanoTime();
        for (int i = 0; i < 50; i++) {
            String start = "N" + ((i * 97) % numVertices);
            String end = "N" + ((i * 193 + 11) % numVertices);
            sys.map.shortestPath(start, end);
        }
        long endRoute = System.nanoTime();

        for (int i = 0; i < 50; i++) {
            String pickup = "N" + ((i * 131) % numVertices);
            sys.map.findNearestDriver(pickup, "SEDAN", sys.availableByLocation);
        }
        long endMatch = System.nanoTime();

        if (!isWarmup) {
            double avgRouteMs = ((endRoute - startRoute) / 1e6) / 50.0;
            double avgMatchMs = ((endMatch - endRoute) / 1e6) / 50.0;
            System.out.println("  V=" + numVertices + ", E=" + sys.map.activeRoadCount
                + " | avgRoute=" + TextUtil.format2(avgRouteMs) + "ms"
                + " | avgReverseMatch=" + TextUtil.format2(avgMatchMs) + "ms");
        }
    }

    private static void benchmarkDemandZones(int eventCount, boolean isWarmup) {
        DispatchSystem sys = new DispatchSystem();
        for (int z = 0; z < 20; z++) {
            sys.demandZones.getOrCreateZone("Z" + z).availableDrivers = 5;
        }

        long startTime = System.nanoTime();
        long simClock = 0;
        for (int i = 0; i < eventCount; i++) {
            if (i % 10 == 0) {
                simClock++;
            }
            sys.demandZones.recordRequest("Z" + (i % 20), simClock);
        }
        long endRecord = System.nanoTime();

        sys.currentTime = simClock;
        String report = sys.hotZones();
        long endRank = System.nanoTime();

        if (!isWarmup && report.length() > 0) {
            double recordMs = (endRecord - startTime) / 1e6;
            double avgEventUs = ((endRecord - startTime) / 1e3) / eventCount;
            double rankUs = (endRank - endRecord) / 1e3;
            System.out.println("  Events=" + eventCount
                + " | record+age=" + TextUtil.format2(recordMs) + "ms"
                + " (avg=" + TextUtil.format2(avgEventUs) + "us)"
                + " | rank20Zones=" + TextUtil.format2(rankUs) + "us");
        }
    }

    private static long nextRandom(long seed) {
        return seed * 6364136223846793005L + 1L;
    }
}
