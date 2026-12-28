package dev.notdonut.mysteryplugin;

import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

public final class MysteryPlugin extends JavaPlugin implements Listener {
    private final Map<UUID, Double> balances = new HashMap<>();
    private final Map<UUID, UUID> requests = new HashMap<>();
    private final Map<UUID, BukkitTask> requestTasks = new HashMap<>();
    private final Random random = new Random();
    private File balanceFile, auctionFile;
    private FileConfiguration balanceData, auctions;

    @Override public void onEnable() {
        saveDefaultConfig();
        loadFiles();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("Original SMP systems enabled.");
    }

    @Override public void onDisable() {
        saveBalances();
        saveAuctions();
        requestTasks.values().forEach(BukkitTask::cancel);
    }

    private void loadFiles() {
        if (!getDataFolder().exists()) getDataFolder().mkdirs();
        balanceFile = new File(getDataFolder(), "balances.yml");
        auctionFile = new File(getDataFolder(), "auctions.yml");
        try { if (!balanceFile.exists()) balanceFile.createNewFile(); if (!auctionFile.exists()) auctionFile.createNewFile(); }
        catch (IOException e) { throw new IllegalStateException("Cannot create data files", e); }
        balanceData = YamlConfiguration.loadConfiguration(balanceFile);
        auctions = YamlConfiguration.loadConfiguration(auctionFile);
        for (String key : balanceData.getKeys(false)) {
            try { balances.put(UUID.fromString(key), balanceData.getDouble(key)); }
            catch (IllegalArgumentException ignored) { getLogger().warning("Ignoring invalid balance key " + key); }
        }
        if (!auctions.isConfigurationSection("listings")) auctions.createSection("listings");
    }

    private void saveBalances() {
        balances.forEach((id, amount) -> balanceData.set(id.toString(), money(amount)));
        saveYaml(balanceData, balanceFile);
    }
    private void saveAuctions() { saveYaml(auctions, auctionFile); }
    private void saveYaml(FileConfiguration data, File file) {
        try { data.save(file); } catch (IOException e) { getLogger().severe("Save failed: " + e.getMessage()); }
    }
    private static double money(double n) { return BigDecimal.valueOf(n).setScale(2, RoundingMode.HALF_UP).doubleValue(); }
    private double balance(UUID id) { return money(balances.getOrDefault(id, getConfig().getDouble("economy.starting-balance", 0))); }
    private void setBalance(UUID id, double n) { balances.put(id, money(n)); saveBalances(); }
    private double amount(String s) {
        try { double n = Double.parseDouble(s); return Double.isFinite(n) ? money(n) : -1; }
        catch (NumberFormatException e) { return -1; }
    }
    private String cash(double n) { return getConfig().getString("economy.currency-symbol", "$") + String.format(Locale.US, "%,.2f", money(n)); }
    private void msg(CommandSender s, String m) { s.sendMessage(Component.text(getConfig().getString("messages.prefix", "§bSMP §8» §r") + m)); }
    private boolean player(CommandSender s) { if (s instanceof Player) return true; msg(s, "This command can only be used in-game."); return false; }
    private boolean admin(CommandSender s) { if (s.hasPermission("mystery.admin")) return true; msg(s, "You do not have permission."); return false; }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase(Locale.ROOT);
        switch (cmd) {
            case "donut", "menu" -> { if (player(sender)) mainMenu((Player)sender); }
            case "bal", "balance" -> {
                if (!player(sender)) break;
                Player target = args.length == 0 ? (Player)sender : Bukkit.getPlayerExact(args[0]);
                if (target == null) msg(sender, "That player is not online.");
                else msg(sender, target.getName() + "'s balance: " + cash(balance(target.getUniqueId())));
            }
            case "pay" -> {
                if (!player(sender)) break;
                if (args.length != 2) { msg(sender, "Usage: /pay <player> <amount>"); break; }
                Player from = (Player)sender, to = Bukkit.getPlayerExact(args[0]);
                double n = amount(args[1]);
                if (to == null || to.equals(from)) msg(sender, "Choose another online player.");
                else if (n <= 0) msg(sender, "Enter a valid amount.");
                else if (balance(from.getUniqueId()) < n) msg(sender, "Insufficient funds.");
                else {
                    setBalance(from.getUniqueId(), balance(from.getUniqueId()) - n);
                    setBalance(to.getUniqueId(), balance(to.getUniqueId()) + n);
                    msg(from, "Paid " + to.getName() + " " + cash(n) + ".");
                    msg(to, "Received " + cash(n) + " from " + from.getName() + ".");
                }
            }
            case "sethome" -> {
                if (!player(sender)) break;
                Player p = (Player)sender; String home = homeName(args);
                ConfigurationSection section = getConfig().getConfigurationSection("homes-data." + p.getUniqueId());
                if (section == null) section = getConfig().createSection("homes-data." + p.getUniqueId());
                if (!section.contains(home) && section.getKeys(false).size() >= homeLimit(p)) { msg(p, "Home limit reached (" + homeLimit(p) + ")."); break; }
                getConfig().set("homes-data." + p.getUniqueId() + "." + home, p.getLocation());
                saveConfig(); msg(p, "Home '" + home + "' set.");
            }
            case "home" -> {
                if (!player(sender)) break;
                Player p = (Player)sender; String key = "homes-data." + p.getUniqueId() + "." + homeName(args);
                Location loc = getConfig().getLocation(key);
                if (loc == null || loc.getWorld() == null) msg(p, "Home not found.");
                else { p.teleport(loc); msg(p, "Teleported home."); }
            }
            case "delhome" -> {
                if (!player(sender)) break;
                Player p = (Player)sender; String key = "homes-data." + p.getUniqueId() + "." + homeName(args);
                if (!getConfig().contains(key)) msg(p, "Home not found.");
                else { getConfig().set(key, null); saveConfig(); msg(p, "Home deleted."); }
            }
            case "homes" -> {
                if (!player(sender)) break;
                Player p = (Player)sender; ConfigurationSection h = getConfig().getConfigurationSection("homes-data." + p.getUniqueId());
                msg(p, h == null || h.getKeys(false).isEmpty() ? "No homes. Use /sethome <name>." : "Homes (" + h.getKeys(false).size() + "/" + homeLimit(p) + "): " + String.join(", ", h.getKeys(false)));
            }
            case "spawn" -> {
                if (!player(sender)) break;
                Location loc = getConfig().getLocation("spawn");
                if (loc == null || loc.getWorld() == null) msg(sender, "Spawn is not configured.");
                else { ((Player)sender).teleport(loc); msg(sender, "Teleported to spawn."); }
            }
            case "setspawn" -> {
                if (!admin(sender) || !player(sender)) break;
                getConfig().set("spawn", ((Player)sender).getLocation()); saveConfig(); msg(sender, "Spawn set.");
            }
            case "rtp" -> {
                if (!player(sender)) break;
                String wn = args.length > 0 ? args[0] : getConfig().getString("rtp.default-world", "world");
                World w = Bukkit.getWorld(wn);
                if (w == null) msg(sender, "World is not loaded."); else rtp((Player)sender, w);
            }
            case "sell" -> { if (player(sender)) sell((Player)sender); }
            case "shop" -> { if (player(sender)) shop((Player)sender); }
            case "ah" -> {
                if (!player(sender)) break;
                Player p = (Player)sender;
                if (args.length >= 2 && args[0].equalsIgnoreCase("sell")) listItem(p, args[1]);
                else auctionMenu(p);
            }
            case "tpa" -> {
                if (!player(sender)) break;
                if (args.length != 1) { msg(sender, "Usage: /tpa <player>"); break; }
                Player from = (Player)sender, to = Bukkit.getPlayerExact(args[0]);
                if (to == null || to.equals(from)) { msg(sender, "Player unavailable."); break; }
                requests.put(to.getUniqueId(), from.getUniqueId());
                BukkitTask old = requestTasks.remove(to.getUniqueId()); if (old != null) old.cancel();
                requestTasks.put(to.getUniqueId(), Bukkit.getScheduler().runTaskLater(this, () -> {
                    requests.remove(to.getUniqueId(), from.getUniqueId()); requestTasks.remove(to.getUniqueId());
                    if (from.isOnline()) msg(from, "Teleport request expired.");
                }, 1200L));
                msg(from, "Request sent to " + to.getName() + "."); msg(to, from.getName() + " wants to teleport to you. Use /tpaccept or /tpdeny.");
            }
            case "tpaccept", "tpdeny" -> {
                if (!player(sender)) break;
                Player to = (Player)sender; UUID id = requests.remove(to.getUniqueId());
                BukkitTask task = requestTasks.remove(to.getUniqueId()); if (task != null) task.cancel();
                Player from = id == null ? null : Bukkit.getPlayer(id);
                if (from == null) msg(to, "No pending request.");
                else if (cmd.equals("tpaccept")) { from.teleport(to.getLocation()); msg(from, to.getName() + " accepted."); msg(to, "Request accepted."); }
                else { msg(to, "Request denied."); msg(from, to.getName() + " denied your request."); }
            }
            default -> { return false; }
        }
        return true;
    }

    private String homeName(String[] args) {
        if (args.length == 0) return "home";
        String n = args[0].toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
        return n.isBlank() ? "home" : n.substring(0, Math.min(24, n.length()));
    }
    private int homeLimit(Player p) {
        if (p.hasPermission("mystery.homes.90")) return 90;
        if (p.hasPermission("mystery.homes.27")) return 27;
        if (p.hasPermission("mystery.homes.9")) return 9;
        return getConfig().getInt("homes.default-limit", 3);
    }

    private void rtp(Player p, World w) {
        if (getConfig().getBoolean("rtp.require-survival", true) && p.getGameMode() == GameMode.CREATIVE) { msg(p, "RTP is disabled in creative mode."); return; }
        Location center = w.getWorldBorder().getCenter();
        int radius = Math.max(100, getConfig().getInt("rtp.radius", 5000));
        radius = (int)Math.min(radius, Math.max(100, w.getWorldBorder().getSize() / 2 - 32));
        for (int i = 0; i < 40; i++) {
            int x = (int)(center.getX() + (random.nextDouble() * 2 - 1) * radius);
            int z = (int)(center.getZ() + (random.nextDouble() * 2 - 1) * radius);
            int y = w.getHighestBlockYAt(x, z);
            Material floor = w.getBlockAt(x, y, z).getType();
            if (!floor.isSolid() || floor == Material.MAGMA_BLOCK || floor == Material.LAVA ||
                    !w.getBlockAt(x, y + 1, z).isEmpty() || !w.getBlockAt(x, y + 2, z).isEmpty()) continue;
            p.teleport(new Location(w, x + .5, y + 1, z + .5)); msg(p, "Randomly teleported."); return;
        }
        msg(p, "No safe location found. Try again.");
    }

    private void sell(Player p) {
        ConfigurationSection prices = getConfig().getConfigurationSection("sell-prices");
        if (prices == null) { msg(p, "No sell prices configured."); return; }
        double total = 0; int count = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack item = p.getInventory().getItem(i);
            if (item == null || item.getType().isAir() || item.hasItemMeta()) continue;
            double unit = prices.getDouble(item.getType().name(), 0);
            if (unit <= 0) continue;
            total += unit * item.getAmount(); count += item.getAmount(); p.getInventory().setItem(i, null);
        }
        if (count == 0) msg(p, "No sellable items found.");
        else { setBalance(p.getUniqueId(), balance(p.getUniqueId()) + total); msg(p, "Sold " + count + " items for " + cash(total) + "."); }
    }

    private void listItem(Player p, String rawPrice) {
        double price = amount(rawPrice);
        if (price <= 0 || price > getConfig().getDouble("auction.max-price", 1_000_000_000)) { msg(p, "Usage: /ah sell <valid-price>"); return; }
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) { msg(p, "Hold an item in your main hand."); return; }
        String id = UUID.randomUUID().toString(), path = "listings." + id;
        auctions.set(path + ".seller", p.getUniqueId().toString());
        auctions.set(path + ".seller-name", p.getName());
        auctions.set(path + ".price", price);
        auctions.set(path + ".item", hand.clone());
        p.getInventory().setItemInMainHand(null);
        saveAuctions(); msg(p, "Listed item for " + cash(price) + ".");
    }

    private void mainMenu(Player p) {
        MenuHolder h = new MenuHolder("main");
        Inventory inv = Bukkit.createInventory(h, 27, Component.text("SMP Menu")); h.inv = inv;
        inv.setItem(10, icon(Material.EMERALD, "Balance", "View your money"));
        inv.setItem(11, icon(Material.CHEST, "Shop", "Buy items"));
        inv.setItem(12, icon(Material.GOLD_INGOT, "Sell", "Sell eligible inventory items"));
        inv.setItem(13, icon(Material.PLAYER_HEAD, "Auction House", "Player listings"));
        inv.setItem(14, icon(Material.ENDER_PEARL, "Random Teleport", "Explore"));
        inv.setItem(15, icon(Material.WHITE_BED, "Homes", "Manage homes with commands"));
        inv.setItem(16, icon(Material.COMPASS, "Spawn", "Return to spawn"));
        p.openInventory(inv);
    }

    private void shop(Player p) {
        MenuHolder h = new MenuHolder("shop");
        Inventory inv = Bukkit.createInventory(h, 54, Component.text("Server Shop")); h.inv = inv;
        ConfigurationSection items = getConfig().getConfigurationSection("shop.items");
        if (items != null) {
            int slot = 0;
            for (String key : items.getKeys(false)) {
                if (slot >= 45) break;
                Material m = Material.matchMaterial(key); if (m == null || m.isAir()) continue;
                inv.setItem(slot++, icon(m, title(m), "Price: " + cash(items.getDouble(key)), "Click to buy one"));
            }
        }
        inv.setItem(49, icon(Material.ARROW, "Back", "Main menu")); p.openInventory(inv);
    }

    private void auctionMenu(Player p) {
        MenuHolder h = new MenuHolder("auction");
        Inventory inv = Bukkit.createInventory(h, 54, Component.text("Auction House")); h.inv = inv;
        ConfigurationSection listings = auctions.getConfigurationSection("listings");
        if (listings != null) {
            int slot = 0;
            for (String id : listings.getKeys(false)) {
                if (slot >= 45) break;
                String path = "listings." + id; ItemStack stack = auctions.getItemStack(path + ".item");
                if (stack == null || stack.getType().isAir()) continue;
                ItemStack display = stack.clone(); ItemMeta meta = display.getItemMeta();
                meta.lore(List.of(Component.text("Seller: " + auctions.getString(path + ".seller-name", "Unknown")),
                        Component.text("Price: " + cash(auctions.getDouble(path + ".price"))), Component.text("Click to buy")));
                display.setItemMeta(meta); inv.setItem(slot, display); h.listingIds.put(slot, id); slot++;
            }
        }
        inv.setItem(49, icon(Material.ARROW, "Back", "Main menu")); p.openInventory(inv);
    }

    private ItemStack icon(Material m, String name, String... lore) {
        ItemStack item = new ItemStack(m); ItemMeta meta = item.getItemMeta(); meta.displayName(Component.text(name));
        if (lore.length > 0) meta.lore(Arrays.stream(lore).map(Component::text).toList());
        item.setItemMeta(meta); return item;
    }
    private String title(Material m) {
        StringJoiner out = new StringJoiner(" ");
        for (String s : m.name().toLowerCase(Locale.ROOT).split("_")) out.add(s.substring(0,1).toUpperCase(Locale.ROOT) + s.substring(1));
        return out.toString();
    }

    private void buyShop(Player p, Material m) {
        ConfigurationSection items = getConfig().getConfigurationSection("shop.items");
        if (items == null || !items.contains(m.name())) return;
        double price = items.getDouble(m.name());
        if (price <= 0 || balance(p.getUniqueId()) < price) { msg(p, "Insufficient funds."); return; }
        if (p.getInventory().firstEmpty() < 0) { msg(p, "Inventory full."); return; }
        setBalance(p.getUniqueId(), balance(p.getUniqueId()) - price);
        p.getInventory().addItem(new ItemStack(m)); msg(p, "Purchased " + title(m) + " for " + cash(price) + ".");
    }

    private void buyListing(Player buyer, String id) {
        String path = "listings." + id;
        if (!auctions.contains(path)) { msg(buyer, "Listing unavailable."); auctionMenu(buyer); return; }
        UUID seller;
        try { seller = UUID.fromString(auctions.getString(path + ".seller", "")); }
        catch (Exception e) { msg(buyer, "Invalid listing."); return; }
        if (seller.equals(buyer.getUniqueId())) { msg(buyer, "You cannot buy your own listing."); return; }
        double price = auctions.getDouble(path + ".price"); ItemStack stack = auctions.getItemStack(path + ".item");
        if (stack == null || stack.getType().isAir() || price <= 0) { msg(buyer, "Invalid listing."); return; }
        if (balance(buyer.getUniqueId()) < price) { msg(buyer, "Insufficient funds."); return; }
        if (buyer.getInventory().firstEmpty() < 0) { msg(buyer, "Inventory full."); return; }
        // A listing is removed and saved before any transfer, preventing concurrent double-purchases.
        auctions.set(path, null); saveAuctions();
        setBalance(buyer.getUniqueId(), balance(buyer.getUniqueId()) - price);
        setBalance(seller, balance(seller) + price);
        buyer.getInventory().addItem(stack);
        msg(buyer, "Purchase completed for " + cash(price) + ".");
        Player onlineSeller = Bukkit.getPlayer(seller); if (onlineSeller != null) msg(onlineSeller, "Your auction sold for " + cash(price) + ".");
    }

    @EventHandler public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder(false) instanceof MenuHolder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || e.getClickedInventory() != e.getView().getTopInventory()) return;
        int slot = e.getRawSlot();
        switch (h.type) {
            case "main" -> {
                switch (slot) {
                    case 10 -> msg(p, "Balance: " + cash(balance(p.getUniqueId())));
                    case 11 -> shop(p);
                    case 12 -> sell(p);
                    case 13 -> auctionMenu(p);
                    case 14 -> { World w = Bukkit.getWorld(getConfig().getString("rtp.default-world", "world")); if (w == null) msg(p, "RTP world unavailable."); else rtp(p, w); }
                    case 15 -> msg(p, "Use /sethome, /home, /delhome, and /homes.");
                    case 16 -> { Location l = getConfig().getLocation("spawn"); if (l == null || l.getWorld() == null) msg(p, "Spawn not set."); else p.teleport(l); }
                }
            }
            case "shop" -> {
                if (slot == 49) { mainMenu(p); return; }
                ItemStack item = e.getCurrentItem(); if (item != null && !item.getType().isAir()) buyShop(p, item.getType());
            }
            case "auction" -> {
                if (slot == 49) { mainMenu(p); return; }
                String id = h.listingIds.get(slot); if (id != null) buyListing(p, id);
            }
        }
    }
    @EventHandler public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder(false) instanceof MenuHolder) e.setCancelled(true);
    }

    private static final class MenuHolder implements InventoryHolder {
        final String type; final Map<Integer,String> listingIds = new HashMap<>(); Inventory inv;
        MenuHolder(String type) { this.type = type; }
        @Override public @NotNull Inventory getInventory() { return inv; }
    }
}
