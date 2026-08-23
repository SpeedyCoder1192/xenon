package com.sca.xenon.bench;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CrowdGear {

    private static final Logger LOG = LoggerFactory.getLogger("Xenon/Bench");

    private static boolean trimWarningLogged;

    private CrowdGear() {
    }

    public static void equip(LivingEntity entity, int index, RegistryAccess registries) {
        switch (index % 4) {
            case 0 -> {
                entity.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                entity.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                entity.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                entity.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            }
            case 1 -> {
                entity.setItemSlot(EquipmentSlot.HEAD, trimmed(new ItemStack(Items.DIAMOND_HELMET), registries));
                entity.setItemSlot(EquipmentSlot.CHEST, trimmed(new ItemStack(Items.DIAMOND_CHESTPLATE), registries));
            }
            case 2 -> entity.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
            default -> {
            }
        }

        if (index % 2 == 0) {
            entity.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
        } else if (index % 3 == 0) {
            entity.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TORCH));
        }
        if (index % 7 == 0) {
            entity.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        }
    }

    private static ItemStack trimmed(ItemStack stack, RegistryAccess registries) {
        try {
            HolderLookup.RegistryLookup<TrimMaterial> materials = registries.lookupOrThrow(Registries.TRIM_MATERIAL);
            HolderLookup.RegistryLookup<TrimPattern> patterns = registries.lookupOrThrow(Registries.TRIM_PATTERN);
            stack.set(DataComponents.TRIM, new ArmorTrim(
                    materials.getOrThrow(TrimMaterials.GOLD),
                    patterns.getOrThrow(TrimPatterns.SENTRY)));
        } catch (RuntimeException e) {
            if (!trimWarningLogged) {
                trimWarningLogged = true;
                LOG.warn("Could not apply an armor trim to synthetic gear ({}). Armor-trim LOD "
                        + "will not be exercised by this run.", e.toString());
            }
        }
        return stack;
    }
}
