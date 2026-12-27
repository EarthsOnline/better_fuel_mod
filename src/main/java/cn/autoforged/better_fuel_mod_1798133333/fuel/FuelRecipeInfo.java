package cn.autoforged.better_fuel_mod_1798133333.fuel;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public record FuelRecipeInfo(
    ResourceLocation id,
    int heat,
    List<ItemStack> zeroHeatItems,
    List<ComponentInfo> components,
    List<ItemStack> grid
) {
    public record ComponentInfo(Item item, int heat, int count) {
    }
}
