package core;

import ds.MyArrayList;
import ds.MyHashMap;
import ds.MyLinkedList;
import ds.MyPriorityQueue;
import ds.TextUtil;
import model.Driver;
import model.Location;
import model.Request;
import model.Road;
import model.Route;
import model.Trip;

public class DispatchSystem {
    public final CityGraph map = new CityGraph();
    public final DemandZoneManager demandZones = new DemandZoneManager();

    public final MyHashMap<String, Driver> drivers = new MyHashMap<>();
    public final MyHashMap<String, MyLinkedList<Driver>> availableByType = new MyHashMap<>();
    public final MyHashMap<String, MyLinkedList<Driver>> availableByLocation = new MyHashMap<>();

    public final MyPriorityQueue<Request> waitingQueue = new MyPriorityQueue<>();

    public final MyHashMap<String, Trip> trips = new MyHashMap<>();
    public final MyLinkedList<Trip> activeTrips = new MyLinkedList<>();
    public final MyHashMap<String, MyLinkedList<Trip>> driverHistory = new MyHashMap<>();
    public final MyHashMap<String, MyLinkedList<Trip>> passengerHistory = new MyHashMap<>();

    public long currentTime = 0;
    public long requestSequence = 0;
    public long totalWaitingTime = 0;
    public int waitingCount = 0;
    public int assignedCount = 0;
    public int completedCount = 0;
    public int cancelledCount = 0;

    public void reset() {
        map.clear();
        demandZones.clear();
        drivers.clear();
        availableByType.clear();
        availableByLocation.clear();
        waitingQueue.clear();
        trips.clear();
        activeTrips.clear();
        driverHistory.clear();
        passengerHistory.clear();
        currentTime = 0;
        requestSequence = 0;
        totalWaitingTime = 0;
        waitingCount = 0;
        assignedCount = 0;
        completedCount = 0;
        cancelledCount = 0;
    }

    public String addLocation(String id, String name, String region) {
        String cleanRegion = (region == null || region.isEmpty()) ? "DEFAULT" : region;
        if (!map.addLocation(id, name, cleanRegion)) {
            return "ERROR: Duplicate or invalid location '" + id + "'.";
        }
        demandZones.getOrCreateZone(cleanRegion);
        return "OK: Location " + id + " (" + name + ", zone=" + cleanRegion + ") added.";
    }

    public String removeLocation(String id) {
        if (!map.hasLocation(id)) {
            return "ERROR: Location '" + id + "' not found.";
        }

        MyArrayList<Driver> allDrivers = drivers.values();
        for (int i = 0; i < allDrivers.size(); i++) {
            Driver driver = allDrivers.get(i);
            if (driver.currentLocationId.equals(id)) {
                return "ERROR: Driver '" + driver.id + "' is at '" + id + "'.";
            }
        }

        map.removeLocation(id);
        return "OK: Removed location '" + id + "'.";
    }

    public String addRoad(String fromId, String toId, double cost, boolean oneWay) {
        if (!map.addRoad(fromId, toId, cost, oneWay)) {
            return "ERROR: Invalid or duplicate road " + fromId + " -> " + toId;
        }
        String arrow = oneWay ? " -> " : " <-> ";
        return "OK: Road " + fromId + arrow + toId + " (cost=" + TextUtil.format2(cost) + ") added.";
    }

    public String removeRoad(String fromId, String toId) {
        if (!map.removeRoad(fromId, toId)) {
            return "ERROR: Road not found.";
        }
        String rerouteSummary = rerouteAffectedTrips(fromId, toId, true);
        return "OK: Removed road " + fromId + " -> " + toId + rerouteSummary;
    }

    public String closeRoad(String fromId, String toId) {
        Road road = map.getRoad(fromId, toId);
        if (road == null) {
            return "ERROR: Road not found.";
        }
        map.setRoadClosed(fromId, toId, true);

        boolean checkReverse = !road.oneWay;
        String arrow = road.oneWay ? " -> " : " <-> ";
        String rerouteSummary = rerouteAffectedTrips(fromId, toId, checkReverse);
        return "OK: Closed road " + fromId + arrow + toId + rerouteSummary;
    }

    public String openRoad(String fromId, String toId) {
        if (!map.setRoadClosed(fromId, toId, false)) {
            return "ERROR: Road not found.";
        }
        return "OK: Reopened road " + fromId + " -> " + toId;
    }

    private String rerouteAffectedTrips(String fromId, String toId, boolean checkReverse) {
        StringBuilder sb = new StringBuilder();
        MyLinkedList.Node<Trip> node = activeTrips.head;

        while (node != null) {
            Trip trip = node.element;
            if (isRouteAffected(trip.currentRoute, fromId, toId, checkReverse)) {
                Driver driver = drivers.get(trip.driverId);
                trip.currentRoute = recomputeRemainingRoute(trip, driver);

                if (trip.currentRoute.reachable) {
                    sb.append("\n  [REROUTED] ").append(trip.request.id)
                      .append(": ").append(trip.currentRoute.formatPath())
                      .append(" (cost=").append(TextUtil.format2(trip.currentRoute.totalCost)).append(")");
                } else {
                    sb.append("\n  [WARNING] ").append(trip.request.id)
                      .append(" has no open alternate route!");
                }
            }
            node = node.next;
        }
        return sb.toString();
    }

    private boolean isRouteAffected(Route route, String fromId, String toId, boolean checkReverse) {
        if (route == null) {
            return false;
        }
        if (route.containsEdge(fromId, toId)) {
            return true;
        }
        if (checkReverse && route.containsEdge(toId, fromId)) {
            return true;
        }
        return false;
    }

    private Route recomputeRemainingRoute(Trip trip, Driver driver) {
        if (trip.state.equals("ASSIGNED")) {
            Route pickupLeg = map.shortestPath(driver.currentLocationId, trip.request.pickupId);
            Route rideLeg = map.shortestPath(trip.request.pickupId, trip.request.destinationId);
            return CityGraph.combineRoutes(pickupLeg, rideLeg);
        }
        return map.shortestPath(driver.currentLocationId, trip.request.destinationId);
    }

    public String addDriver(String id, String name, String locationId, String vehicleType, double rating) {
        if (drivers.containsKey(id)) {
            return "ERROR: Duplicate driver '" + id + "'.";
        }
        if (!map.hasLocation(locationId)) {
            return "ERROR: Unknown location '" + locationId + "'.";
        }
        if (rating < 0.0 || rating > 5.0) {
            return "ERROR: Rating must be 0.0-5.0.";
        }

        Driver driver = new Driver(id, name, locationId, vehicleType, rating);
        drivers.put(id, driver);
        indexAvailableDriver(driver);
        return "OK: Added " + driver;
    }

    public String removeDriver(String id) {
        Driver driver = drivers.get(id);
        if (driver == null) {
            return "ERROR: Driver '" + id + "' not found.";
        }
        if (driver.status.equals("ON_TRIP")) {
            return "ERROR: Cannot remove driver while ON_TRIP.";
        }
        if (driver.status.equals("AVAILABLE")) {
            unindexAvailableDriver(driver);
        }
        drivers.remove(id);
        return "OK: Removed driver '" + id + "'.";
    }

    public String updateDriverLocation(String id, String newLocationId) {
        Driver driver = drivers.get(id);
        if (driver == null) {
            return "ERROR: Driver '" + id + "' not found.";
        }
        if (!map.hasLocation(newLocationId)) {
            return "ERROR: Unknown location '" + newLocationId + "'.";
        }

        boolean wasAvailable = driver.status.equals("AVAILABLE");
        if (wasAvailable) {
            unindexAvailableDriver(driver);
        }
        driver.currentLocationId = newLocationId;
        if (wasAvailable) {
            indexAvailableDriver(driver);
        }
        return "OK: Driver '" + id + "' moved to '" + newLocationId + "'.";
    }

    public String setDriverStatus(String id, String rawStatus) {
        Driver driver = drivers.get(id);
        if (driver == null) {
            return "ERROR: Driver '" + id + "' not found.";
        }

        String normalizedStatus = TextUtil.toUpperAscii(rawStatus).replace('-', '_');
        boolean isValid = normalizedStatus.equals("AVAILABLE")
            || normalizedStatus.equals("ON_TRIP")
            || normalizedStatus.equals("OFFLINE");
        if (!isValid) {
            return "ERROR: Use available, on_trip, or offline.";
        }
        if (driver.activeTripId != null && !normalizedStatus.equals("ON_TRIP")) {
            return "ERROR: Driver has active trip '" + driver.activeTripId + "'.";
        }

        applyDriverStatus(driver, normalizedStatus);
        return "OK: Driver '" + id + "' is now " + normalizedStatus + ".";
    }

    public String listDrivers(String vehicleType) {
        String normalizedType = TextUtil.toUpperAscii(vehicleType);
        MyLinkedList<Driver> list = availableByType.get(normalizedType);
        if (list == null || list.isEmpty()) {
            return "No available drivers of type " + normalizedType + ".";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Available ").append(normalizedType).append(" (").append(list.size()).append("):");
        sb.append("\n  ").append(String.format("%-5s %-10s %-5s %-10s %-6s %6s %5s %8s",
                "ID", "Name", "Loc", "Status", "Type", "Rating", "Trips", "Earnings"));
        sb.append("\n  ").append("----- ---------- ----- ---------- ------ ------ ----- --------");
        MyLinkedList.Node<Driver> node = list.head;
        while (node != null) {
            Driver d = node.element;
            sb.append("\n  ").append(String.format("%-5s %-10s %-5s %-10s %-6s %6s %5d %8s",
                    d.id, d.name, d.currentLocationId, d.status, d.vehicleType,
                    TextUtil.format2(d.rating), d.completedTrips, TextUtil.format2(d.dailyEarnings)));
            node = node.next;
        }
        return sb.toString();
    }

    private void applyDriverStatus(Driver driver, String newStatus) {
        if (driver.status.equals("AVAILABLE") && !newStatus.equals("AVAILABLE")) {
            unindexAvailableDriver(driver);
            driver.status = newStatus;
        } else if (!driver.status.equals("AVAILABLE") && newStatus.equals("AVAILABLE")) {
            driver.status = newStatus;
            indexAvailableDriver(driver);
        } else {
            driver.status = newStatus;
        }
    }

    void indexAvailableDriver(Driver driver) {
        MyLinkedList<Driver> typeList = getOrCreateDriverList(availableByType, driver.vehicleType);
        driver.typeListNode = typeList.addLast(driver);

        MyLinkedList<Driver> locationList = getOrCreateDriverList(availableByLocation, driver.currentLocationId);
        driver.locationListNode = locationList.addLast(driver);

        Location loc = map.getLocation(driver.currentLocationId);
        demandZones.updateAvailableDrivers(loc.region, +1);
    }

    private void unindexAvailableDriver(Driver driver) {
        MyLinkedList<Driver> typeList = availableByType.get(driver.vehicleType);
        if (typeList != null && driver.typeListNode != null) {
            typeList.removeNode(driver.typeListNode);
            driver.typeListNode = null;
        }

        MyLinkedList<Driver> locationList = availableByLocation.get(driver.currentLocationId);
        if (locationList != null && driver.locationListNode != null) {
            locationList.removeNode(driver.locationListNode);
            driver.locationListNode = null;
        }

        Location loc = map.getLocation(driver.currentLocationId);
        if (loc != null) {
            demandZones.updateAvailableDrivers(loc.region, -1);
        }
    }

    public String requestRide(
        String requestId,
        String passengerId,
        String pickupId,
        String destinationId,
        String vehicleType,
        String rawServiceClass,
        Long explicitTime
    ) {
        if (trips.containsKey(requestId)) {
            return "ERROR: Duplicate request '" + requestId + "'.";
        }
        if (!map.hasLocation(pickupId) || !map.hasLocation(destinationId)) {
            return "ERROR: Unknown pickup or destination.";
        }

        String serviceClass = TextUtil.toUpperAscii(rawServiceClass);
        if (!serviceClass.equals("NORMAL") && !serviceClass.equals("PREMIUM")) {
            return "ERROR: Class must be normal or premium.";
        }

        long timestamp;
        if (explicitTime != null) {
            timestamp = explicitTime;
            if (timestamp > currentTime) {
                currentTime = timestamp;
            }
        } else {
            currentTime++;
            timestamp = currentTime;
        }

        Location pickupLoc = map.getLocation(pickupId);
        double surge = demandZones.recordRequest(pickupLoc.region, timestamp);

        requestSequence++;
        Request request = new Request(
            requestId, passengerId, pickupId, destinationId,
            timestamp, vehicleType, serviceClass, requestSequence, surge
        );

        trips.put(requestId, new Trip(request));
        waitingQueue.enqueue(request);
        waitingCount++;

        return "OK: Queued " + requestId + " (" + serviceClass + ", "
            + TextUtil.toUpperAscii(vehicleType) + ", surge=" + TextUtil.format2(surge) + "x).";
    }

    public String cancelRequest(String requestId) {
        Trip trip = trips.get(requestId);
        if (trip == null) {
            return "ERROR: Request '" + requestId + "' not found.";
        }
        if (!trip.canTransitionTo("CANCELLED")) {
            return "ERROR: Illegal transition " + trip.state + " -> CANCELLED.";
        }

        if (trip.state.equals("REQUESTED")) {
            trip.request.cancelled = true;
            waitingCount--;
        } else if (trip.state.equals("ASSIGNED")) {
            activeTrips.removeNode(trip.activeListNode);
            trip.activeListNode = null;
            Driver driver = drivers.get(trip.driverId);
            if (driver != null) {
                driver.activeTripId = null;
                applyDriverStatus(driver, "AVAILABLE");
            }
        }

        trip.transitionTo("CANCELLED");
        cancelledCount++;
        recordHistory(false, trip.request.passengerId, trip);
        return "OK: Cancelled '" + requestId + "'.";
    }

    public String dispatch() {
        if (waitingCount == 0) {
            return "INFO: No waiting requests.";
        }

        StringBuilder sb = new StringBuilder();
        MyArrayList<Request> stillWaiting = new MyArrayList<>();
        int assignedNow = 0;
        int waitingNow = 0;
        int unreachableNow = 0;

        while (!waitingQueue.isEmpty()) {
            Request request = waitingQueue.dequeue();
            if (request.cancelled) {
                continue;
            }

            Trip trip = trips.get(request.id);
            if (trip == null || !trip.state.equals("REQUESTED")) {
                continue;
            }

            MyLinkedList<Driver> candidates = availableByType.get(request.vehicleType);
            if (candidates == null || candidates.isEmpty()) {
                stillWaiting.add(request);
                waitingNow++;
                sb.append("\n  [WAITING] ").append(request.id)
                  .append(" (no ").append(request.vehicleType).append(")");
                continue;
            }

            Route rideLeg = map.shortestPath(request.pickupId, request.destinationId);
            CityGraph.DriverMatch match = null;
            if (rideLeg.reachable) {
                match = map.findNearestDriver(request.pickupId, request.vehicleType, availableByLocation);
            }

            if (!rideLeg.reachable || match == null) {
                stillWaiting.add(request);
                unreachableNow++;
                sb.append("\n  [UNREACHABLE] ").append(request.id)
                  .append(" (").append(request.pickupId).append("->").append(request.destinationId).append(")");
                continue;
            }

            Route fullRoute = CityGraph.combineRoutes(match.toPickupRoute, rideLeg);
            Driver driver = match.driver;

            trip.transitionTo("ASSIGNED");
            trip.driverId = driver.id;
            trip.currentRoute = fullRoute;
            trip.assignedTime = currentTime;
            trip.waitTime = Math.max(0, currentTime - request.creationTime);
            trip.activeListNode = activeTrips.addLast(trip);

            driver.activeTripId = request.id;
            applyDriverStatus(driver, "ON_TRIP");

            waitingCount--;
            totalWaitingTime += trip.waitTime;
            assignedCount++;
            assignedNow++;

            sb.append("\n  [ASSIGNED] ").append(request.id)
              .append(" (").append(request.serviceClass).append(") -> ").append(driver.id)
              .append(" (rating=").append(TextUtil.format2(driver.rating))
              .append(", cost=").append(TextUtil.format2(fullRoute.totalCost))
              .append(", ETA=").append(TextUtil.format2(fullRoute.totalCost))
              .append(", route: ").append(fullRoute.formatPath()).append(")");
        }

        for (int i = 0; i < stillWaiting.size(); i++) {
            waitingQueue.enqueue(stillWaiting.get(i));
        }

        return "DISPATCH: assigned=" + assignedNow
            + ", waiting=" + waitingNow
            + ", unreachable=" + unreachableNow + sb;
    }

    public String startTrip(String tripId) {
        Trip trip = trips.get(tripId);
        if (trip == null) {
            return "ERROR: Trip '" + tripId + "' not found.";
        }
        if (!trip.canTransitionTo("IN_PROGRESS")) {
            return "ERROR: Illegal transition " + trip.state + " -> IN_PROGRESS.";
        }

        trip.transitionTo("IN_PROGRESS");
        Driver driver = drivers.get(trip.driverId);
        driver.currentLocationId = trip.request.pickupId;
        trip.currentRoute = map.shortestPath(trip.request.pickupId, trip.request.destinationId);
        return "OK: Trip '" + tripId + "' is IN_PROGRESS.";
    }

    public String showRoute(String tripId) {
        Trip trip = trips.get(tripId);
        if (trip == null) {
            return "ERROR: Trip '" + tripId + "' not found.";
        }
        if (trip.currentRoute == null || !trip.currentRoute.reachable) {
            return "INFO: No reachable route for '" + tripId + "' (" + trip.state + ").";
        }

        return "ROUTE " + tripId + " [" + trip.state + ", drv=" + trip.driverId + "]: "
            + trip.currentRoute.formatPath()
            + " | cost=" + TextUtil.format2(trip.currentRoute.totalCost)
            + " | ETA=" + TextUtil.format2(trip.currentRoute.totalCost);
    }

    public String completeTrip(String tripId) {
        Trip trip = trips.get(tripId);
        if (trip == null) {
            return "ERROR: Trip '" + tripId + "' not found.";
        }
        if (trip.state.equals("ASSIGNED")) {
            trip.transitionTo("IN_PROGRESS");
        }
        if (!trip.canTransitionTo("COMPLETED")) {
            return "ERROR: Illegal transition " + trip.state + " -> COMPLETED.";
        }
        if (trip.currentRoute == null || !trip.currentRoute.reachable) {
            return "ERROR: No open route to destination.";
        }

        trip.transitionTo("COMPLETED");
        trip.completedTime = currentTime;
        trip.savedRouteCost = trip.currentRoute.totalCost;

        double basePrice = trip.request.serviceClass.equals("PREMIUM") ? 18.0 : 10.0;
        double rawFare = (basePrice + trip.currentRoute.totalCost * 2.0) * trip.request.surgeAtCreation;
        trip.fare = Math.round(rawFare * 100.0) / 100.0;

        activeTrips.removeNode(trip.activeListNode);
        trip.activeListNode = null;

        Driver driver = drivers.get(trip.driverId);
        driver.currentLocationId = trip.request.destinationId;
        driver.completedTrips++;
        driver.dailyEarnings = Math.round((driver.dailyEarnings + trip.fare) * 100.0) / 100.0;
        driver.activeTripId = null;
        applyDriverStatus(driver, "AVAILABLE");

        completedCount++;
        recordHistory(true, driver.id, trip);
        recordHistory(false, trip.request.passengerId, trip);

        return "OK: Completed '" + tripId + "' | fare=" + TextUtil.format2(trip.fare)
            + " (surge=" + TextUtil.format2(trip.request.surgeAtCreation) + "x)";
    }

    void recordHistory(boolean isDriver, String entityId, Trip trip) {
        MyHashMap<String, MyLinkedList<Trip>> historyMap = isDriver ? driverHistory : passengerHistory;
        MyLinkedList<Trip> list = historyMap.get(entityId);
        if (list == null) {
            list = new MyLinkedList<>();
            historyMap.put(entityId, list);
        }

        list.addFirst(trip);
    }

    public String history(boolean isDriver, String entityId) {
        MyHashMap<String, MyLinkedList<Trip>> historyMap = isDriver ? driverHistory : passengerHistory;
        MyLinkedList<Trip> list = historyMap.get(entityId);
        if (list == null || list.isEmpty()) {
            return "No history for '" + entityId + "'.";
        }

        String roleLabel = isDriver ? "Driver " : "Passenger ";
        StringBuilder sb = new StringBuilder();
        sb.append(roleLabel).append(entityId).append(" history (newest first):");
        MyLinkedList.Node<Trip> node = list.head;
        while (node != null) {
            sb.append("\n  - ").append(node.element);
            node = node.next;
        }
        return sb.toString();
    }

    public String stats(String optionalDriverId) {
        if (optionalDriverId != null) {
            Driver driver = drivers.get(optionalDriverId);
            if (driver == null) {
                return "ERROR: Driver not found.";
            }
            return driver.toString();
        }

        double avgWait = 0.0;
        if (assignedCount > 0) {
            avgWait = (double) totalWaitingTime / assignedCount;
        }

        double totalEarnings = 0.0;
        MyArrayList<Driver> allDrivers = drivers.values();
        StringBuilder perDriverDetails = new StringBuilder();

        for (int i = 0; i < allDrivers.size(); i++) {
            Driver d = allDrivers.get(i);
            totalEarnings += d.dailyEarnings;
            if (allDrivers.size() <= 20) {
                perDriverDetails.append("\n  ").append(String.format("%-5s %-10s  trips=%-3d  earnings=%s",
                        d.id, d.name, d.completedTrips, TextUtil.format2(d.dailyEarnings)));
            }
        }

        return "STATS (t=" + currentTime + "): locs=" + map.activeLocationCount
            + ", edges=" + map.activeRoadCount
            + ", drivers=" + drivers.size()
            + ", waiting=" + waitingCount
            + ", active=" + activeTrips.size()
            + ", completed=" + completedCount
            + ", cancelled=" + cancelledCount
            + ", avgWait=" + TextUtil.format2(avgWait)
            + ", totalEarnings=" + TextUtil.format2(totalEarnings)
            + perDriverDetails;
    }

    public String hotZones() {
        return demandZones.reportHotZones(currentTime, map, drivers);
    }

    public String loadMap(String filePath) {
        return StateStorage.loadMap(this, filePath);
    }

    public String saveState(String filePath) {
        return StateStorage.saveState(this, filePath);
    }

    public String loadState(String filePath) {
        return StateStorage.loadState(this, filePath);
    }

    private MyLinkedList<Driver> getOrCreateDriverList(MyHashMap<String, MyLinkedList<Driver>> mapRef, String key) {
        MyLinkedList<Driver> list = mapRef.get(key);
        if (list == null) {
            list = new MyLinkedList<>();
            mapRef.put(key, list);
        }
        return list;
    }
}
