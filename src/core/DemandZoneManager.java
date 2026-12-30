package core;

import ds.ArrayQueue;
import ds.MyArrayList;
import ds.MyHashMap;
import ds.MyPriorityQueue;
import ds.TextUtil;
import model.Driver;

public class DemandZoneManager {
    public static class Zone implements Comparable<Zone> {
        public final String regionId;
        public final ArrayQueue<Long> recentRequestTimes;
        public int availableDrivers;

        public Zone(String regionId) {
            this.regionId = regionId;
            this.recentRequestTimes = new ArrayQueue<>();
            this.availableDrivers = 0;
        }

        public void ageRequests(long currentTime, long windowMinutes) {
            while (!recentRequestTimes.isEmpty()) {
                long oldestTime = recentRequestTimes.peek();
                if (currentTime - oldestTime > windowMinutes) {
                    recentRequestTimes.dequeue();
                } else {
                    break;
                }
            }
        }

        public double computeSurge() {
            int recentCount = recentRequestTimes.getSize();
            if (recentCount == 0) {
                return 1.0;
            }

            double surge;
            if (availableDrivers <= 0) {
                surge = 1.0 + 0.5 * recentCount;
            } else {
                double demandRatio = (double) recentCount / availableDrivers;
                if (demandRatio <= 1.0) {
                    surge = 1.0;
                } else {
                    surge = 1.0 + 0.5 * (demandRatio - 1.0);
                }
            }

            if (surge < 1.0) {
                surge = 1.0;
            }
            if (surge > 3.0) {
                surge = 3.0;
            }
            return Math.round(surge * 100.0) / 100.0;
        }

        @Override
        public int compareTo(Zone other) {
            int countDiff = other.recentRequestTimes.getSize() - this.recentRequestTimes.getSize();
            if (countDiff != 0) {
                return countDiff;
            }
            int surgeDiff = Double.compare(other.computeSurge(), this.computeSurge());
            if (surgeDiff != 0) {
                return surgeDiff;
            }
            return this.regionId.compareTo(other.regionId);
        }
    }

    public final MyHashMap<String, Zone> zones = new MyHashMap<>();
    public long windowMinutes = 15;

    public void clear() {
        zones.clear();
    }

    public Zone getOrCreateZone(String regionId) {
        Zone zone = zones.get(regionId);
        if (zone == null) {
            zone = new Zone(regionId);
            zones.put(regionId, zone);
        }
        return zone;
    }

    public double recordRequest(String regionId, long timestamp) {
        Zone zone = getOrCreateZone(regionId);
        zone.ageRequests(timestamp, windowMinutes);
        zone.recentRequestTimes.enqueue(timestamp);
        return zone.computeSurge();
    }

    public void updateAvailableDrivers(String regionId, int delta) {
        Zone zone = getOrCreateZone(regionId);
        zone.availableDrivers = zone.availableDrivers + delta;
        if (zone.availableDrivers < 0) {
            zone.availableDrivers = 0;
        }
    }

    public String reportHotZones(long currentTime, CityGraph map, MyHashMap<String, Driver> drivers) {
        MyArrayList<Zone> allZones = zones.values();
        if (allZones.isEmpty()) {
            return "INFO: No zones registered.";
        }

        MyPriorityQueue<Zone> rankedZones = new MyPriorityQueue<>();
        for (int i = 0; i < allZones.size(); i++) {
            Zone zone = allZones.get(i);
            zone.ageRequests(currentTime, windowMinutes);
            rankedZones.enqueue(zone);
        }

        MyHashMap<String, Boolean> hotRegions = new MyHashMap<>();
        StringBuilder sb = new StringBuilder();
        sb.append("HOT ZONES (t=").append(currentTime).append(", win=").append(windowMinutes).append("):");
        sb.append("\n  ").append(String.format("%-2s %-10s %5s %5s %7s  %s",
                "#", "Zone", "Reqs", "Avail", "Surge", "Status"));
        sb.append("\n  ").append("-- ---------- ----- ----- -------  ------");

        int rank = 0;
        int highestRequestCount = -1;
        while (!rankedZones.isEmpty()) {
            Zone zone = rankedZones.dequeue();
            int reqCount = zone.recentRequestTimes.getSize();
            double surge = zone.computeSurge();

            if (highestRequestCount < 0) {
                highestRequestCount = reqCount;
            }

            boolean isHot = (reqCount > 0) && (surge > 1.0 || reqCount == highestRequestCount);
            if (isHot) {
                hotRegions.put(zone.regionId, Boolean.TRUE);
            }

            rank++;
            String statusTag = isHot ? "[HOT]" : "";
            sb.append("\n  ").append(String.format("%-2d %-10s %5d %5d %7s  %s",
                    rank, zone.regionId, reqCount, zone.availableDrivers,
                    TextUtil.format2(surge) + "x", statusTag).trim());
        }

        if (!hotRegions.isEmpty()) {
            sb.append("\n\nIDLE DRIVER RECOMMENDATIONS:");
            MyArrayList<Driver> allDrivers = drivers.values();
            for (int i = 0; i < allDrivers.size(); i++) {
                Driver driver = allDrivers.get(i);
                if (!driver.status.equals("AVAILABLE")) {
                    continue;
                }

                CityGraph.NearestZoneResult nearest = map.findNearestHotZone(driver.currentLocationId, hotRegions);
                String prefix = String.format("%-4s (@%-3s)", driver.id, driver.currentLocationId);
                sb.append("\n  ").append(prefix).append(" -> ");
                if (nearest == null) {
                    sb.append("No hot zone reachable");
                } else if (nearest.travelCost == 0.0) {
                    sb.append("Already in ").append(nearest.regionId);
                } else {
                    sb.append("Go to ").append(nearest.regionId)
                      .append(" via ").append(nearest.targetLocationId)
                      .append(" (cost=").append(TextUtil.format2(nearest.travelCost)).append(")");
                }
            }
        }

        return sb.toString();
    }
}
