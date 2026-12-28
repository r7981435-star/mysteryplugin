package dev.notdonut.mysteryplugin;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

public final class MysteryPlugin extends JavaPlugin implements Listener {
    private static final int MENU_SIZE = 54;

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("MysteryPlugin enabled.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("quickbuy")) {
            return false;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by a player.");
            return true;
        }

        openQuickBuy(player);
        return true;
    }

    private void openQuickBuy(Player player) {
        QuickBuyHolder holder = new QuickBuyHolder();
        Inventory menu = Bukkit.createInventory(holder, MENU_SIZE, Component.text("Quick Buy"));
        holder.setInventory(menu);

        // Visible quick-buy item row from the reference image.
        menu.setItem(0, createItem(Material.OAK_LEAVES, "Oak Leaves", 64));
        menu.setItem(1, createItem(Material.ENDER_PEARL, "Ender Pearls", 16));
        menu.setItem(2, createItem(Material.TOTEM_OF_UNDYING, "Totem of Undying", 1));

        // Bottom toolbar icons. Their actions are intentionally not guessed yet.
        menu.setItem(45, createItem(Material.HOPPER, " ", 1));
        menu.setItem(46, createItem(Material.ENDER_CHEST, " ", 1));
        menu.setItem(47, createItem(Material.ANVIL, " ", 1));
        menu.setItem(48, createItem(Material.OAK_SIGN, " ", 1));
        menu.setItem(49, createItem(Material.CHEST, " ", 1));
        menu.setItem(53, createItem(Material.BLAZE_ROD, " ", 1));

        player.openInventory(menu);
    }

    private ItemStack createItem(Material material, String name, int amount) {
        ItemStack stack = new ItemStack(material, amount);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(name));
            stack.setItemMeta(meta);
        }
        return stack;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof QuickBuyHolder)) {
            return;
        }

        // Keep menu contents fixed. Also prevent shift-clicking player items into it.
        if (event.getClickedInventory() == event.getView().getTopInventory()
                || event.isShiftClick()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof QuickBuyHolder)) {
            return;
        }

        if (event.getRawSlots().stream().anyMatch(slot -> slot < MENU_SIZE)) {
            event.setCancelled(true);
        }
    }

    private static final class QuickBuyHolder implements InventoryHolder {
        private Inventory inventory;

        private void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }
}
