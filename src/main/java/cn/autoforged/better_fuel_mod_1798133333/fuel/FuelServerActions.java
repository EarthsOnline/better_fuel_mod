package cn.autoforged.better_fuel_mod_1798133333.fuel;

import cn.autoforged.better_fuel_mod_1798133333.networking.FuelActionPayload;
import cn.autoforged.better_fuel_mod_1798133333.networking.FuelSyncPayload;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

public final class FuelServerActions {
    private FuelServerActions() {
    }

    public static FuelSyncPayload buildSync(int containerId, AbstractFurnaceBlockEntity be, FuelData data) {
        int mode = data.getMode().ordinal();
        int recipeIndex = -1;
        int recipeCount = 0;
        int heat = 0;
        FuelRecipeInfo chosen = null;
        if (be.getLevel() instanceof ServerLevel serverLevel) {
            List<FuelRecipeInfo> candidates = FuelRecipes.compute(serverLevel, be.getItem(1));
            recipeCount = candidates.size();
            if (!candidates.isEmpty()) {
                if (data.getMode() == FuelMode.AUTO) {
                    FuelRecipeInfo best = FuelRecipes.pickBest(candidates);
                    recipeIndex = candidates.indexOf(best);
                    heat = best.heat();
                    chosen = best;
                } else if (data.getMode() == FuelMode.MANUAL) {
                    int idx = FuelRecipes.indexOf(candidates, data.getSelectedRecipeId());
                    if (idx < 0) {
                        idx = 0;
                    }
                    recipeIndex = idx;
                    heat = candidates.get(idx).heat();
                    chosen = candidates.get(idx);
                }
            }
        }
        List<FuelSyncPayload.BreakdownEntry> breakdown = new java.util.ArrayList<>();
        List<net.minecraft.world.item.ItemStack> grid = new java.util.ArrayList<>();
        if (chosen != null) {
            for (FuelRecipeInfo.ComponentInfo component : chosen.components()) {
                breakdown.add(new FuelSyncPayload.BreakdownEntry(component.item(), component.heat(), component.count()));
            }
            grid.addAll(chosen.grid());
        }
        return new FuelSyncPayload(
            containerId,
            mode,
            recipeIndex,
            recipeCount,
            heat,
            data.isLocked(),
            data.getCapacityTier(),
            data.getReturnItemCount(),
            data.getReturnSlotCount(),
            List.copyOf(breakdown),
            List.copyOf(grid),
            data.isFilterAsh(),
            data.getAshItemCount(),
            List.copyOf(data.getReturnItems()),
            List.copyOf(data.getAshItems())
        );
    }

    public static void sendSync(ServerPlayer player, int containerId, AbstractFurnaceBlockEntity be, FuelData data) {
        ServerPlayNetworking.send(player, buildSync(containerId, be, data));
    }

    public static void syncOpenMenus(ServerLevel level, AbstractFurnaceBlockEntity be, FuelData data) {
        for (ServerPlayer player : level.players()) {
            AbstractContainerMenu menu = player.containerMenu;
            if (menu instanceof FuelMenuAccess access && access.betterfuel$getContainer() == be) {
                sendSync(player, menu.containerId, be, data);
            }
        }
    }

    public static void handle(ServerPlayer player, int containerId, int action) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu == null || menu.containerId != containerId) {
            return;
        }
        if (!(menu instanceof FuelMenuAccess access)) {
            return;
        }
        Container container = access.betterfuel$getContainer();
        if (!(container instanceof AbstractFurnaceBlockEntity be)) {
            return;
        }
        if (!(be instanceof FuelDataHolder holder)) {
            return;
        }
        if (!(be.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!menu.stillValid(player)) {
            return;
        }
        if (player.distanceToSqr(be.getBlockPos().getCenter()) > 64.0D * 64.0D) {
            return;
        }
        FuelData data = holder.betterfuel$getData();
        boolean changed = false;
        switch (action) {
            case FuelActionPayload.ACTION_CYCLE_MODE -> {
                if (!data.isLocked()) {
                    FuelMode next = data.getMode().next();
                    data.setMode(next);
                    if (next == FuelMode.MANUAL) {
                        List<FuelRecipeInfo> candidates = FuelRecipes.compute(level, be.getItem(1));
                        data.setSelectedRecipeId(candidates.isEmpty() ? null : candidates.get(0).id());
                        holder.betterfuel$setLitTime(0);
                    } else {
                        data.setSelectedRecipeId(null);
                    }
                    changed = true;
                }
            }
            case FuelActionPayload.ACTION_PREV_RECIPE -> changed = cycleRecipe(level, be, data, -1);
            case FuelActionPayload.ACTION_NEXT_RECIPE -> changed = cycleRecipe(level, be, data, 1);
            case FuelActionPayload.ACTION_CONFIRM -> {
                if (data.getMode() == FuelMode.MANUAL && !data.isLocked() && !be.getItem(1).isEmpty()) {
                    List<FuelRecipeInfo> candidates = FuelRecipes.compute(level, be.getItem(1));
                    if (!candidates.isEmpty()) {
                        FuelRecipeInfo selected = FuelRecipes.findById(candidates, data.getSelectedRecipeId());
                        if (selected == null) {
                            selected = candidates.get(0);
                            data.setSelectedRecipeId(selected.id());
                        }
                        data.setLocked(true);
                        changed = true;
                    }
                }
            }
            case FuelActionPayload.ACTION_CYCLE_CAPACITY -> {
                int tier = (data.getCapacityTier() + 1) % 3;
                data.setCapacityTier(tier);
                changed = true;
            }
            case FuelActionPayload.ACTION_TAKE_RETURN -> {
                if (data.takeAllReturns(player)) {
                    changed = true;
                }
            }
            case FuelActionPayload.ACTION_TOGGLE_FILTER -> {
                data.setFilterAsh(!data.isFilterAsh());
                changed = true;
            }
            case FuelActionPayload.ACTION_TAKE_ASH -> {
                if (data.takeAllAsh(player)) {
                    changed = true;
                }
            }
            default -> {
            }
        }
        if (changed) {
            data.tickCandidatesCache = null;
            be.setChanged();
            syncOpenMenus(level, be, data);
        }
    }

    private static boolean cycleRecipe(ServerLevel level, AbstractFurnaceBlockEntity be, FuelData data, int delta) {
        if (data.getMode() != FuelMode.MANUAL || data.isLocked()) {
            return false;
        }
        long now = level.getGameTime();
        if (data.lastSwitchTick >= 0L && now - data.lastSwitchTick < 4L) {
            return false;
        }
        List<FuelRecipeInfo> candidates = FuelRecipes.compute(level, be.getItem(1));
        if (candidates.isEmpty()) {
            return false;
        }
        int idx = FuelRecipes.indexOf(candidates, data.getSelectedRecipeId());
        if (idx < 0) {
            idx = 0;
        } else {
            idx = (idx + delta + candidates.size()) % candidates.size();
        }
        data.setSelectedRecipeId(candidates.get(idx).id());
        data.lastSwitchTick = now;
        return true;
    }

    public static ResourceLocation selectedIdFor(AbstractFurnaceBlockEntity be, FuelData data) {
        return data.getSelectedRecipeId();
    }
}
