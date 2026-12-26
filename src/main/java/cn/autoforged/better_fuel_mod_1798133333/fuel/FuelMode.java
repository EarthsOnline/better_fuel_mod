package cn.autoforged.better_fuel_mod_1798133333.fuel;

public enum FuelMode {
    VANILLA,
    MANUAL,
    AUTO;

    public FuelMode next() {
        FuelMode[] values = values();
        return values[(this.ordinal() + 1) % values.length];
    }

    public static FuelMode byOrdinal(int ordinal) {
        FuelMode[] values = values();
        if (ordinal < 0 || ordinal >= values.length) {
            return VANILLA;
        }
        return values[ordinal];
    }
}
