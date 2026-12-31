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

/**
 * 向容器界面物品提示（tooltip）追加本 mod 的燃料热值计算过程。
 *
 * <p>仅在熔炉类界面且鼠标悬停于燃料槽（槽位索引 1）时生效，将 S2C 同步的
 * 热值组分明细拼成额外一行，合并进原版物品名称 tooltip 中。</p>
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenTooltipMixin {
    @Shadow
    protected Slot hoveredSlot;

    /**
     * 在原版 {@code getTooltipFromContainerItem} 返回后追加燃料热值说明。
     *
     * <p>这里通过 {@code cir.setReturnValue} 写回合并后的提示行列表，
     * 因此注入点必须声明 {@code cancellable = true}（Mixin 不声明时可取消性为 false，
     * 调用 setReturnValue 会抛 CancellationException 导致客户端渲染崩溃）。</p>
     *
     * @param itemStack 当前悬停槽位中的物品堆
     * @param cir 原版方法的返回值回调，携带原版生成的提示行列表
     */
    @Inject(method = "getTooltipFromContainerItem", at = @At("RETURN"), cancellable = true)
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
