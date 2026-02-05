package com.safechestsx;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;

public class SafeChestsX extends JavaPlugin {
    private ClaimManager claimManager;
    private SelectionManager selectionManager;
    private NamespacedKey wandKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.wandKey = new NamespacedKey(this, "claim_wand");
        this.claimManager = new ClaimManager(this);
        this.selectionManager = new SelectionManager();

        claimManager.load();

        getServer().getPluginManager().registerEvents(
                new ProtectionListener(this, claimManager, selectionManager),
                this
        );

        ClaimChestCommand command = new ClaimChestCommand(this, claimManager, selectionManager);
        getCommand("claimchest").setExecutor(command);
        getCommand("claimchest").setTabCompleter(command);
    }

    @Override
    public void onDisable() {
        claimManager.save();
    }

    public NamespacedKey getWandKey() {
        return wandKey;
    }
}
