package cn.autoforged.better_fuel_mod_1798133333.mixin;

import cn.autoforged.better_fuel_mod_1798133333.fuel.FuelDataHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.FurnaceFuelSlot;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Slot.class)
public abstract class SlotMixin {
    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void betterfuel$mayPickup(Player player, CallbackInfoReturnable<Boolean> cir) {
        Slot self = (Slot) (Object) this;
        if (self instanceof FurnaceFuelSlot
            && self.container instanceof FuelDataHolder holder
            && holder.betterfuel$getData().isLocked()) {
            cir.setReturnValue(false);
        }
    }
}
