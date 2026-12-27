package cn.autoforged.better_fuel_mod_1798133333.client.mixin;

import cn.autoforged.better_fuel_mod_1798133333.client.ClientFuelState;
import cn.autoforged.better_fuel_mod_1798133333.networking.FuelSyncPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenTooltipMixin {
    @Shadow
    protected Slot hoveredSlot;

    @Inject(method = "getTooltipFromContainerItem", at = @At("RETURN"))
    private void betterfuel$appendHeatTooltip(ItemStack itemStack, CallbackInfoReturnable<List<Component>> cir) {
        if (!((Object) this instanceof AbstractFurnaceScreen<?> screen)) {
            return;
        }
        if (this.hoveredSlot == null || this.hoveredSlot.index != 1) {
            return;
        }
        FuelSyncPayload state = ClientFuelState.get(screen.getMenu().containerId);
        if (state == null || state.breakdown().isEmpty()) {
            return;
        }
        StringBuilder builder = new StringBuilder("热值 = ");
        for (int i = 0; i < state.breakdown().size(); i++) {
            FuelSyncPayload.BreakdownEntry entry = state.breakdown().get(i);
            if (i > 0) {
                builder.append(" + ");
            }
            String componentName = new ItemStack(entry.item()).getHoverName().getString();
            builder.append(componentName)
                .append(" (")
                .append(entry.heat())
                .append(") * ")
                .append(entry.count());
        }
        List<Component> lines = new ArrayList<>(cir.getReturnValue());
        lines.add(Component.literal(builder.toString()));
        cir.setReturnValue(lines);
    }
}
