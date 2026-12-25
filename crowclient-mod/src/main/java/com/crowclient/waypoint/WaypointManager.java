package com.crowclient.waypoint;

import java.util.ArrayList;
import java.util.List;

public class WaypointManager {
    private final List<Waypoint> waypoints = new ArrayList<>();

    public List<Waypoint> getAll() {
        return waypoints;
    }

    public void add(Waypoint wp) {
        waypoints.add(wp);
    }

    public void remove(int index) {
        if (index >= 0 && index < waypoints.size()) {
            waypoints.remove(index);
        }
    }
}
