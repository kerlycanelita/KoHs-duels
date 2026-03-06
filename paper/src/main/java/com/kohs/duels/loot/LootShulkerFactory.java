package com.kohs.duels.loot;

import com.kohs.duels.DuelsKoHsPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.block.ShulkerBox;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;

import java.util.ArrayList;
import java.util.List;

public class LootShulkerFactory {

    private static final int SHULKER_SLOTS = 27;

    /**
     * Crea shulker boxes con el loot del perdedor
     */
    public static List<ItemStack> createLootShulkers(
            DuelsKoHsPlugin plugin,
            ItemStack[] inventory,
            ItemStack[] armor,
            ItemStack[] offhand,
            String loserName) {

        List<ItemStack> allItems = new ArrayList<>();

        // Agregar todos los items que no son nulos o air
        if (inventory != null) {
            for (ItemStack item : inventory) {
                if (item != null && item.getType() != Material.AIR) {
                    allItems.add(item.clone());
                }
            }
        }

        if (armor != null) {
            for (ItemStack item : armor) {
                if (item != null && item.getType() != Material.AIR) {
                    allItems.add(item.clone());
                }
            }
        }

        if (offhand != null) {
            for (ItemStack item : offhand) {
                if (item != null && item.getType() != Material.AIR) {
                    allItems.add(item.clone());
                }
            }
        }

        if (allItems.isEmpty()) {
            return new ArrayList<>();
        }

        List<ItemStack> shulkers = new ArrayList<>();
        Material shulkerMaterial = plugin.getConfigManager().getShulkerMaterial();
        boolean dropMultiple = plugin.getConfigManager().isDropMultipleShulkers();

        int totalShulkers = (int) Math.ceil((double) allItems.size() / SHULKER_SLOTS);

        // Si no se permiten múltiples shulkers, solo usar 1
        if (!dropMultiple) {
            totalShulkers = 1;
        }

        int itemIndex = 0;

        for (int shulkerNum = 0; shulkerNum < totalShulkers && itemIndex < allItems.size(); shulkerNum++) {
            ItemStack shulkerItem = new ItemStack(shulkerMaterial);
            BlockStateMeta meta = (BlockStateMeta) shulkerItem.getItemMeta();

            if (meta != null) {
                ShulkerBox shulkerBox = (ShulkerBox) meta.getBlockState();

                // Llenar el shulker
                for (int slot = 0; slot < SHULKER_SLOTS && itemIndex < allItems.size(); slot++) {
                    shulkerBox.getInventory().setItem(slot, allItems.get(itemIndex));
                    itemIndex++;
                }

                meta.setBlockState(shulkerBox);

                // Nombre del shulker usando Adventure API
                Component displayName;
                if (totalShulkers > 1) {
                    displayName = Component.text("KoHs Duel Loot - ", NamedTextColor.GOLD)
                            .append(Component.text(loserName, NamedTextColor.YELLOW))
                            .append(Component.text(" (" + (shulkerNum + 1) + "/" + totalShulkers + ")",
                                    NamedTextColor.GRAY))
                            .decoration(TextDecoration.ITALIC, false);
                } else {
                    displayName = Component.text("KoHs Duel Loot - ", NamedTextColor.GOLD)
                            .append(Component.text(loserName, NamedTextColor.YELLOW))
                            .decoration(TextDecoration.ITALIC, false);
                }
                meta.displayName(displayName);

                // Lore usando Adventure API
                List<Component> lore = new ArrayList<>();
                lore.add(Component.text("Loot del duelo KoHs", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC,
                        false));
                lore.add(Component.text("Perdedor: ", NamedTextColor.GRAY)
                        .append(Component.text(loserName, NamedTextColor.RED))
                        .decoration(TextDecoration.ITALIC, false));
                meta.lore(lore);

                shulkerItem.setItemMeta(meta);
                shulkers.add(shulkerItem);
            }
        }

        return shulkers;
    }
}
