package cn.autoforged.better_fuel_mod_1798133333.fuel;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class FuelData {
    public static final int CAPACITY_TIER_27 = 0;
    public static final int CAPACITY_TIER_54 = 1;
    public static final int CAPACITY_TIER_UNLIMITED = 2;

    private FuelMode mode = FuelMode.VANILLA;
    private ResourceLocation selectedRecipeId;
    private boolean locked;
    private int capacityTier = CAPACITY_TIER_27;
    private static final int ASH_CAPACITY_SLOTS = 27;
    private boolean filterAsh;
    private final List<ItemStack> returnItems = new ArrayList<>();
    private final List<ItemStack> ashItems = new ArrayList<>();

    public long lastSwitchTick = -100L;

    public transient List<FuelRecipeInfo> tickCandidatesCache;
    public transient FuelRecipeInfo pendingBurnRecipe;
    public transient int tickFuelCount;
    public transient Item tickFuelItem;
    public transient boolean tickHadFuel;
    public transient int headFuelCount;
    public transient Item headFuelItem;
    public transient boolean headHadFuel;

    public FuelMode getMode() {
        return mode;
    }

    public void setMode(FuelMode mode) {
        this.mode = mode;
    }

    public ResourceLocation getSelectedRecipeId() {
        return selectedRecipeId;
    }

    public void setSelectedRecipeId(ResourceLocation selectedRecipeId) {
        this.selectedRecipeId = selectedRecipeId;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }

    public int getCapacityTier() {
        return capacityTier;
    }

    public void setCapacityTier(int capacityTier) {
        this.capacityTier = capacityTier;
    }

    public int getCapacitySlots() {
        return switch (capacityTier) {
            case CAPACITY_TIER_54 -> 54;
            case CAPACITY_TIER_UNLIMITED -> Integer.MAX_VALUE;
            default -> 27;
        };
    }

    public boolean isFilterAsh() {
        return filterAsh;
    }

    public void setFilterAsh(boolean filterAsh) {
        this.filterAsh = filterAsh;
    }

    public List<ItemStack> getReturnItems() {
        return returnItems;
    }

    public List<ItemStack> getAshItems() {
        return ashItems;
    }

    public int getAshItemCount() {
        int total = 0;
        for (ItemStack stack : ashItems) {
            total += stack.getCount();
        }
        return total;
    }

    public void addAshItem(ItemStack stack, ServerLevel level, BlockPos pos) {
        if (stack.isEmpty()) {
            return;
        }
        int maxStack = stack.getMaxStackSize();
        for (ItemStack existing : ashItems) {
            if (stack.isEmpty()) {
                return;
            }
            if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, stack)) {
                continue;
            }
            int room = existing.getMaxStackSize() - existing.getCount();
            if (room <= 0) {
                continue;
            }
            int move = Math.min(room, stack.getCount());
            existing.grow(move);
            stack.shrink(move);
        }
        while (!stack.isEmpty()) {
            int used = 0;
            for (ItemStack existing : ashItems) {
                if (!existing.isEmpty()) {
                    used++;
                }
            }
            if (used >= ASH_CAPACITY_SLOTS) {
                Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, stack);
                return;
            }
            int take = Math.min(maxStack, stack.getCount());
            ItemStack copy = stack.split(take);
            ashItems.add(copy);
        }
    }

    public boolean takeAllAsh(ServerPlayer player) {
        if (ashItems.isEmpty()) {
            return false;
        }
        for (ItemStack stack : ashItems) {
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack leftover = stack.copy();
            player.getInventory().add(leftover);
            if (!leftover.isEmpty()) {
                player.drop(leftover, false);
            }
        }
        ashItems.clear();
        return true;
    }

    public int getReturnItemCount() {
        int total = 0;
        for (ItemStack stack : returnItems) {
            total += stack.getCount();
        }
        return total;
    }

    public int getReturnSlotCount() {
        int slots = 0;
        for (ItemStack stack : returnItems) {
            if (!stack.isEmpty()) {
                slots++;
            }
        }
        return slots;
    }

    public void addReturnItem(ItemStack stack, ServerLevel level, BlockPos pos) {
        if (stack.isEmpty()) {
            return;
        }
        int maxStack = stack.getMaxStackSize();
        for (ItemStack existing : returnItems) {
            if (stack.isEmpty()) {
                return;
            }
            if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, stack)) {
                continue;
            }
            int room = existing.getMaxStackSize() - existing.getCount();
            if (room <= 0) {
                continue;
            }
            int move = Math.min(room, stack.getCount());
            existing.grow(move);
            stack.shrink(move);
        }
        int capacity = getCapacitySlots();
        while (!stack.isEmpty()) {
            if (getReturnSlotCount() >= capacity) {
                Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, stack);
                return;
            }
            int take = Math.min(maxStack, stack.getCount());
            ItemStack copy = stack.split(take);
            returnItems.add(copy);
        }
    }

    public boolean takeAllReturns(ServerPlayer player) {
        if (returnItems.isEmpty()) {
            return false;
        }
        for (ItemStack stack : returnItems) {
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack leftover = stack.copy();
            player.getInventory().add(leftover);
            if (!leftover.isEmpty()) {
                player.drop(leftover, false);
            }
        }
        returnItems.clear();
        return true;
    }

    public void save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putInt("Mode", mode.ordinal());
        if (selectedRecipeId != null) {
            tag.putString("SelectedRecipe", selectedRecipeId.toString());
        }
        tag.putBoolean("Locked", locked);
        tag.putInt("CapacityTier", capacityTier);
        tag.putBoolean("FilterAsh", filterAsh);
        ListTag list = new ListTag();
        for (ItemStack stack : returnItems) {
            if (!stack.isEmpty()) {
                list.add((CompoundTag) stack.saveOptional(provider));
            }
        }
        tag.put("ReturnItems", list);
        ListTag ashList = new ListTag();
        for (ItemStack stack : ashItems) {
            if (!stack.isEmpty()) {
                ashList.add((CompoundTag) stack.saveOptional(provider));
            }
        }
        tag.put("AshItems", ashList);
    }

    public void load(CompoundTag tag, HolderLookup.Provider provider) {
        mode = FuelMode.byOrdinal(tag.getInt("Mode"));
        selectedRecipeId = tag.contains("SelectedRecipe") ? ResourceLocation.tryParse(tag.getString("SelectedRecipe")) : null;
        locked = tag.getBoolean("Locked");
        int tier = tag.getInt("CapacityTier");
        capacityTier = (tier < 0 || tier > CAPACITY_TIER_UNLIMITED) ? CAPACITY_TIER_27 : tier;
        filterAsh = tag.getBoolean("FilterAsh");
        returnItems.clear();
        ListTag list = tag.getList("ReturnItems", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ItemStack stack = ItemStack.parseOptional(provider, list.getCompound(i));
            if (!stack.isEmpty()) {
                returnItems.add(stack);
            }
        }
        ashItems.clear();
        ListTag ashList = tag.getList("AshItems", Tag.TAG_COMPOUND);
        for (int i = 0; i < ashList.size(); i++) {
            ItemStack stack = ItemStack.parseOptional(provider, ashList.getCompound(i));
            if (!stack.isEmpty()) {
                ashItems.add(stack);
            }
        }
    }
}
