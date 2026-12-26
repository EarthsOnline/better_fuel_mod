package cn.autoforged.better_fuel_mod_1798133333.networking;

import cn.autoforged.better_fuel_mod_1798133333.fuel.FuelServerActions;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class ModPayloads {
    private ModPayloads() {
    }

    public static void registerPayloads() {
        PayloadTypeRegistry.playC2S().register(FuelActionPayload.TYPE, FuelActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(FuelSyncPayload.TYPE, FuelSyncPayload.CODEC);
    }

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(FuelActionPayload.TYPE, (payload, context) -> {
            FuelServerActions.handle(context.player(), payload.containerId(), payload.action());
        });
    }
}
