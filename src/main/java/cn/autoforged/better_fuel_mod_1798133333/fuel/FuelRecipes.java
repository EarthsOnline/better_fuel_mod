package cn.autoforged.better_fuel_mod_1798133333.fuel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

public final class FuelRecipes {
    private FuelRecipes() {
    }

    public static List<FuelRecipeInfo> compute(Level level, ItemStack fuelStack) {
        List<FuelRecipeInfo> result = new ArrayList<>();
        if (level == null || fuelStack.isEmpty()) {
            return result;
        }
        Item fuelItem = fuelStack.getItem();
        var fuelValues = AbstractFurnaceBlockEntity.getFuel();
        List<RecipeHolder<CraftingRecipe>> holders = level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING);
        for (RecipeHolder<CraftingRecipe> holder : holders) {
            CraftingRecipe recipe = holder.value();
            ItemStack output = recipe.getResultItem(level.registryAccess());
            if (output.isEmpty() || output.getItem() != fuelItem) {
                continue;
            }
            NonNullList<Ingredient> ingredients = recipe.getIngredients();
            int heat = 0;
            List<ItemStack> zeroHeat = new ArrayList<>();
            for (Ingredient ingredient : ingredients) {
                if (ingredient.isEmpty()) {
                    continue;
                }
                ItemStack[] items = ingredient.getItems();
                if (items.length == 0) {
                    continue;
                }
                int bestHeat = -1;
                Item bestItem = null;
                for (ItemStack candidate : items) {
                    int value = fuelValues.getOrDefault(candidate.getItem(), 0);
                    if (bestItem == null || value > bestHeat) {
                        bestHeat = value;
                        bestItem = candidate.getItem();
                    }
                }
                if (bestItem == null) {
                    continue;
                }
                if (bestHeat > 0) {
                    heat += bestHeat;
                } else {
                    zeroHeat.add(new ItemStack(bestItem, 1));
                }
            }
            if (heat >= 1) {
                result.add(new FuelRecipeInfo(holder.id(), heat, List.copyOf(zeroHeat)));
            }
        }
        result.sort(Comparator.comparing(info -> info.id().toString()));
        return result;
    }

    public static FuelRecipeInfo findById(List<FuelRecipeInfo> recipes, net.minecraft.resources.ResourceLocation id) {
        if (id == null) {
            return null;
        }
        for (FuelRecipeInfo info : recipes) {
            if (info.id().equals(id)) {
                return info;
            }
        }
        return null;
    }

    public static int indexOf(List<FuelRecipeInfo> recipes, net.minecraft.resources.ResourceLocation id) {
        if (id == null) {
            return -1;
        }
        for (int i = 0; i < recipes.size(); i++) {
            if (recipes.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    public static FuelRecipeInfo pickBest(List<FuelRecipeInfo> recipes) {
        FuelRecipeInfo best = null;
        for (FuelRecipeInfo info : recipes) {
            if (best == null || info.heat() > best.heat()) {
                best = info;
            }
        }
        return best;
    }
}
