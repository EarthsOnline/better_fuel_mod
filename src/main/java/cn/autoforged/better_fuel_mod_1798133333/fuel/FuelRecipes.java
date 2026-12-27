package cn.autoforged.better_fuel_mod_1798133333.fuel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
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
            Map<Item, int[]> aggregated = new LinkedHashMap<>();
            for (Ingredient ingredient : ingredients) {
                if (ingredient.isEmpty()) {
                    continue;
                }
                Item bestItem = pickRepresentative(ingredient, fuelValues);
                if (bestItem == null) {
                    continue;
                }
                int bestHeat = fuelValues.getOrDefault(bestItem, 0);
                if (bestHeat > 0) {
                    heat += bestHeat;
                } else {
                    zeroHeat.add(new ItemStack(bestItem, 1));
                }
                int[] entry = aggregated.get(bestItem);
                if (entry == null) {
                    aggregated.put(bestItem, new int[]{bestHeat, 1});
                } else {
                    entry[1]++;
                }
            }
            if (heat >= 1) {
                List<FuelRecipeInfo.ComponentInfo> components = new ArrayList<>();
                for (Map.Entry<Item, int[]> entry : aggregated.entrySet()) {
                    components.add(new FuelRecipeInfo.ComponentInfo(entry.getKey(), entry.getValue()[0], entry.getValue()[1]));
                }
                List<ItemStack> grid = buildGrid(recipe, ingredients, fuelValues);
                result.add(new FuelRecipeInfo(holder.id(), heat, List.copyOf(zeroHeat), List.copyOf(components), grid));
            }
        }
        result.sort(Comparator.comparing(info -> info.id().toString()));
        return result;
    }

    private static Item pickRepresentative(Ingredient ingredient, Map<Item, Integer> fuelValues) {
        ItemStack[] items = ingredient.getItems();
        if (items.length == 0) {
            return null;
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
        return bestItem;
    }

    private static List<ItemStack> buildGrid(CraftingRecipe recipe, NonNullList<Ingredient> ingredients, Map<Item, Integer> fuelValues) {
        List<ItemStack> grid = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            grid.add(ItemStack.EMPTY);
        }
        if (recipe instanceof ShapedRecipe shaped) {
            int width = shaped.getWidth();
            int height = shaped.getHeight();
            int offsetX = (3 - width) / 2;
            int offsetY = (3 - height) / 2;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int index = y * width + x;
                    if (index >= ingredients.size()) {
                        continue;
                    }
                    Item rep = pickRepresentative(ingredients.get(index), fuelValues);
                    int gx = offsetX + x;
                    int gy = offsetY + y;
                    if (rep != null && gx >= 0 && gx < 3 && gy >= 0 && gy < 3) {
                        grid.set(gy * 3 + gx, new ItemStack(rep, 1));
                    }
                }
            }
        } else {
            int cell = 0;
            for (Ingredient ingredient : ingredients) {
                if (cell >= 9) {
                    break;
                }
                if (ingredient.isEmpty()) {
                    continue;
                }
                Item rep = pickRepresentative(ingredient, fuelValues);
                if (rep != null) {
                    grid.set(cell, new ItemStack(rep, 1));
                }
                cell++;
            }
        }
        return List.copyOf(grid);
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
