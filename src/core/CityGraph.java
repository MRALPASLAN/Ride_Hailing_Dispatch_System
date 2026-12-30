package core;

import ds.MyArrayList;
import ds.MyHashMap;
import ds.MyLinkedList;
import ds.MyPriorityQueue;
import model.Driver;
import model.Location;
import model.Road;
import model.Route;

public class CityGraph {
    public static class DriverMatch {
        public final Driver driver;
        public final Route toPickupRoute;

        public DriverMatch(Driver driver, Route toPickupRoute) {
            this.driver = driver;
            this.toPickupRoute = toPickupRoute;
        }
    }

    public static class NearestZoneResult {
        public final String regionId;
        public final String targetLocationId;
        public final double travelCost;

        public NearestZoneResult(String regionId, String targetLocationId, double travelCost) {
            this.regionId = regionId;
            this.targetLocationId = targetLocationId;
            this.travelCost = travelCost;
        }
    }

    private static class QueueNode implements Comparable<QueueNode> {
        final int vertexIndex;
        final double distance;

        QueueNode(int vertexIndex, double distance) {
            this.vertexIndex = vertexIndex;
            this.distance = distance;
        }

        @Override
        public int compareTo(QueueNode other) {
            return Double.compare(this.distance, other.distance);
        }
    }

    public final MyHashMap<String, Location> locationById = new MyHashMap<>();
    public final MyArrayList<Location> locations = new MyArrayList<>();
    private final MyArrayList<MyArrayList<Road>> adjacencyList = new MyArrayList<>();
    private final MyArrayList<MyArrayList<Road>> reverseAdjacencyList = new MyArrayList<>();
    public final MyHashMap<String, Road> roadByEdgeKey = new MyHashMap<>();

    public int activeLocationCount = 0;
    public int activeRoadCount = 0;

    private static String makeEdgeKey(String fromId, String toId) {
        return fromId + "->" + toId;
    }

    public void clear() {
        locationById.clear();
        locations.clear();
        adjacencyList.clear();
        reverseAdjacencyList.clear();
        roadByEdgeKey.clear();
        activeLocationCount = 0;
        activeRoadCount = 0;
    }

    public boolean addLocation(String id, String name, String region) {
        if (id == null || id.isEmpty() || locationById.containsKey(id)) {
            return false;
        }
        String cleanRegion = (region == null || region.isEmpty()) ? "DEFAULT" : region;
        int newVertexIndex = locations.size();

        Location location = new Location(id, name, cleanRegion, newVertexIndex);
        locationById.put(id, location);
        locations.add(location);
        adjacencyList.add(new MyArrayList<>());
        reverseAdjacencyList.add(new MyArrayList<>());
        activeLocationCount++;
        return true;
    }

    public boolean removeLocation(String id) {
        Location location = locationById.get(id);
        if (location == null || !location.active) {
            return false;
        }

        MyArrayList<Road> outgoing = adjacencyList.get(location.vertexIndex);
        for (int i = 0; i < outgoing.size(); i++) {
            Road road = outgoing.get(i);
            roadByEdgeKey.remove(makeEdgeKey(road.fromId, road.toId));
            removeEdgeFromList(reverseAdjacencyList.get(road.toIndex), road.fromIndex, road.toIndex);
            activeRoadCount--;
        }
        outgoing.clear();

        MyArrayList<Road> incoming = reverseAdjacencyList.get(location.vertexIndex);
        for (int i = 0; i < incoming.size(); i++) {
            Road road = incoming.get(i);
            roadByEdgeKey.remove(makeEdgeKey(road.fromId, road.toId));
            removeEdgeFromList(adjacencyList.get(road.fromIndex), road.fromIndex, road.toIndex);
            activeRoadCount--;
        }
        incoming.clear();

        location.active = false;
        locationById.remove(id);
        activeLocationCount--;
        return true;
    }

    public boolean addRoad(String fromId, String toId, double cost, boolean oneWay) {
        Location fromLocation = locationById.get(fromId);
        Location toLocation = locationById.get(toId);

        if (cost <= 0 || fromLocation == null || toLocation == null) {
            return false;
        }
        if (!fromLocation.active || !toLocation.active || fromId.equals(toId)) {
            return false;
        }

        String forwardKey = makeEdgeKey(fromId, toId);
        String backwardKey = makeEdgeKey(toId, fromId);
        if (roadByEdgeKey.containsKey(forwardKey)) {
            return false;
        }
        if (!oneWay && roadByEdgeKey.containsKey(backwardKey)) {
            return false;
        }

        Road forwardRoad = new Road(fromId, toId, fromLocation.vertexIndex, toLocation.vertexIndex, cost, oneWay);
        adjacencyList.get(fromLocation.vertexIndex).add(forwardRoad);
        reverseAdjacencyList.get(toLocation.vertexIndex).add(forwardRoad);
        roadByEdgeKey.put(forwardKey, forwardRoad);
        activeRoadCount++;

        if (!oneWay) {
            Road backwardRoad = new Road(toId, fromId, toLocation.vertexIndex, fromLocation.vertexIndex, cost, false);
            adjacencyList.get(toLocation.vertexIndex).add(backwardRoad);
            reverseAdjacencyList.get(fromLocation.vertexIndex).add(backwardRoad);
            roadByEdgeKey.put(backwardKey, backwardRoad);
            activeRoadCount++;
        }
        return true;
    }

    public boolean removeRoad(String fromId, String toId) {
        Road road = roadByEdgeKey.remove(makeEdgeKey(fromId, toId));
        if (road == null) {
            return false;
        }

        removeEdgeFromList(adjacencyList.get(road.fromIndex), road.fromIndex, road.toIndex);
        removeEdgeFromList(reverseAdjacencyList.get(road.toIndex), road.fromIndex, road.toIndex);
        activeRoadCount--;

        if (!road.oneWay) {
            Road reverseRoad = roadByEdgeKey.remove(makeEdgeKey(toId, fromId));
            if (reverseRoad != null) {
                removeEdgeFromList(adjacencyList.get(reverseRoad.fromIndex), reverseRoad.fromIndex, reverseRoad.toIndex);
                removeEdgeFromList(reverseAdjacencyList.get(reverseRoad.toIndex), reverseRoad.fromIndex, reverseRoad.toIndex);
                activeRoadCount--;
            }
        }
        return true;
    }

    public boolean setRoadClosed(String fromId, String toId, boolean closed) {
        Road road = roadByEdgeKey.get(makeEdgeKey(fromId, toId));
        if (road == null) {
            return false;
        }

        road.closed = closed;
        if (!road.oneWay) {
            Road reverseRoad = roadByEdgeKey.get(makeEdgeKey(toId, fromId));
            if (reverseRoad != null) {
                reverseRoad.closed = closed;
            }
        }
        return true;
    }

    public Road getRoad(String fromId, String toId) {
        return roadByEdgeKey.get(makeEdgeKey(fromId, toId));
    }

    public Location getLocation(String id) {
        return locationById.get(id);
    }

    public boolean hasLocation(String id) {
        Location location = locationById.get(id);
        return location != null && location.active;
    }

    public Route shortestPath(String startId, String endId) {
        Location startLoc = locationById.get(startId);
        Location endLoc = locationById.get(endId);
        if (startLoc == null || endLoc == null || !startLoc.active || !endLoc.active) {
            return Route.unreachable();
        }

        int vertexCount = locations.size();
        int startIdx = startLoc.vertexIndex;
        int targetIdx = endLoc.vertexIndex;

        double[] dist = new double[vertexCount];
        int[] previous = new int[vertexCount];
        for (int i = 0; i < vertexCount; i++) {
            dist[i] = Double.POSITIVE_INFINITY;
            previous[i] = -1;
        }

        dist[startIdx] = 0.0;
        MyPriorityQueue<QueueNode> minHeap = new MyPriorityQueue<>();
        minHeap.enqueue(new QueueNode(startIdx, 0.0));

        while (!minHeap.isEmpty()) {
            QueueNode current = minHeap.dequeue();

            if (current.distance > dist[current.vertexIndex]) {
                continue;
            }

            if (current.vertexIndex == targetIdx) {
                break;
            }

            MyArrayList<Road> outgoingRoads = adjacencyList.get(current.vertexIndex);
            for (int i = 0; i < outgoingRoads.size(); i++) {
                Road road = outgoingRoads.get(i);
                if (road.closed || !locations.get(road.toIndex).active) {
                    continue;
                }

                double newDistance = current.distance + road.cost;
                if (newDistance < dist[road.toIndex]) {
                    dist[road.toIndex] = newDistance;
                    previous[road.toIndex] = current.vertexIndex;
                    minHeap.enqueue(new QueueNode(road.toIndex, newDistance));
                }
            }
        }

        if (Double.isInfinite(dist[targetIdx])) {
            return Route.unreachable();
        }

        MyArrayList<String> path = new MyArrayList<>();
        int curr = targetIdx;
        while (curr != -1) {
            path.add(locations.get(curr).id);
            curr = previous[curr];
        }
        path.reverse();

        return new Route(true, path, dist[targetIdx]);
    }

    public DriverMatch findNearestDriver(
        String pickupId,
        String vehicleType,
        MyHashMap<String, MyLinkedList<Driver>> availableByLocation
    ) {
        Location pickupLoc = locationById.get(pickupId);
        if (pickupLoc == null || !pickupLoc.active) {
            return null;
        }

        int vertexCount = locations.size();
        int pickupIdx = pickupLoc.vertexIndex;

        double[] dist = new double[vertexCount];
        int[] nextTowardPickup = new int[vertexCount];
        for (int i = 0; i < vertexCount; i++) {
            dist[i] = Double.POSITIVE_INFINITY;
            nextTowardPickup[i] = -1;
        }

        dist[pickupIdx] = 0.0;
        MyPriorityQueue<QueueNode> minHeap = new MyPriorityQueue<>();
        minHeap.enqueue(new QueueNode(pickupIdx, 0.0));

        Driver bestDriver = null;
        double bestDistance = Double.POSITIVE_INFINITY;
        int bestDriverVertex = -1;
        final double EPSILON = 1e-9;

        while (!minHeap.isEmpty()) {
            QueueNode current = minHeap.dequeue();

            if (current.distance > dist[current.vertexIndex]) {
                continue;
            }

            if (bestDriver != null && current.distance > bestDistance + EPSILON) {
                break;
            }

            Location currentLoc = locations.get(current.vertexIndex);
            if (currentLoc.active) {
                MyLinkedList<Driver> driversHere = availableByLocation.get(currentLoc.id);
                if (driversHere != null) {
                    MyLinkedList.Node<Driver> node = driversHere.head;
                    while (node != null) {
                        Driver candidate = node.element;
                        if (candidate.vehicleType.equals(vehicleType)) {
                            if (isBetterDriver(candidate, bestDriver, current.distance, bestDistance)) {
                                bestDriver = candidate;
                                bestDistance = current.distance;
                                bestDriverVertex = current.vertexIndex;
                            }
                        }
                        node = node.next;
                    }
                }
            }

            MyArrayList<Road> incomingRoads = reverseAdjacencyList.get(current.vertexIndex);
            for (int i = 0; i < incomingRoads.size(); i++) {
                Road road = incomingRoads.get(i);
                if (road.closed || !locations.get(road.fromIndex).active) {
                    continue;
                }

                double newDistance = current.distance + road.cost;
                if (newDistance < dist[road.fromIndex]) {
                    dist[road.fromIndex] = newDistance;
                    nextTowardPickup[road.fromIndex] = current.vertexIndex;
                    minHeap.enqueue(new QueueNode(road.fromIndex, newDistance));
                }
            }
        }

        if (bestDriver == null) {
            return null;
        }

        MyArrayList<String> path = new MyArrayList<>();
        int curr = bestDriverVertex;
        while (curr != -1) {
            path.add(locations.get(curr).id);
            if (curr == pickupIdx) {
                break;
            }
            curr = nextTowardPickup[curr];
        }

        Route toPickup = new Route(true, path, bestDistance);
        return new DriverMatch(bestDriver, toPickup);
    }

    private boolean isBetterDriver(Driver candidate, Driver currentBest, double candidateDist, double bestDist) {
        final double EPSILON = 1e-9;
        if (currentBest == null) {
            return true;
        }
        if (candidateDist < bestDist - EPSILON) {
            return true;
        }
        if (Math.abs(candidateDist - bestDist) <= EPSILON) {
            if (candidate.rating > currentBest.rating + EPSILON) {
                return true;
            }
            if (Math.abs(candidate.rating - currentBest.rating) <= EPSILON) {
                return candidate.id.compareTo(currentBest.id) < 0;
            }
        }
        return false;
    }

    public NearestZoneResult findNearestHotZone(String startId, MyHashMap<String, Boolean> hotRegions) {
        Location startLoc = locationById.get(startId);
        if (startLoc == null || !startLoc.active || hotRegions.isEmpty()) {
            return null;
        }

        int vertexCount = locations.size();
        double[] dist = new double[vertexCount];
        for (int i = 0; i < vertexCount; i++) {
            dist[i] = Double.POSITIVE_INFINITY;
        }

        dist[startLoc.vertexIndex] = 0.0;
        MyPriorityQueue<QueueNode> minHeap = new MyPriorityQueue<>();
        minHeap.enqueue(new QueueNode(startLoc.vertexIndex, 0.0));

        while (!minHeap.isEmpty()) {
            QueueNode current = minHeap.dequeue();
            if (current.distance > dist[current.vertexIndex]) {
                continue;
            }

            Location currentLoc = locations.get(current.vertexIndex);
            if (currentLoc.active && hotRegions.containsKey(currentLoc.region)) {
                return new NearestZoneResult(currentLoc.region, currentLoc.id, current.distance);
            }

            MyArrayList<Road> outgoingRoads = adjacencyList.get(current.vertexIndex);
            for (int i = 0; i < outgoingRoads.size(); i++) {
                Road road = outgoingRoads.get(i);
                if (road.closed || !locations.get(road.toIndex).active) {
                    continue;
                }

                double newDistance = current.distance + road.cost;
                if (newDistance < dist[road.toIndex]) {
                    dist[road.toIndex] = newDistance;
                    minHeap.enqueue(new QueueNode(road.toIndex, newDistance));
                }
            }
        }
        return null;
    }

    public static Route combineRoutes(Route firstLeg, Route secondLeg) {
        if (!firstLeg.reachable || !secondLeg.reachable) {
            return Route.unreachable();
        }

        MyArrayList<String> combinedPath = new MyArrayList<>();
        for (int i = 0; i < firstLeg.path.size(); i++) {
            combinedPath.add(firstLeg.path.get(i));
        }

        int startIdx = 0;
        if (!firstLeg.path.isEmpty() && !secondLeg.path.isEmpty()) {
            String firstEnd = firstLeg.path.get(firstLeg.path.size() - 1);
            String secondStart = secondLeg.path.get(0);
            if (firstEnd.equals(secondStart)) {
                startIdx = 1;
            }
        }

        for (int i = startIdx; i < secondLeg.path.size(); i++) {
            combinedPath.add(secondLeg.path.get(i));
        }

        return new Route(true, combinedPath, firstLeg.totalCost + secondLeg.totalCost);
    }

    private void removeEdgeFromList(MyArrayList<Road> list, int fromIndex, int toIndex) {
        for (int i = 0; i < list.size(); i++) {
            Road road = list.get(i);
            if (road.fromIndex == fromIndex && road.toIndex == toIndex) {
                list.removeSwapLast(i);
                return;
            }
        }
    }
}
