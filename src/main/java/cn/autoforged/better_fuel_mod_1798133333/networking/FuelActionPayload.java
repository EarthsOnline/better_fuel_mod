package cn.autoforged.better_fuel_mod_1798133333.networking;

import cn.autoforged.better_fuel_mod_1798133333.ExampleMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record FuelActionPayload(int containerId, int action) implements CustomPacketPayload {
    public static final int ACTION_CYCLE_MODE = 0;
    public static final int ACTION_PREV_RECIPE = 1;
    public static final int ACTION_NEXT_RECIPE = 2;
    public static final int ACTION_CONFIRM = 3;
    public static final int ACTION_CYCLE_CAPACITY = 4;
    public static final int ACTION_TAKE_RETURN = 5;
    public static final int ACTION_TOGGLE_FILTER = 6;
    public static final int ACTION_TAKE_ASH = 7;

    public static final CustomPacketPayload.Type<FuelActionPayload> TYPE = new CustomPacketPayload.Type<>(
        ResourceLocation.fromNamespaceAndPath(ExampleMod.MOD_ID, "fuel_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FuelActionPayload> CODEC = StreamCodec.of(
        (buf, payload) -> {
            buf.writeVarInt(payload.containerId());
            buf.writeVarInt(payload.action());
        },
        buf -> new FuelActionPayload(buf.readVarInt(), buf.readVarInt())
    );

    @Override
    public CustomPacketPayload.Type<FuelActionPayload> type() {
        return TYPE;
    }
}
