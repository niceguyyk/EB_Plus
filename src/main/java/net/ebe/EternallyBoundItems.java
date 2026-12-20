package net.ebe;

import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public class EternallyBoundItems {
    public static final Identifier COLLAR_ID = Identifier.of("eternally-bound", "collar");
    public static final Identifier JINGLING_COLLAR_ID = Identifier.of("eternally-bound", "jingling_collar");

    public static boolean isAnyCollar(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Identifier id = Registries.ITEM.getId(stack.getItem());
        return id.equals(COLLAR_ID) || id.equals(JINGLING_COLLAR_ID);
    }
}