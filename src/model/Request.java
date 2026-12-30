package model;

import ds.TextUtil;

public class Request implements Comparable<Request> {
    public final String id;
    public final String passengerId;
    public final String pickupId;
    public final String destinationId;
    public final String vehicleType;
    public final String serviceClass;
    public final long creationTime;
    public final long sequenceNumber;
    public final double surgeAtCreation;

    public boolean cancelled;

    public Request(
        String id,
        String passengerId,
        String pickupId,
        String destinationId,
        long creationTime,
        String vehicleType,
        String serviceClass,
        long sequenceNumber,
        double surgeAtCreation
    ) {
        this.id = id;
        this.passengerId = passengerId;
        this.pickupId = pickupId;
        this.destinationId = destinationId;
        this.creationTime = creationTime;
        this.vehicleType = TextUtil.toUpperAscii(vehicleType);
        this.serviceClass = TextUtil.toUpperAscii(serviceClass);
        this.sequenceNumber = sequenceNumber;
        this.surgeAtCreation = surgeAtCreation;
        this.cancelled = false;
    }

    @Override
    public int compareTo(Request other) {
        int myRank = getServiceClassRank(this.serviceClass);
        int otherRank = getServiceClassRank(other.serviceClass);
        if (myRank != otherRank) {
            return myRank - otherRank;
        }

        if (this.creationTime != other.creationTime) {
            return Long.compare(this.creationTime, other.creationTime);
        }

        return Long.compare(this.sequenceNumber, other.sequenceNumber);
    }

    private int getServiceClassRank(String sClass) {
        if (sClass.equals("PREMIUM")) {
            return 0;
        }
        return 1;
    }
}
