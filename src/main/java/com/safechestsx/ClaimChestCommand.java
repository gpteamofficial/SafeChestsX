package com.safechestsx;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

public class ClaimChestCommand implements CommandExecutor, TabCompleter {
    private final SafeChestsX plugin;
    private final ClaimManager claimManager;
    private final SelectionManager selectionManager;

    public ClaimChestCommand(SafeChestsX plugin, ClaimManager claimManager, SelectionManager selectionManager) {
        this.plugin = plugin;
        this.claimManager = claimManager;
        this.selectionManager = selectionManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }
        if (args.length == 0) {
            giveWandAndBook(player);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "claim" -> handleClaim(player, args);
            case "trust" -> handleTrust(player, args);
            case "untrust" -> handleUntrust(player, args);
            case "manage" -> handleManage(player, args);
            case "list" -> handleList(player);
            case "help" -> sendHelp(player);
            default -> sendHelp(player);
        }
        return true;
    }

    private void handleClaim(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "استخدم: /claimchest claim <name>");
            return;
        }
        String name = args[1];
        if (claimManager.getClaim(name, player.getUniqueId()).isPresent()) {
            player.sendMessage(ChatColor.RED + "هذا الاسم موجود بالفعل.");
            return;
        }
        Set<org.bukkit.Location> selections = selectionManager.getSelections(player.getUniqueId());
        if (selections.isEmpty()) {
            player.sendMessage(ChatColor.RED + "حدد الشستات بالشفل أولاً.");
            return;
        }
        Claim claim = new Claim(name, player.getUniqueId());
        for (org.bukkit.Location location : selections) {
            claim.addChest(location);
        }
        claimManager.addClaim(claim);
        selectionManager.clear(player.getUniqueId());
        claimManager.save();
        player.sendMessage(ChatColor.GREEN + "تم إنشاء الكلايم وحماية الشستات.");
    }

    private void handleTrust(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "استخدم: /claimchest trust <player> [claim]");
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        String claimName = args.length >= 3 ? args[2] : null;
        if (claimName != null) {
            claimManager.getClaim(claimName, player.getUniqueId()).ifPresentOrElse(claim -> {
                claim.addTrusted(target.getUniqueId());
                claimManager.save();
                player.sendMessage(ChatColor.GREEN + "تم إضافة الثقة.");
            }, () -> player.sendMessage(ChatColor.RED + "الكلايم غير موجود."));
            return;
        }
        List<Claim> claims = claimManager.getClaimsOwned(player.getUniqueId());
        if (claims.isEmpty()) {
            player.sendMessage(ChatColor.RED + "لا يوجد كلايمات لك.");
            return;
        }
        for (Claim claim : claims) {
            claim.addTrusted(target.getUniqueId());
        }
        claimManager.save();
        player.sendMessage(ChatColor.GREEN + "تم إضافة الثقة لكل كلايماتك.");
    }

    private void handleUntrust(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "استخدم: /claimchest untrust <player> [claim]");
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        String claimName = args.length >= 3 ? args[2] : null;
        if (claimName != null) {
            claimManager.getClaim(claimName, player.getUniqueId()).ifPresentOrElse(claim -> {
                claim.removeTrusted(target.getUniqueId());
                claimManager.save();
                player.sendMessage(ChatColor.GREEN + "تم إزالة الثقة.");
            }, () -> player.sendMessage(ChatColor.RED + "الكلايم غير موجود."));
            return;
        }
        List<Claim> claims = claimManager.getClaimsOwned(player.getUniqueId());
        if (claims.isEmpty()) {
            player.sendMessage(ChatColor.RED + "لا يوجد كلايمات لك.");
            return;
        }
        for (Claim claim : claims) {
            claim.removeTrusted(target.getUniqueId());
        }
        claimManager.save();
        player.sendMessage(ChatColor.GREEN + "تم إزالة الثقة من كل كلايماتك.");
    }

    private void handleManage(Player player, String[] args) {
        if (args.length < 3) {
            player.sendMessage(ChatColor.RED + "استخدم: /claimchest manage <claim> <action> -a/--args <value>");
            return;
        }
        String name = args[1];
        String action = args[2].toLowerCase(Locale.ROOT);
        Optional<Claim> claimOptional = claimManager.getClaim(name, player.getUniqueId());
        if (claimOptional.isEmpty()) {
            player.sendMessage(ChatColor.RED + "الكلايم غير موجود.");
            return;
        }
        Claim claim = claimOptional.get();
        String actionArg = extractActionArg(args);
        switch (action) {
            case "add" -> {
                Set<org.bukkit.Location> selections = selectionManager.getSelections(player.getUniqueId());
                if (selections.isEmpty()) {
                    player.sendMessage(ChatColor.RED + "حدد الشستات بالشفل أولاً.");
                    return;
                }
                for (org.bukkit.Location location : selections) {
                    claim.addChest(location);
                }
                selectionManager.clear(player.getUniqueId());
                claimManager.save();
                player.sendMessage(ChatColor.GREEN + "تم إضافة الشستات للكلايم.");
            }
            case "remove" -> {
                Set<org.bukkit.Location> selections = selectionManager.getSelections(player.getUniqueId());
                if (selections.isEmpty()) {
                    player.sendMessage(ChatColor.RED + "حدد الشستات بالشفل أولاً.");
                    return;
                }
                for (org.bukkit.Location location : selections) {
                    claim.removeChest(location);
                }
                selectionManager.clear(player.getUniqueId());
                claimManager.save();
                player.sendMessage(ChatColor.GREEN + "تم إزالة الشستات من الكلايم.");
            }
            case "delete" -> {
                claimManager.removeClaim(claim);
                claimManager.save();
                player.sendMessage(ChatColor.YELLOW + "تم حذف الكلايم.");
            }
            case "trust" -> {
                if (actionArg == null) {
                    player.sendMessage(ChatColor.RED + "حدد اللاعب مع -a أو --args.");
                    return;
                }
                OfflinePlayer target = Bukkit.getOfflinePlayer(actionArg);
                claim.addTrusted(target.getUniqueId());
                claimManager.save();
                player.sendMessage(ChatColor.GREEN + "تم إضافة الثقة.");
            }
            case "untrust" -> {
                if (actionArg == null) {
                    player.sendMessage(ChatColor.RED + "حدد اللاعب مع -a أو --args.");
                    return;
                }
                OfflinePlayer target = Bukkit.getOfflinePlayer(actionArg);
                claim.removeTrusted(target.getUniqueId());
                claimManager.save();
                player.sendMessage(ChatColor.GREEN + "تم إزالة الثقة.");
            }
            case "info" -> {
                player.sendMessage(ChatColor.AQUA + "الكلايم: " + claim.getName());
                player.sendMessage(ChatColor.AQUA + "عدد الشستات: " + claim.getChests().size());
                player.sendMessage(ChatColor.AQUA + "عدد الموثوقين: " + claim.getTrusted().size());
            }
            default -> player.sendMessage(ChatColor.RED + "إجراء غير معروف.");
        }
    }

    private void handleList(Player player) {
        List<Claim> claims = claimManager.getClaimsOwned(player.getUniqueId());
        if (claims.isEmpty()) {
            player.sendMessage(ChatColor.YELLOW + "لا يوجد كلايمات.");
            return;
        }
        player.sendMessage(ChatColor.AQUA + "كلايماتك:");
        for (Claim claim : claims) {
            player.sendMessage(ChatColor.GRAY + "- " + claim.getName() + " (" + claim.getChests().size() + " شست)");
        }
    }

    private void sendHelp(Player player) {
        player.sendMessage(ChatColor.GOLD + "SafeChestsX Commands:");
        player.sendMessage(ChatColor.YELLOW + "/claimchest" + ChatColor.WHITE + " يعطيك الشفل والكتاب.");
        player.sendMessage(ChatColor.YELLOW + "/claimchest claim <name>" + ChatColor.WHITE + " إنشاء كلايم.");
        player.sendMessage(ChatColor.YELLOW + "/claimchest trust <player> [claim]" + ChatColor.WHITE + " إضافة موثوق.");
        player.sendMessage(ChatColor.YELLOW + "/claimchest untrust <player> [claim]" + ChatColor.WHITE + " إزالة موثوق.");
        player.sendMessage(ChatColor.YELLOW + "/claimchest manage <claim> <action> -a/--args" + ChatColor.WHITE + " إدارة.");
        player.sendMessage(ChatColor.YELLOW + "/claimchest list" + ChatColor.WHITE + " قائمة الكلايمات.");
    }

    private void giveWandAndBook(Player player) {
        ItemStack wand = new ItemStack(org.bukkit.Material.WOODEN_SHOVEL);
        ItemMeta meta = wand.getItemMeta();
        meta.setDisplayName(ChatColor.AQUA + "SafeChests Wand");
        meta.getPersistentDataContainer().set(plugin.getWandKey(), PersistentDataType.BYTE, (byte) 1);
        meta.setLore(List.of(
                ChatColor.GRAY + "اضغط على الشستات لتحديدها",
                ChatColor.GRAY + "ثم استخدم /claimchest claim <name>"
        ));
        wand.setItemMeta(meta);

        ItemStack book = new ItemStack(org.bukkit.Material.WRITTEN_BOOK);
        BookMeta bookMeta = (BookMeta) book.getItemMeta();
        bookMeta.setTitle("SafeChestsX Guide");
        bookMeta.setAuthor("SafeChestsX");
        bookMeta.addPage(
                ChatColor.DARK_AQUA + "مرحباً بك في SafeChestsX\n\n" +
                        ChatColor.BLACK + "1) استخدم الشفل لتحديد الشستات.\n" +
                        "2) /claimchest claim <name> لإنشاء كلايم.\n" +
                        "3) /claimchest trust <player> لإضافة موثوق.\n" +
                        "4) /claimchest manage <name> <action> -a <player> لإدارة الثقة.\n"
        );
        book.setItemMeta(bookMeta);

        player.getInventory().addItem(wand, book);
        player.sendMessage(ChatColor.GREEN + "تم إعطاؤك الشفل والكتاب.");
    }

    private String extractActionArg(String[] args) {
        for (int i = 3; i < args.length; i++) {
            if ("-a".equalsIgnoreCase(args[i]) || "--args".equalsIgnoreCase(args[i])) {
                if (i + 1 < args.length) {
                    return args[i + 1];
                }
            }
        }
        return null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return partial(args[0], List.of("claim", "trust", "untrust", "manage", "list", "help"));
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("manage")) {
            return partial(args[1], claimNames(sender));
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("manage")) {
            return partial(args[2], List.of("add", "remove", "delete", "trust", "untrust", "info"));
        }
        return Collections.emptyList();
    }

    private List<String> claimNames(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            return Collections.emptyList();
        }
        List<String> names = new ArrayList<>();
        for (Claim claim : claimManager.getClaimsOwned(player.getUniqueId())) {
            names.add(claim.getName());
        }
        return names;
    }

    private List<String> partial(String token, List<String> options) {
        if (token == null || token.isEmpty()) {
            return options;
        }
        List<String> matches = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(token.toLowerCase(Locale.ROOT))) {
                matches.add(option);
            }
        }
        return matches;
    }
}
