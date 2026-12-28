package dev.notdonut.mysteryplugin;

import org.bukkit.plugin.java.JavaPlugin;

/**
 * Main entry point for MysteryPlugin.
 *
 * Features will be added as they are inferred from the supplied reference images.
 */
public final class MysteryPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        getLogger().info("MysteryPlugin enabled.");
    }

    @Override
    public void onDisable() {
        getLogger().info("MysteryPlugin disabled.");
    }
}
