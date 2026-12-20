package net.ebe;

import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.slot.SlotEntryReference;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.UUID;

public class CollarChecker {
    public static boolean hasCollarEquipped(LivingEntity entity) {
        AccessoriesCapability capability = AccessoriesCapability.get(entity);
        if (capability == null) return false;

        for (SlotEntryReference entry : capability.getAllEquipped()) {
            ItemStack stack = entry.stack();
            if (EternallyBoundItems.isAnyCollar(stack)) {
                return true;
            }
        }
        return false;
    }
    private static final Identifier OWNER_COMPONENT_ID =
            Identifier.of("eternally-bound", "owner");
    public static UUID getCollarOwner(PlayerEntity player) {

        ItemStack collarStack = getWornCollar(player);
        if (collarStack == null) return null;


        var componentType = (net.minecraft.component.ComponentType<UUID>) Registries.DATA_COMPONENT_TYPE.get(OWNER_COMPONENT_ID);
        if (componentType == null) return null;


        return collarStack.get(componentType);
    }
    private static ItemStack getWornCollar(PlayerEntity player) {
        var capability = io.wispforest.accessories.api.AccessoriesCapability.get(player);
        if (capability == null) return null;

        for (io.wispforest.accessories.api.slot.SlotEntryReference entry : capability.getAllEquipped()) {
            ItemStack stack = entry.stack();
            if (EternallyBoundItems.isAnyCollar(stack)) {
                return stack;
            }
        }
        return null;
    }
}