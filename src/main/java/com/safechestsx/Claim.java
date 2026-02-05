package com.safechestsx;

import org.bukkit.Location;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class Claim {
    private final String name;
    private final UUID owner;
    private final Set<UUID> trusted = new HashSet<>();
    private final Set<Location> chests = new HashSet<>();

    public Claim(String name, UUID owner) {
        this.name = name;
        this.owner = owner;
    }

    public String getName() {
        return name;
    }

    public UUID getOwner() {
        return owner;
    }

    public Set<UUID> getTrusted() {
        return Collections.unmodifiableSet(trusted);
    }

    public Set<Location> getChests() {
        return Collections.unmodifiableSet(chests);
    }

    public void addTrusted(UUID uuid) {
        trusted.add(uuid);
    }

    public void removeTrusted(UUID uuid) {
        trusted.remove(uuid);
    }

    public boolean isTrusted(UUID uuid) {
        return owner.equals(uuid) || trusted.contains(uuid);
    }

    public void addChest(Location location) {
        chests.add(normalize(location));
    }

    public void removeChest(Location location) {
        chests.remove(normalize(location));
    }

    public boolean containsChest(Location location) {
        return chests.contains(normalize(location));
    }

    private Location normalize(Location location) {
        return new Location(location.getWorld(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }
}
