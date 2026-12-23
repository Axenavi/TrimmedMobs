package com.axena.trimmedmobs;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class TrimmedMobs extends JavaPlugin implements Listener {

    private static final int BSTATS_ID = 36211;

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private UpdateCheck updates;
    private double trimChance;
    private boolean matchingSet;
    private boolean includeSpawners;
    private List<TrimPattern> patterns;
    private List<TrimMaterial> materials;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        new Metrics(this, BSTATS_ID);
        updates = new UpdateCheck(this, "Axenavi/TrimmedMobs", "trimmedmobs.update");
        Bukkit.getPluginManager().registerEvents(updates, this);
        loadSettings();
        getCommand("trimmedmobs").setExecutor(new ReloadCommand(this, this::loadSettings));
        Bukkit.getPluginManager().registerEvents(this, this);
    }

    private void loadSettings() {
        trimChance = getConfig().getDouble("trim-chance", 0.3);
        matchingSet = getConfig().getBoolean("matching-set", true);
        includeSpawners = getConfig().getBoolean("include-spawners", true);

        // Read from the registries, so trims added by updates and datapacks work too.
        patterns = load(RegistryAccess.registryAccess().getRegistry(RegistryKey.TRIM_PATTERN), "excluded-patterns");
        materials = load(RegistryAccess.registryAccess().getRegistry(RegistryKey.TRIM_MATERIAL), "excluded-materials");
        if (patterns.isEmpty() || materials.isEmpty()) {
            getLogger().warning("Every trim pattern or material is excluded, so no mob will have trims.");
        }
        updates.setEnabled(getConfig().getBoolean("check-for-updates", true));
    }

    private <T extends Keyed> List<T> load(Registry<T> registry, String excludedPath) {
        Set<NamespacedKey> excluded = new HashSet<>();
        for (String name : getConfig().getStringList(excludedPath)) {
            NamespacedKey key = NamespacedKey.fromString(name.toLowerCase(Locale.ROOT));
            if (key == null || registry.get(key) == null) {
                getLogger().warning("Unknown name in " + excludedPath + ": " + name);
            } else {
                excluded.add(key);
            }
        }
        return registry.stream().filter(entry -> !excluded.contains(registry.getKey(entry))).toList();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (patterns.isEmpty() || materials.isEmpty()) return;

        SpawnReason reason = event.getSpawnReason();
        // Mobs made by commands and other plugins keep exactly the gear they were given.
        if (reason == SpawnReason.CUSTOM || reason == SpawnReason.COMMAND) return;
        if (!includeSpawners && (reason == SpawnReason.SPAWNER || reason == SpawnReason.TRIAL_SPAWNER)) return;

        EntityEquipment equipment = event.getEntity().getEquipment();
        if (equipment == null || ThreadLocalRandom.current().nextDouble() >= trimChance) return;

        ArmorTrim trim = randomTrim();
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack item = equipment.getItem(slot);
            if (!(item.getItemMeta() instanceof ArmorMeta meta) || meta.hasTrim()) continue;

            meta.setTrim(matchingSet ? trim : randomTrim());
            item.setItemMeta(meta);
            equipment.setItem(slot, item, true);
        }
    }

    private ArmorTrim randomTrim() {
        return new ArmorTrim(pick(materials), pick(patterns));
    }

    private static <T> T pick(List<T> list) {
        return list.get(ThreadLocalRandom.current().nextInt(list.size()));
    }
}
