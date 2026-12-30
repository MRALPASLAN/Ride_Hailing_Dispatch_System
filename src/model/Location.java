package model;

public class Location {
    public final String id;
    public final String name;
    public final String region;
    public final int vertexIndex;
    public boolean active;

    public Location(String id, String name, String region, int vertexIndex) {
        this.id = id;
        this.name = name;
        this.region = region;
        this.vertexIndex = vertexIndex;
        this.active = true;
    }
}
