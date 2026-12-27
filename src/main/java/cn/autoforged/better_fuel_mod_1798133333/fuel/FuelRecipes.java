package cn.autoforged.better_fuel_mod_1798133333.fuel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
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

    private static final int MAX_VARIANTS_PER_RECIPE = 64;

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
            List<Integer> active = new ArrayList<>();
            List<List<Item>> options = new ArrayList<>();
            for (int i = 0; i < ingredients.size(); i++) {
                Ingredient ingredient = ingredients.get(i);
                if (ingredient.isEmpty()) {
                    continue;
                }
                List<Item> items = new ArrayList<>();
                for (ItemStack candidate : ingredient.getItems()) {
                    Item item = candidate.getItem();
                    if (!items.contains(item)) {
                        items.add(item);
                    }
                }
                if (!items.isEmpty()) {
                    active.add(i);
                    options.add(items);
                }
            }
            if (active.isEmpty()) {
                continue;
            }
            Item[] chosen = new Item[ingredients.size()];
            int[] variantCounter = new int[]{0};
            collectVariants(holder.id(), recipe, ingredients, active, options, 0, chosen, variantCounter, fuelValues, result);
        }
        result.sort(Comparator.comparing(info -> info.id().toString()));
        return result;
    }

    private static void collectVariants(
        ResourceLocation baseId,
        CraftingRecipe recipe,
        NonNullList<Ingredient> ingredients,
        List<Integer> active,
        List<List<Item>> options,
        int depth,
        Item[] chosen,
        int[] variantCounter,
        Map<Item, Integer> fuelValues,
        List<FuelRecipeInfo> result
    ) {
        if (variantCounter[0] >= MAX_VARIANTS_PER_RECIPE) {
            return;
        }
        if (depth == active.size()) {
            int variantIndex = variantCounter[0]++;
            FuelRecipeInfo info = buildVariant(baseId, variantIndex, recipe, ingredients, active, chosen, fuelValues);
            if (info != null) {
                result.add(info);
            }
            return;
        }
        int ingIndex = active.get(depth);
        for (Item item : options.get(depth)) {
            if (variantCounter[0] >= MAX_VARIANTS_PER_RECIPE) {
                break;
            }
            chosen[ingIndex] = item;
            collectVariants(baseId, recipe, ingredients, active, options, depth + 1, chosen, variantCounter, fuelValues, result);
        }
        chosen[ingIndex] = null;
    }

    private static FuelRecipeInfo buildVariant(
        ResourceLocation baseId,
        int variantIndex,
        CraftingRecipe recipe,
        NonNullList<Ingredient> ingredients,
        List<Integer> active,
        Item[] chosen,
        Map<Item, Integer> fuelValues
    ) {
        int heat = 0;
        List<ItemStack> zeroHeat = new ArrayList<>();
        Map<Item, int[]> aggregated = new LinkedHashMap<>();
        for (int index : active) {
            Item item = chosen[index];
            if (item == null) {
                continue;
            }
            int value = fuelValues.getOrDefault(item, 0);
            if (value > 0) {
                heat += value;
            } else {
                zeroHeat.add(new ItemStack(item, 1));
            }
            int[] entry = aggregated.get(item);
            if (entry == null) {
                aggregated.put(item, new int[]{value, 1});
            } else {
                entry[1]++;
            }
        }
        if (heat < 1) {
            return null;
        }
        List<FuelRecipeInfo.ComponentInfo> components = new ArrayList<>();
        for (Map.Entry<Item, int[]> entry : aggregated.entrySet()) {
            components.add(new FuelRecipeInfo.ComponentInfo(entry.getKey(), entry.getValue()[0], entry.getValue()[1]));
        }
        List<ItemStack> grid = buildGrid(recipe, ingredients, chosen);
        ResourceLocation variantId = variantIndex == 0
            ? baseId
            : ResourceLocation.fromNamespaceAndPath(baseId.getNamespace(), baseId.getPath() + "/v" + variantIndex);
        return new FuelRecipeInfo(variantId, heat, List.copyOf(zeroHeat), List.copyOf(components), grid);
    }

    private static List<ItemStack> buildGrid(CraftingRecipe recipe, NonNullList<Ingredient> ingredients, Item[] chosen) {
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
                    Item item = chosen[index];
                    int gx = offsetX + x;
                    int gy = offsetY + y;
                    if (item != null && gx >= 0 && gx < 3 && gy >= 0 && gy < 3) {
                        grid.set(gy * 3 + gx, new ItemStack(item, 1));
                    }
                }
            }
        } else {
            int cell = 0;
            for (int i = 0; i < ingredients.size(); i++) {
                if (cell >= 9) {
                    break;
                }
                if (ingredients.get(i).isEmpty()) {
                    continue;
                }
                Item item = chosen[i];
                if (item != null) {
                    grid.set(cell, new ItemStack(item, 1));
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

    public static boolean isAsh(Level level, ItemStack stack, FuelData data) {
        if (!data.isFilterAsh() || stack.isEmpty() || level == null) {
            return false;
        }
        int vanillaValue = AbstractFurnaceBlockEntity.getFuel().getOrDefault(stack.getItem(), 0);
        FuelMode mode = data.getMode();
        if (mode == FuelMode.VANILLA) {
            return vanillaValue <= 0;
        }
        List<FuelRecipeInfo> recipes = compute(level, stack);
        if (mode == FuelMode.AUTO) {
            if (!recipes.isEmpty()) {
                return pickBest(recipes).heat() <= 0;
            }
            return vanillaValue <= 0;
        }
        FuelRecipeInfo chosen = findById(recipes, data.getSelectedRecipeId());
        if (chosen == null && !recipes.isEmpty()) {
            chosen = recipes.get(0);
        }
        return chosen == null || chosen.heat() <= 0;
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
