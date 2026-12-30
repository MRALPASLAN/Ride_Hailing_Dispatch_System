package model;

import ds.MyArrayList;

public class Route {
    public final boolean reachable;
    public final MyArrayList<String> path;
    public final double totalCost;

    public Route(boolean reachable, MyArrayList<String> path, double totalCost) {
        this.reachable = reachable;
        this.path = path;
        this.totalCost = totalCost;
    }

    public static Route unreachable() {
        return new Route(false, new MyArrayList<>(), Double.POSITIVE_INFINITY);
    }

    public boolean containsEdge(String fromId, String toId) {
        for (int i = 0; i + 1 < path.size(); i++) {
            if (path.get(i).equals(fromId) && path.get(i + 1).equals(toId)) {
                return true;
            }
        }
        return false;
    }

    public String formatPath() {
        if (!reachable || path.isEmpty()) {
            return "UNREACHABLE";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < path.size(); i++) {
            if (i > 0) {
                sb.append(" -> ");
            }
            sb.append(path.get(i));
        }
        return sb.toString();
    }
}
