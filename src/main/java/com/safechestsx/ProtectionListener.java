package com.safechestsx;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Iterator;
import java.util.Optional;

public class ProtectionListener implements Listener {
    private final SafeChestsX plugin;
    private final ClaimManager claimManager;
    private final SelectionManager selectionManager;

    public ProtectionListener(SafeChestsX plugin, ClaimManager claimManager, SelectionManager selectionManager) {
        this.plugin = plugin;
        this.claimManager = claimManager;
        this.selectionManager = selectionManager;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        removeChestBlocks(event.blockList().iterator());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        removeChestBlocks(event.blockList().iterator());
    }

    private void removeChestBlocks(Iterator<Block> iterator) {
        while (iterator.hasNext()) {
            Block block = iterator.next();
            if (isChest(block.getType())) {
                iterator.remove();
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (!isChest(event.getBlock().getType())) {
            return;
        }
        Player player = event.getPlayer();
        Optional<Claim> claim = claimManager.findClaimByChest(event.getBlock().getLocation());
        if (claim.isPresent() && !claim.get().isTrusted(player.getUniqueId())) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.RED + "هذه الشستات محمية. ليس لديك صلاحية للكسر.");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getClickedBlock() == null) {
            return;
        }
        if (!isChest(event.getClickedBlock().getType())) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        if (isWand(item)) {
            Location location = event.getClickedBlock().getLocation();
            if (selectionManager.getSelections(player.getUniqueId()).contains(location)) {
                selectionManager.removeSelection(player.getUniqueId(), location);
                player.sendMessage(ChatColor.YELLOW + "تم إزالة الشست من التحديد.");
            } else {
                selectionManager.addSelection(player.getUniqueId(), location);
                player.sendMessage(ChatColor.GREEN + "تم إضافة الشست إلى التحديد.");
            }
            event.setCancelled(true);
            return;
        }
        Optional<Claim> claim = claimManager.findClaimByChest(event.getClickedBlock().getLocation());
        if (claim.isPresent() && !claim.get().isTrusted(player.getUniqueId())) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.RED + "هذه الشستات محمية. ليس لديك صلاحية للفتح.");
        }
    }

    private boolean isChest(Material material) {
        return material == Material.CHEST || material == Material.TRAPPED_CHEST;
    }

    private boolean isWand(ItemStack item) {
        if (item == null || item.getType() != Material.WOODEN_SHOVEL) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        return meta.getPersistentDataContainer().has(plugin.getWandKey(), PersistentDataType.BYTE);
    }
}
