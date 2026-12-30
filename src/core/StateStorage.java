package core;

import ds.MyArrayList;
import ds.MyHashMap;
import ds.MyPriorityQueue;
import ds.TextUtil;
import model.Driver;
import model.Location;
import model.Request;
import model.Road;
import model.Route;
import model.Trip;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.PrintWriter;

public class StateStorage {
    public static String loadMap(DispatchSystem system, String filePath) {
        int loadedLocations = 0;
        int loadedRoads = 0;

        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }

                String[] parts = line.split("\\s+");
                String tag = TextUtil.toUpperAscii(parts[0]);

                if ((tag.equals("LOCATION") || tag.equals("LOC")) && parts.length >= 3) {
                    String region = (parts.length >= 4) ? parts[3] : "DEFAULT";
                    if (system.map.addLocation(parts[1], parts[2], region)) {
                        system.demandZones.getOrCreateZone(region);
                        loadedLocations++;
                    }
                } else if (tag.equals("ROAD") && parts.length >= 4) {
                    boolean oneWay = false;
                    boolean closed = false;
                    for (int i = 4; i < parts.length; i++) {
                        String flag = TextUtil.toUpperAscii(parts[i]);
                        if (flag.equals("ONEWAY") || flag.equals("ONE_WAY")) {
                            oneWay = true;
                        }
                        if (flag.equals("CLOSED")) {
                            closed = true;
                        }
                    }

                    double cost = Double.parseDouble(parts[3]);
                    if (system.map.addRoad(parts[1], parts[2], cost, oneWay)) {
                        if (closed) {
                            system.map.setRoadClosed(parts[1], parts[2], true);
                        }
                        loadedRoads++;
                    }
                }
            }
        } catch (Exception e) {
            return "ERROR: Cannot load map '" + filePath + "': " + e.getMessage();
        }

        return "OK: Loaded map (" + loadedLocations + " locations, " + loadedRoads + " roads).";
    }

    public static String saveState(DispatchSystem system, String filePath) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filePath))) {
            writer.println("META " + system.currentTime
                + " " + system.requestSequence
                + " " + system.totalWaitingTime
                + " " + system.assignedCount
                + " " + system.completedCount
                + " " + system.cancelledCount);

            for (int i = 0; i < system.map.locations.size(); i++) {
                Location loc = system.map.locations.get(i);
                if (loc.active) {
                    writer.println("LOC " + loc.id + " " + loc.name + " " + loc.region);
                }
            }

            MyHashMap<String, Boolean> writtenPairs = new MyHashMap<>();
            MyArrayList<Road> roads = system.map.roadByEdgeKey.values();
            for (int i = 0; i < roads.size(); i++) {
                Road road = roads.get(i);
                if (!road.oneWay) {
                    String pairKey;
                    if (road.fromId.compareTo(road.toId) < 0) {
                        pairKey = road.fromId + "|" + road.toId;
                    } else {
                        pairKey = road.toId + "|" + road.fromId;
                    }
                    if (writtenPairs.containsKey(pairKey)) {
                        continue;
                    }
                    writtenPairs.put(pairKey, Boolean.TRUE);
                }

                String directionText = road.oneWay ? "ONEWAY" : "TWOWAY";
                String statusText = road.closed ? "CLOSED" : "OPEN";
                writer.println("ROAD " + road.fromId + " " + road.toId + " " + road.cost
                    + " " + directionText + " " + statusText);
            }

            MyArrayList<Driver> drivers = system.drivers.values();
            for (int i = 0; i < drivers.size(); i++) {
                Driver d = drivers.get(i);
                String activeTripText = (d.activeTripId == null) ? "NONE" : d.activeTripId;
                writer.println("DRV " + d.id + " " + d.name + " " + d.currentLocationId
                    + " " + d.vehicleType + " " + d.rating + " " + d.status
                    + " " + d.completedTrips + " " + d.dailyEarnings + " " + activeTripText);
            }

            MyPriorityQueue<Trip> orderedTrips = new MyPriorityQueue<>();
            MyArrayList<Trip> allTrips = system.trips.values();
            for (int i = 0; i < allTrips.size(); i++) {
                orderedTrips.enqueue(allTrips.get(i));
            }
            while (!orderedTrips.isEmpty()) {
                Trip trip = orderedTrips.dequeue();
                Request req = trip.request;
                double routeCost = trip.savedRouteCost;
                if (trip.currentRoute != null && trip.currentRoute.reachable) {
                    routeCost = trip.currentRoute.totalCost;
                }
                String drvText = (trip.driverId == null) ? "NONE" : trip.driverId;

                writer.println("TRIP " + req.id + " " + req.passengerId + " " + req.pickupId + " " + req.destinationId
                    + " " + req.creationTime + " " + req.vehicleType + " " + req.serviceClass
                    + " " + req.sequenceNumber + " " + req.surgeAtCreation
                    + " " + trip.state + " " + drvText + " " + trip.fare
                    + " " + trip.assignedTime + " " + trip.completedTime + " " + trip.waitTime + " " + routeCost);
            }

            MyArrayList<DemandZoneManager.Zone> allZones = system.demandZones.zones.values();
            for (int i = 0; i < allZones.size(); i++) {
                DemandZoneManager.Zone zone = allZones.get(i);
                zone.ageRequests(system.currentTime, system.demandZones.windowMinutes);
                for (int j = 0; j < zone.recentRequestTimes.getSize(); j++) {
                    writer.println("DEMAND " + zone.regionId + " " + zone.recentRequestTimes.getAt(j));
                }
            }
        } catch (Exception e) {
            return "ERROR: Save failed: " + e.getMessage();
        }

        return "OK: Saved state to '" + filePath + "'.";
    }

    public static String loadState(DispatchSystem system, String filePath) {
        system.reset();

        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }

                String[] p = line.split("\\s+");
                String tag = TextUtil.toUpperAscii(p[0]);

                if (tag.equals("META")) {
                    system.currentTime = Long.parseLong(p[1]);
                    system.requestSequence = Long.parseLong(p[2]);
                    system.totalWaitingTime = Long.parseLong(p[3]);
                    system.assignedCount = Integer.parseInt(p[4]);
                    system.completedCount = Integer.parseInt(p[5]);
                    system.cancelledCount = Integer.parseInt(p[6]);
                } else if (tag.equals("LOC")) {
                    system.map.addLocation(p[1], p[2], p[3]);
                    system.demandZones.getOrCreateZone(p[3]);
                } else if (tag.equals("ROAD")) {
                    boolean oneWay = p[4].equals("ONEWAY");
                    system.map.addRoad(p[1], p[2], Double.parseDouble(p[3]), oneWay);
                    if (p.length >= 6 && p[5].equals("CLOSED")) {
                        system.map.setRoadClosed(p[1], p[2], true);
                    }
                } else if (tag.equals("DRV")) {
                    Driver driver = new Driver(p[1], p[2], p[3], p[4], Double.parseDouble(p[5]));
                    driver.status = p[6];
                    driver.completedTrips = Integer.parseInt(p[7]);
                    driver.dailyEarnings = Double.parseDouble(p[8]);
                    driver.activeTripId = p[9].equals("NONE") ? null : p[9];
                    system.drivers.put(driver.id, driver);
                    if (driver.status.equals("AVAILABLE")) {
                        system.indexAvailableDriver(driver);
                    }
                } else if (tag.equals("TRIP")) {
                    Request req = new Request(
                        p[1], p[2], p[3], p[4],
                        Long.parseLong(p[5]),
                        p[6], p[7],
                        Long.parseLong(p[8]),
                        Double.parseDouble(p[9])
                    );
                    Trip trip = new Trip(req);
                    trip.state = p[10];
                    trip.driverId = p[11].equals("NONE") ? null : p[11];
                    trip.fare = Double.parseDouble(p[12]);
                    trip.assignedTime = Long.parseLong(p[13]);
                    trip.completedTime = Long.parseLong(p[14]);
                    trip.waitTime = Long.parseLong(p[15]);
                    trip.savedRouteCost = Double.parseDouble(p[16]);
                    system.trips.put(req.id, trip);

                    restoreTripMembership(system, trip);
                } else if (tag.equals("DEMAND")) {
                    system.demandZones.getOrCreateZone(p[1]).recentRequestTimes.enqueue(Long.parseLong(p[2]));
                }
            }
        } catch (Exception e) {
            return "ERROR: Load failed: " + e.getMessage();
        }

        return "OK: Loaded state (" + system.map.activeLocationCount + " locs, "
            + system.drivers.size() + " drivers, " + system.trips.size() + " trips).";
    }

    private static void restoreTripMembership(DispatchSystem system, Trip trip) {
        if (trip.state.equals("REQUESTED")) {
            system.waitingQueue.enqueue(trip.request);
            system.waitingCount++;
        } else if (trip.state.equals("ASSIGNED") || trip.state.equals("IN_PROGRESS")) {
            trip.activeListNode = system.activeTrips.addLast(trip);
            Driver driver = system.drivers.get(trip.driverId);
            if (trip.state.equals("ASSIGNED")) {
                Route pickupLeg = system.map.shortestPath(driver.currentLocationId, trip.request.pickupId);
                Route rideLeg = system.map.shortestPath(trip.request.pickupId, trip.request.destinationId);
                trip.currentRoute = CityGraph.combineRoutes(pickupLeg, rideLeg);
            } else {
                trip.currentRoute = system.map.shortestPath(driver.currentLocationId, trip.request.destinationId);
            }
        } else if (trip.state.equals("COMPLETED")) {
            system.recordHistory(true, trip.driverId, trip);
            system.recordHistory(false, trip.request.passengerId, trip);
        } else if (trip.state.equals("CANCELLED")) {
            system.recordHistory(false, trip.request.passengerId, trip);
        }
    }
}
