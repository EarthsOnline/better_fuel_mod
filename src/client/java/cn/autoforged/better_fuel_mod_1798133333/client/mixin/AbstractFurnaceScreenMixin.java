package cn.autoforged.better_fuel_mod_1798133333.client.mixin;

import cn.autoforged.better_fuel_mod_1798133333.client.ClientFuelState;
import cn.autoforged.better_fuel_mod_1798133333.networking.FuelActionPayload;
import cn.autoforged.better_fuel_mod_1798133333.networking.FuelSyncPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractFurnaceScreen.class)
public abstract class AbstractFurnaceScreenMixin {
    private int betterfuel$leftPos() {
        return ((AbstractContainerScreenAccessor) (Object) this).betterfuel$getLeftPos();
    }

    private int betterfuel$topPos() {
        return ((AbstractContainerScreenAccessor) (Object) this).betterfuel$getTopPos();
    }

    private int betterfuel$imageHeight() {
        return ((AbstractContainerScreenAccessor) (Object) this).betterfuel$getImageHeight();
    }

    private Font betterfuel$font() {
        return net.minecraft.client.Minecraft.getInstance().font;
    }

    private AbstractContainerMenu betterfuel$menu() {
        return ((AbstractFurnaceScreen<?>) (Object) this).getMenu();
    }

    private int betterfuel$row1Y() {
        return this.betterfuel$topPos() + this.betterfuel$imageHeight() + 16;
    }

    private int betterfuel$row2Y() {
        return this.betterfuel$row1Y() + 20;
    }

    private void betterfuel$send(int action) {
        ClientPlayNetworking.send(new FuelActionPayload(this.betterfuel$menu().containerId, action));
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void betterfuel$render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        FuelSyncPayload state = ClientFuelState.get(this.betterfuel$menu().containerId);
        int x = this.betterfuel$leftPos();
        int y1 = this.betterfuel$row1Y();
        int y2 = this.betterfuel$row2Y();
        boolean locked = state != null && state.locked();
        int mode = state == null ? 0 : state.mode();
        boolean manual = mode == 1;
        boolean auto = mode == 2;

        String modeText = switch (mode) {
            case 1 -> "模式:手动";
            case 2 -> "模式:自动";
            default -> "模式:原版";
        };
        this.betterfuel$drawButton(guiGraphics, x, y1, 52, 16, modeText, state != null && !locked, mouseX, mouseY);

        boolean recipeNav = state != null && manual && !locked && state.recipeCount() > 0;
        this.betterfuel$drawButton(guiGraphics, x + 54, y1, 16, 16, "<", recipeNav, mouseX, mouseY);
        this.betterfuel$drawButton(guiGraphics, x + 72, y1, 16, 16, ">", recipeNav, mouseX, mouseY);

        boolean canConfirm = state != null && manual && !locked && state.recipeCount() > 0;
        String confirmText = locked ? "已锁定" : "确定";
        this.betterfuel$drawButton(guiGraphics, x + 90, y1, 38, 16, confirmText, canConfirm, mouseX, mouseY);

        String capText = switch (state == null ? 0 : state.capacityTier()) {
            case 1 -> "54格";
            case 2 -> "无上限";
            default -> "27格";
        };
        this.betterfuel$drawButton(guiGraphics, x + 130, y1, 46, 16, capText, state != null, mouseX, mouseY);

        boolean canTake = state != null && state.returnItemCount() > 0;
        this.betterfuel$drawButton(guiGraphics, x, y2, 24, 20, "", canTake, mouseX, mouseY);
        guiGraphics.renderItem(new ItemStack(Items.BUNDLE), x + 4, y2 + 2);

        String status;
        if (state == null) {
            status = "热值: --";
        } else if (mode == 0) {
            status = "热值: 原版规则";
        } else {
            String recipePart = state.recipeCount() > 0
                ? " 菜谱 " + (state.recipeIndex() + 1) + "/" + state.recipeCount()
                : " 无菜谱";
            status = "热值之和: " + state.heat() + recipePart;
        }
        if (state != null && state.returnItemCount() > 0) {
            status = status + " 返还:" + state.returnItemCount();
        }
        guiGraphics.drawString(this.betterfuel$font(), status, x, this.betterfuel$topPos() + this.betterfuel$imageHeight() + 4, 0xFFFFFF, false);
        if (state != null && state.returnSlotCount() > 0) {
            guiGraphics.drawString(this.betterfuel$font(), "收纳:" + state.returnSlotCount(), x + 28, y2 + 6, 0xFFFFAA, false);
        }
        guiGraphics.drawString(this.betterfuel$font(), this.betterfuel$modeHint(mode, locked), x + 130, y2 + 6, 0xAAAAAA, false);
    }

    private String betterfuel$modeHint(int mode, boolean locked) {
        if (locked) {
            return "燃料槽已锁定";
        }
        return switch (mode) {
            case 1 -> autoHintManual();
            case 2 -> "自动选最优菜谱";
            default -> "原版熔炼";
        };
    }

    private String autoHintManual() {
        return "手动选择菜谱";
    }

    private void betterfuel$drawButton(GuiGraphics guiGraphics, int x, int y, int w, int h, String text, boolean enabled, int mouseX, int mouseY) {
        boolean hover = enabled && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        int border = enabled ? (hover ? 0xFFFFFFFF : 0xFFA0A0A0) : 0xFF555555;
        int fill = enabled ? (hover ? 0xFF6A6A6A : 0xFF4A4A4A) : 0xFF2A2A2A;
        guiGraphics.fill(x, y, x + w, y + h, fill);
        guiGraphics.fill(x, y, x + w, y + 1, border);
        guiGraphics.fill(x, y + h - 1, x + w, y + h, border);
        guiGraphics.fill(x, y, x + 1, y + h, border);
        guiGraphics.fill(x + w - 1, y, x + w, y + h, border);
        if (!text.isEmpty()) {
            int color = enabled ? 0xFFFFFF : 0x888888;
            int tx = x + (w - this.betterfuel$font().width(text)) / 2;
            int ty = y + (h - 8) / 2;
            guiGraphics.drawString(this.betterfuel$font(), text, tx, ty, color, false);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void betterfuel$mouseClicked(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (button != 0) {
            return;
        }
        FuelSyncPayload state = ClientFuelState.get(this.betterfuel$menu().containerId);
        if (state == null) {
            return;
        }
        int x = this.betterfuel$leftPos();
        int y1 = this.betterfuel$row1Y();
        int y2 = this.betterfuel$row2Y();
        boolean locked = state.locked();
        boolean manual = state.mode() == 1;

        if (this.betterfuel$inside(mouseX, mouseY, x, y1, 52, 16)) {
            if (!locked) {
                this.betterfuel$send(FuelActionPayload.ACTION_CYCLE_MODE);
            }
            cir.setReturnValue(true);
            return;
        }
        if (this.betterfuel$inside(mouseX, mouseY, x + 54, y1, 16, 16)) {
            if (manual && !locked && state.recipeCount() > 0) {
                this.betterfuel$send(FuelActionPayload.ACTION_PREV_RECIPE);
            }
            cir.setReturnValue(true);
            return;
        }
        if (this.betterfuel$inside(mouseX, mouseY, x + 72, y1, 16, 16)) {
            if (manual && !locked && state.recipeCount() > 0) {
                this.betterfuel$send(FuelActionPayload.ACTION_NEXT_RECIPE);
            }
            cir.setReturnValue(true);
            return;
        }
        if (this.betterfuel$inside(mouseX, mouseY, x + 90, y1, 38, 16)) {
            if (manual && !locked && state.recipeCount() > 0) {
                this.betterfuel$send(FuelActionPayload.ACTION_CONFIRM);
            }
            cir.setReturnValue(true);
            return;
        }
        if (this.betterfuel$inside(mouseX, mouseY, x + 130, y1, 46, 16)) {
            this.betterfuel$send(FuelActionPayload.ACTION_CYCLE_CAPACITY);
            cir.setReturnValue(true);
            return;
        }
        if (this.betterfuel$inside(mouseX, mouseY, x, y2, 24, 20)) {
            if (state.returnItemCount() > 0) {
                this.betterfuel$send(FuelActionPayload.ACTION_TAKE_RETURN);
            }
            cir.setReturnValue(true);
        }
    }

    private boolean betterfuel$inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
