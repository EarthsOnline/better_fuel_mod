package cn.autoforged.better_fuel_mod_1798133333.networking;

import cn.autoforged.better_fuel_mod_1798133333.ExampleMod;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public record FuelSyncPayload(
    int containerId,
    int mode,
    int recipeIndex,
    int recipeCount,
    int heat,
    boolean locked,
    int capacityTier,
    int returnItemCount,
    int returnSlotCount,
    List<BreakdownEntry> breakdown,
    List<ItemStack> grid,
    boolean filterAsh,
    int ashItemCount,
    List<ItemStack> returnItems,
    List<ItemStack> ashItems
) implements CustomPacketPayload {
    public record BreakdownEntry(Item item, int heat, int count) {
    }

    public static final CustomPacketPayload.Type<FuelSyncPayload> TYPE = new CustomPacketPayload.Type<>(
        ResourceLocation.fromNamespaceAndPath(ExampleMod.MOD_ID, "fuel_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FuelSyncPayload> CODEC = StreamCodec.of(
        (buf, payload) -> {
            buf.writeVarInt(payload.containerId());
            buf.writeVarInt(payload.mode());
            buf.writeVarInt(payload.recipeIndex());
            buf.writeVarInt(payload.recipeCount());
            buf.writeVarInt(payload.heat());
            buf.writeBoolean(payload.locked());
            buf.writeVarInt(payload.capacityTier());
            buf.writeVarInt(payload.returnItemCount());
            buf.writeVarInt(payload.returnSlotCount());
            buf.writeVarInt(payload.breakdown().size());
            for (BreakdownEntry entry : payload.breakdown()) {
                buf.writeVarInt(Item.getId(entry.item()));
                buf.writeVarInt(entry.heat());
                buf.writeVarInt(entry.count());
            }
            buf.writeVarInt(payload.grid().size());
            for (ItemStack stack : payload.grid()) {
                if (stack.isEmpty()) {
                    buf.writeVarInt(0);
                    buf.writeVarInt(0);
                } else {
                    buf.writeVarInt(Item.getId(stack.getItem()));
                    buf.writeVarInt(stack.getCount());
                }
            }
            buf.writeBoolean(payload.filterAsh());
            buf.writeVarInt(payload.ashItemCount());
            writeStacks(buf, payload.returnItems());
            writeStacks(buf, payload.ashItems());
        },
        buf -> {
            int containerId = buf.readVarInt();
            int mode = buf.readVarInt();
            int recipeIndex = buf.readVarInt();
            int recipeCount = buf.readVarInt();
            int heat = buf.readVarInt();
            boolean locked = buf.readBoolean();
            int capacityTier = buf.readVarInt();
            int returnItemCount = buf.readVarInt();
            int returnSlotCount = buf.readVarInt();
            int breakdownSize = buf.readVarInt();
            List<BreakdownEntry> breakdown = new ArrayList<>(breakdownSize);
            for (int i = 0; i < breakdownSize; i++) {
                Item item = Item.byId(buf.readVarInt());
                int entryHeat = buf.readVarInt();
                int entryCount = buf.readVarInt();
                breakdown.add(new BreakdownEntry(item, entryHeat, entryCount));
            }
            int gridSize = buf.readVarInt();
            List<ItemStack> grid = new ArrayList<>(gridSize);
            for (int i = 0; i < gridSize; i++) {
                int itemId = buf.readVarInt();
                int count = buf.readVarInt();
                grid.add(count > 0 ? new ItemStack(Item.byId(itemId), count) : ItemStack.EMPTY);
            }
            boolean filterAsh = buf.readBoolean();
            int ashItemCount = buf.readVarInt();
            List<ItemStack> returnItems = readStacks(buf);
            List<ItemStack> ashItems = readStacks(buf);
            return new FuelSyncPayload(
                containerId,
                mode,
                recipeIndex,
                recipeCount,
                heat,
                locked,
                capacityTier,
                returnItemCount,
                returnSlotCount,
                List.copyOf(breakdown),
                List.copyOf(grid),
                filterAsh,
                ashItemCount,
                returnItems,
                ashItems
            );
        }
    );

    private static void writeStacks(RegistryFriendlyByteBuf buf, List<ItemStack> stacks) {
        buf.writeVarInt(stacks.size());
        for (ItemStack stack : stacks) {
            if (stack == null || stack.isEmpty()) {
                buf.writeVarInt(0);
                buf.writeVarInt(0);
            } else {
                buf.writeVarInt(Item.getId(stack.getItem()));
                buf.writeVarInt(stack.getCount());
            }
        }
    }

    private static List<ItemStack> readStacks(RegistryFriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<ItemStack> stacks = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            int itemId = buf.readVarInt();
            int count = buf.readVarInt();
            if (count > 0 && itemId > 0) {
                stacks.add(new ItemStack(Item.byId(itemId), count));
            }
        }
        return List.copyOf(stacks);
    }

    @Override
    public CustomPacketPayload.Type<FuelSyncPayload> type() {
        return TYPE;
    }
}
