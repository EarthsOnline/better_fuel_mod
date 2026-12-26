package cn.autoforged.better_fuel_mod_1798133333;

import cn.autoforged.better_fuel_mod_1798133333.networking.ModPayloads;
import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.ResourceLocation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ExampleMod implements ModInitializer {
	public static final String MOD_ID = "better_fuel_mod_1798133333";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModPayloads.registerPayloads();
		ModPayloads.registerServerReceivers();
		LOGGER.info("Better fuel mod initialized");
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
