package model;

import ds.MyLinkedList;
import ds.TextUtil;

public class Trip implements Comparable<Trip> {
    public final Request request;
    public String driverId;
    public String state;
    public Route currentRoute;
    public double fare;
    public double savedRouteCost;
    public long assignedTime;
    public long completedTime;
    public long waitTime;

    public MyLinkedList.Node<Trip> activeListNode;

    public Trip(Request request) {
        this.request = request;
        this.driverId = null;
        this.state = "REQUESTED";
        this.currentRoute = null;
        this.fare = 0.0;
        this.savedRouteCost = 0.0;
        this.assignedTime = -1;
        this.completedTime = -1;
        this.waitTime = 0;
    }

    public boolean canTransitionTo(String nextState) {
        if (state.equals("REQUESTED")) {
            return nextState.equals("ASSIGNED") || nextState.equals("CANCELLED");
        }
        if (state.equals("ASSIGNED")) {
            return nextState.equals("IN_PROGRESS") || nextState.equals("CANCELLED");
        }
        if (state.equals("IN_PROGRESS")) {
            return nextState.equals("COMPLETED");
        }
        return false;
    }

    public void transitionTo(String nextState) {
        if (!canTransitionTo(nextState)) {
            throw new IllegalStateException("Illegal transition " + state + " -> " + nextState);
        }
        this.state = nextState;
    }

    @Override
    public int compareTo(Trip other) {
        long myTime = (this.completedTime >= 0) ? this.completedTime : this.request.creationTime;
        long otherTime = (other.completedTime >= 0) ? other.completedTime : other.request.creationTime;
        if (myTime != otherTime) {
            return Long.compare(myTime, otherTime);
        }
        return Long.compare(this.request.sequenceNumber, other.request.sequenceNumber);
    }

    @Override
    public String toString() {
        double costToDisplay = savedRouteCost;
        if (currentRoute != null && currentRoute.reachable) {
            costToDisplay = currentRoute.totalCost;
        }
        String driverText = (driverId == null) ? "NONE" : driverId;

        return "Trip[" + request.id
            + ", pax=" + request.passengerId
            + ", drv=" + driverText
            + ", " + request.pickupId + "->" + request.destinationId
            + ", " + state
            + ", cost=" + TextUtil.format2(costToDisplay)
            + ", surge=" + TextUtil.format2(request.surgeAtCreation) + "x"
            + ", fare=" + TextUtil.format2(fare) + "]";
    }
}
