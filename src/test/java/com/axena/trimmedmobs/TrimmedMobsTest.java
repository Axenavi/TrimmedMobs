package com.axena.trimmedmobs;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Keyed;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockito.MockedStatic;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

class TrimmedMobsTest {

    private ServerMock server;
    private Map<EquipmentSlot, ItemStack> armor;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        armor = new EnumMap<>(EquipmentSlot.class);
        armor.put(EquipmentSlot.HEAD, new ItemStack(Material.IRON_HELMET));
        armor.put(EquipmentSlot.CHEST, new ItemStack(Material.IRON_CHESTPLATE));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void enable(String config) {
        withRegistries(() -> MockBukkit.loadWithConfig(TrimmedMobs.class,
                new ByteArrayInputStream(("check-for-updates: false\n" + config).getBytes(StandardCharsets.UTF_8))));
    }

    private void withRegistries(Runnable action) {
        RegistryAccess access = spy(RegistryAccess.registryAccess());
        addKeys(access, RegistryKey.TRIM_PATTERN);
        addKeys(access, RegistryKey.TRIM_MATERIAL);
        try (MockedStatic<RegistryAccess> registries = mockStatic(RegistryAccess.class)) {
            registries.when(RegistryAccess::registryAccess).thenReturn(access);
            action.run();
        }
    }

    /** The test server cannot look up the name of a registry entry by itself. */
    private static <T extends Keyed> void addKeys(RegistryAccess access, RegistryKey<T> key) {
        Registry<T> registry = spy(access.getRegistry(key));
        doAnswer(call -> call.<Keyed>getArgument(0).getKey()).when(registry).getKey(any());
        doReturn(registry).when(access).getRegistry(key);
    }

    private void spawn(SpawnReason reason) {
        EntityEquipment equipment = mock(EntityEquipment.class);
        when(equipment.getItem(any())).thenAnswer(call -> armor.getOrDefault(call.<EquipmentSlot>getArgument(0), ItemStack.empty()).clone());
        doAnswer(call -> armor.put(call.getArgument(0), call.getArgument(1))).when(equipment).setItem(any(), any(), anyBoolean());

        Zombie zombie = mock(Zombie.class);
        when(zombie.getEquipment()).thenReturn(equipment);
        when(zombie.getLocation()).thenReturn(new Location(null, 0, 0, 0));
        server.getPluginManager().callEvent(new CreatureSpawnEvent(zombie, reason));
    }

    private ArmorTrim trim(EquipmentSlot slot) {
        return ((ArmorMeta) armor.get(slot).getItemMeta()).getTrim();
    }

    @Test
    void trimsWholeSetsTheSameWay() {
        enable("trim-chance: 1.0");
        spawn(SpawnReason.NATURAL);
        assertNotNull(trim(EquipmentSlot.HEAD));
        assertEquals(trim(EquipmentSlot.HEAD), trim(EquipmentSlot.CHEST));
    }

    @Test
    void givesNoExtraArmor() {
        enable("trim-chance: 1.0");
        spawn(SpawnReason.NATURAL);
        assertEquals(2, armor.size());
    }

    @Test
    void neverTrimsAtZeroChance() {
        enable("trim-chance: 0.0");
        spawn(SpawnReason.NATURAL);
        assertNull(trim(EquipmentSlot.HEAD));
    }

    @Test
    void leavesMobsFromCommandsAndPluginsAlone() {
        enable("trim-chance: 1.0");
        spawn(SpawnReason.COMMAND);
        spawn(SpawnReason.CUSTOM);
        assertNull(trim(EquipmentSlot.HEAD));
    }

    @Test
    void neverUsesExcludedMaterials() {
        enable("trim-chance: 1.0\nmatching-set: false\nexcluded-materials: [netherite, redstone, copper, gold, emerald, diamond, lapis, amethyst, resin, iron]");
        for (int i = 0; i < 20; i++) spawn(SpawnReason.NATURAL);
        assertEquals(TrimMaterial.QUARTZ, trim(EquipmentSlot.HEAD).getMaterial());
        assertEquals(TrimMaterial.QUARTZ, trim(EquipmentSlot.CHEST).getMaterial());
    }

    @Test
    void canLeaveSpawnersAlone() {
        enable("trim-chance: 1.0\ninclude-spawners: false");
        spawn(SpawnReason.SPAWNER);
        spawn(SpawnReason.TRIAL_SPAWNER);
        assertNull(trim(EquipmentSlot.HEAD));
        spawn(SpawnReason.NATURAL);
        assertNotNull(trim(EquipmentSlot.HEAD));
    }

    private void reload(String config) throws IOException {
        var folder = server.getPluginManager().getPlugin("TrimmedMobs").getDataFolder().toPath();
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("config.yml"), "check-for-updates: false\n" + config);
        withRegistries(() -> server.dispatchCommand(server.getConsoleSender(), "trimmedmobs reload"));
    }

    @Test
    void reloadAppliesNewSettings() throws IOException {
        enable("trim-chance: 0.0");
        reload("trim-chance: 1.0");
        spawn(SpawnReason.NATURAL);
        assertNotNull(trim(EquipmentSlot.HEAD));
    }
}
