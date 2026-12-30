package model;

public class Road {
    public final String fromId;
    public final String toId;
    public final int fromIndex;
    public final int toIndex;
    public final double cost;
    public final boolean oneWay;
    public boolean closed;

    public Road(String fromId, String toId, int fromIndex, int toIndex, double cost, boolean oneWay) {
        this.fromId = fromId;
        this.toId = toId;
        this.fromIndex = fromIndex;
        this.toIndex = toIndex;
        this.cost = cost;
        this.oneWay = oneWay;
        this.closed = false;
    }
}
