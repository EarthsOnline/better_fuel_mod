package cn.autoforged.better_fuel_mod_1798133333.networking;

import cn.autoforged.better_fuel_mod_1798133333.ExampleMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record FuelSyncPayload(
    int containerId,
    int mode,
    int recipeIndex,
    int recipeCount,
    int heat,
    boolean locked,
    int capacityTier,
    int returnItemCount,
    int returnSlotCount
) implements CustomPacketPayload {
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
        },
        buf -> new FuelSyncPayload(
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readBoolean(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt()
        )
    );

    @Override
    public CustomPacketPayload.Type<FuelSyncPayload> type() {
        return TYPE;
    }
}
