package cn.autoforged.better_fuel_mod_1798133333.mixin;

import cn.autoforged.better_fuel_mod_1798133333.fuel.FuelData;
import cn.autoforged.better_fuel_mod_1798133333.fuel.FuelDataHolder;
import cn.autoforged.better_fuel_mod_1798133333.fuel.FuelMenuAccess;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.FurnaceFuelSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FurnaceFuelSlot.class)
public abstract class FurnaceFuelSlotMixin {
    @Shadow
    private AbstractFurnaceMenu menu;

    @Unique
    private FuelData betterfuel$getData() {
        if (this.menu instanceof FuelMenuAccess access
            && access.betterfuel$getContainer() instanceof FuelDataHolder holder) {
            return holder.betterfuel$getData();
        }
        return null;
    }

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void betterfuel$mayPlace(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        FuelData data = this.betterfuel$getData();
        if (data != null && data.isLocked()) {
            cir.setReturnValue(false);
        }
    }
}
