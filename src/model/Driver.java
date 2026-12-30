package model;

import ds.MyLinkedList;
import ds.TextUtil;

public class Driver {
    public final String id;
    public final String name;
    public final String vehicleType;
    public String currentLocationId;
    public String status;
    public String activeTripId;
    public double rating;
    public double dailyEarnings;
    public int completedTrips;

    public MyLinkedList.Node<Driver> typeListNode;
    public MyLinkedList.Node<Driver> locationListNode;

    public Driver(String id, String name, String locationId, String vehicleType, double rating) {
        this.id = id;
        this.name = name;
        this.currentLocationId = locationId;
        this.vehicleType = TextUtil.toUpperAscii(vehicleType);
        this.rating = rating;
        this.status = "AVAILABLE";
        this.activeTripId = null;
        this.dailyEarnings = 0.0;
        this.completedTrips = 0;
    }

    @Override
    public String toString() {
        return "Driver[" + id
            + ", " + name
            + ", loc=" + currentLocationId
            + ", " + status
            + ", " + vehicleType
            + ", rating=" + TextUtil.format2(rating)
            + ", trips=" + completedTrips
            + ", earn=" + TextUtil.format2(dailyEarnings) + "]";
    }
}
