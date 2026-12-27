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
    List<ItemStack> grid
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
                List.copyOf(grid)
            );
        }
    );

    @Override
    public CustomPacketPayload.Type<FuelSyncPayload> type() {
        return TYPE;
    }
}
