package com.safechestsx;

import org.bukkit.Location;

import java.util.*;

public class SelectionManager {
    private final Map<UUID, Set<Location>> selections = new HashMap<>();

    public void addSelection(UUID playerId, Location location) {
        selections.computeIfAbsent(playerId, ignored -> new HashSet<>())
                .add(normalize(location));
    }

    public void removeSelection(UUID playerId, Location location) {
        Set<Location> set = selections.get(playerId);
        if (set == null) {
            return;
        }
        set.remove(normalize(location));
        if (set.isEmpty()) {
            selections.remove(playerId);
        }
    }

    public Set<Location> getSelections(UUID playerId) {
        return selections.getOrDefault(playerId, Collections.emptySet());
    }

    public void clear(UUID playerId) {
        selections.remove(playerId);
    }

    private Location normalize(Location location) {
        return new Location(location.getWorld(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }
}
