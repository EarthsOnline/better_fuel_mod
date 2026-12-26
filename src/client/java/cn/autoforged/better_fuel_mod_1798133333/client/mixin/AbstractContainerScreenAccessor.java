package cn.autoforged.better_fuel_mod_1798133333.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int betterfuel$getLeftPos();

    @Accessor("topPos")
    int betterfuel$getTopPos();

    @Accessor("imageHeight")
    int betterfuel$getImageHeight();
}
