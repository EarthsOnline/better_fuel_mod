package cn.autoforged.better_fuel_mod_1798133333.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class ExampleModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(
			cn.autoforged.better_fuel_mod_1798133333.networking.FuelSyncPayload.TYPE,
			(payload, context) -> ClientFuelState.put(payload)
		);
	}
}
