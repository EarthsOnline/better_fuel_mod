package cn.autoforged.better_fuel_mod_1798133333.client;

import cn.autoforged.better_fuel_mod_1798133333.networking.FuelSyncPayload;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientFuelState {
    private static final Map<Integer, FuelSyncPayload> STATES = new ConcurrentHashMap<>();

    private ClientFuelState() {
    }

    public static void put(FuelSyncPayload payload) {
        STATES.put(payload.containerId(), payload);
    }

    public static FuelSyncPayload get(int containerId) {
        return STATES.get(containerId);
    }

    public static void remove(int containerId) {
        STATES.remove(containerId);
    }
}
