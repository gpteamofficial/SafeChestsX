package com.safechestsx;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class ClaimManager {
    private final JavaPlugin plugin;
    private final Map<String, Claim> claims = new HashMap<>();
    private final File dataFile;

    public ClaimManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "claims.yml");
    }

    public void load() {
        if (!dataFile.exists()) {
            return;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection section = config.getConfigurationSection("claims");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection claimSection = section.getConfigurationSection(key);
            if (claimSection == null) {
                continue;
            }
            UUID owner = UUID.fromString(claimSection.getString("owner"));
            String name = claimSection.getString("name");
            Claim claim = new Claim(name, owner);
            for (String trusted : claimSection.getStringList("trusted")) {
                try {
                    claim.addTrusted(UUID.fromString(trusted));
                } catch (IllegalArgumentException ignored) {
                }
            }
            for (String locString : claimSection.getStringList("chests")) {
                Location loc = deserializeLocation(locString);
                if (loc != null) {
                    claim.addChest(loc);
                }
            }
            claims.put(key, claim);
        }
    }

    public void save() {
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        YamlConfiguration config = new YamlConfiguration();
        ConfigurationSection section = config.createSection("claims");
        for (Map.Entry<String, Claim> entry : claims.entrySet()) {
            Claim claim = entry.getValue();
            ConfigurationSection claimSection = section.createSection(entry.getKey());
            claimSection.set("owner", claim.getOwner().toString());
            claimSection.set("name", claim.getName());
            List<String> trusted = new ArrayList<>();
            for (UUID uuid : claim.getTrusted()) {
                trusted.add(uuid.toString());
            }
            claimSection.set("trusted", trusted);
            List<String> chests = new ArrayList<>();
            for (Location location : claim.getChests()) {
                chests.add(serializeLocation(location));
            }
            claimSection.set("chests", chests);
        }
        try {
            config.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save claims.yml: " + e.getMessage());
        }
    }

    public Optional<Claim> getClaim(String name, UUID owner) {
        return Optional.ofNullable(claims.get(getClaimKey(name, owner)));
    }

    public List<Claim> getClaimsOwned(UUID owner) {
        List<Claim> results = new ArrayList<>();
        for (Claim claim : claims.values()) {
            if (claim.getOwner().equals(owner)) {
                results.add(claim);
            }
        }
        return results;
    }

    public void addClaim(Claim claim) {
        claims.put(getClaimKey(claim.getName(), claim.getOwner()), claim);
    }

    public void removeClaim(Claim claim) {
        claims.remove(getClaimKey(claim.getName(), claim.getOwner()));
    }

    public Optional<Claim> findClaimByChest(Location location) {
        for (Claim claim : claims.values()) {
            if (claim.containsChest(location)) {
                return Optional.of(claim);
            }
        }
        return Optional.empty();
    }

    public String getClaimKey(String name, UUID owner) {
        return owner + ":" + name.toLowerCase(Locale.ROOT);
    }

    private String serializeLocation(Location location) {
        return location.getWorld().getUID() + ":" + location.getBlockX() + ":" + location.getBlockY() + ":" + location.getBlockZ();
    }

    private Location deserializeLocation(String value) {
        String[] parts = value.split(":");
        if (parts.length != 4) {
            return null;
        }
        try {
            UUID worldId = UUID.fromString(parts[0]);
            World world = Bukkit.getWorld(worldId);
            if (world == null) {
                return null;
            }
            int x = Integer.parseInt(parts[1]);
            int y = Integer.parseInt(parts[2]);
            int z = Integer.parseInt(parts[3]);
            return new Location(world, x, y, z);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
