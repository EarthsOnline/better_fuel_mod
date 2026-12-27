package cn.autoforged.better_fuel_mod_1798133333.client.mixin;

import cn.autoforged.better_fuel_mod_1798133333.client.ClientFuelState;
import cn.autoforged.better_fuel_mod_1798133333.networking.FuelActionPayload;
import cn.autoforged.better_fuel_mod_1798133333.networking.FuelSyncPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
    private static final int PANEL_WIDTH = 60;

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

    private int betterfuel$panelX() {
        return Math.max(2, this.betterfuel$leftPos() - PANEL_WIDTH - 4);
    }

    private int betterfuel$gridY() {
        return this.betterfuel$topPos() + 4;
    }

    private int betterfuel$modeY() {
        return this.betterfuel$gridY() + 58;
    }

    private int betterfuel$recipeY() {
        return this.betterfuel$modeY() + 18;
    }

    private int betterfuel$confirmY() {
        return this.betterfuel$recipeY() + 18;
    }

    private int betterfuel$capacityY() {
        return this.betterfuel$confirmY() + 18;
    }

    private int betterfuel$bundleY() {
        return this.betterfuel$capacityY() + 18;
    }

    private int betterfuel$filterY() {
        return this.betterfuel$bundleY() + 24;
    }

    private void betterfuel$send(int action) {
        ClientPlayNetworking.send(new FuelActionPayload(this.betterfuel$menu().containerId, action));
    }

    private void betterfuel$renderGrid(GuiGraphics guiGraphics, FuelSyncPayload state, int x, int y) {
        List<ItemStack> grid = state == null ? List.of() : state.grid();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int cx = x + col * 18;
                int cy = y + row * 18;
                guiGraphics.fill(cx, cy, cx + 18, cy + 18, 0xFF373737);
                guiGraphics.fill(cx, cy, cx + 18, cy + 1, 0xFF8B8B8B);
                guiGraphics.fill(cx, cy + 17, cx + 18, cy + 18, 0xFF8B8B8B);
                guiGraphics.fill(cx, cy, cx + 1, cy + 18, 0xFF8B8B8B);
                guiGraphics.fill(cx + 17, cy, cx + 18, cy + 18, 0xFF8B8B8B);
                int index = row * 3 + col;
                if (index < grid.size()) {
                    ItemStack stack = grid.get(index);
                    if (stack != null && !stack.isEmpty()) {
                        guiGraphics.renderItem(stack, cx + 1, cy + 1);
                    }
                }
            }
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void betterfuel$render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        FuelSyncPayload state = ClientFuelState.get(this.betterfuel$menu().containerId);
        int x = this.betterfuel$panelX();
        int gridY = this.betterfuel$gridY();
        int modeY = this.betterfuel$modeY();
        int recipeY = this.betterfuel$recipeY();
        int confirmY = this.betterfuel$confirmY();
        int capacityY = this.betterfuel$capacityY();
        int bundleY = this.betterfuel$bundleY();
        boolean locked = state != null && state.locked();
        int mode = state == null ? 0 : state.mode();
        boolean manual = mode == 1;

        this.betterfuel$renderGrid(guiGraphics, state, x + 1, gridY);

        String modeText = switch (mode) {
            case 1 -> "模式:手动";
            case 2 -> "模式:自动";
            default -> "模式:原版";
        };
        this.betterfuel$drawButton(guiGraphics, x, modeY, PANEL_WIDTH, 16, modeText, state != null && !locked, mouseX, mouseY);

        boolean recipeNav = state != null && manual && !locked && state.recipeCount() > 0;
        this.betterfuel$drawButton(guiGraphics, x, recipeY, 16, 16, "<", recipeNav, mouseX, mouseY);
        this.betterfuel$drawButton(guiGraphics, x + PANEL_WIDTH - 16, recipeY, 16, 16, ">", recipeNav, mouseX, mouseY);
        String recipeIndexText = state != null && state.recipeCount() > 0
            ? (state.recipeIndex() + 1) + "/" + state.recipeCount()
            : "-/-";
        guiGraphics.drawString(
            this.betterfuel$font(),
            recipeIndexText,
            x + 18 + (24 - this.betterfuel$font().width(recipeIndexText)) / 2,
            recipeY + 4,
            0xFFFFFF,
            false
        );

        boolean canConfirm = state != null && manual && !locked && state.recipeCount() > 0;
        String confirmText = locked ? "已锁定" : "确定";
        this.betterfuel$drawButton(guiGraphics, x, confirmY, PANEL_WIDTH, 16, confirmText, canConfirm, mouseX, mouseY);

        String capText = switch (state == null ? 0 : state.capacityTier()) {
            case 1 -> "容量:54格";
            case 2 -> "容量:无上限";
            default -> "容量:27格";
        };
        this.betterfuel$drawButton(guiGraphics, x, capacityY, PANEL_WIDTH, 16, capText, state != null, mouseX, mouseY);

        int halfWidth = (PANEL_WIDTH - 2) / 2;
        int shulkerX = x + halfWidth + 2;
        boolean canTake = state != null && state.returnItemCount() > 0;
        this.betterfuel$drawButton(guiGraphics, x, bundleY, halfWidth, 20, "", canTake, mouseX, mouseY);
        guiGraphics.renderItem(new ItemStack(Items.BUNDLE), x + 2, bundleY + 2);
        String bundleText = state != null && state.returnItemCount() > 0 ? String.valueOf(state.returnItemCount()) : "";
        if (!bundleText.isEmpty()) {
            guiGraphics.drawString(this.betterfuel$font(), bundleText, x + 17, bundleY + 6, 0xFFFFAA, false);
        }
        boolean canTakeAsh = state != null && state.ashItemCount() > 0;
        this.betterfuel$drawButton(guiGraphics, shulkerX, bundleY, halfWidth, 20, "", canTakeAsh, mouseX, mouseY);
        guiGraphics.renderItem(new ItemStack(Items.SHULKER_BOX), shulkerX + 2, bundleY + 2);
        String ashText = state != null && state.ashItemCount() > 0 ? String.valueOf(state.ashItemCount()) : "";
        if (!ashText.isEmpty()) {
            guiGraphics.drawString(this.betterfuel$font(), ashText, shulkerX + 17, bundleY + 6, 0xFFFFAA, false);
        }
        int filterY = this.betterfuel$filterY();
        String filterText = "过滤炉灰:" + (state != null && state.filterAsh() ? "开" : "关");
        this.betterfuel$drawButton(guiGraphics, x, filterY, PANEL_WIDTH, 16, filterText, state != null, mouseX, mouseY);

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
        if (state != null && state.returnSlotCount() > 0) {
            status = status + " 收纳:" + state.returnSlotCount();
        }
        guiGraphics.drawString(this.betterfuel$font(), status, this.betterfuel$leftPos(), this.betterfuel$topPos() + this.betterfuel$imageHeight() + 4, 0xFFFFFF, false);
        guiGraphics.drawString(this.betterfuel$font(), this.betterfuel$modeHint(mode, locked), this.betterfuel$leftPos(), this.betterfuel$topPos() + this.betterfuel$imageHeight() + 16, 0xAAAAAA, false);

        if (state != null) {
            if (this.betterfuel$inside(mouseX, mouseY, x, bundleY, halfWidth, 20)) {
                this.betterfuel$renderContentsPanel(guiGraphics, "收纳袋", state.returnItems(), mouseX, mouseY);
            } else if (this.betterfuel$inside(mouseX, mouseY, shulkerX, bundleY, halfWidth, 20)) {
                this.betterfuel$renderContentsPanel(guiGraphics, "潜影盒", state.ashItems(), mouseX, mouseY);
            }
        }
    }

    private void betterfuel$renderContentsPanel(GuiGraphics guiGraphics, String title, List<ItemStack> items, int mouseX, int mouseY) {
        List<ItemStack> contents = items == null ? List.of() : items;
        int cols = 5;
        int rows = Math.max(1, (contents.size() + cols - 1) / cols);
        int panelWidth = cols * 18 + 8;
        int panelHeight = 14 + rows * 18 + 4;
        int px = mouseX + 12;
        int py = mouseY - 12;
        if (px + panelWidth > guiGraphics.guiWidth()) {
            px = mouseX - panelWidth - 12;
        }
        if (px < 0) {
            px = 0;
        }
        if (py < 0) {
            py = 0;
        }
        if (py + panelHeight > guiGraphics.guiHeight()) {
            py = Math.max(0, guiGraphics.guiHeight() - panelHeight);
        }
        guiGraphics.fill(px, py, px + panelWidth, py + panelHeight, 0xF0100010);
        guiGraphics.fill(px, py, px + panelWidth, py + 1, 0xFF808080);
        guiGraphics.fill(px, py + panelHeight - 1, px + panelWidth, py + panelHeight, 0xFF808080);
        guiGraphics.fill(px, py, px + 1, py + panelHeight, 0xFF808080);
        guiGraphics.fill(px + panelWidth - 1, py, px + panelWidth, py + panelHeight, 0xFF808080);
        guiGraphics.drawString(this.betterfuel$font(), title, px + 4, py + 3, 0xFFFFFF, false);
        if (contents.isEmpty()) {
            guiGraphics.drawString(this.betterfuel$font(), "空", px + 4, py + 14, 0xAAAAAA, false);
            return;
        }
        for (int i = 0; i < contents.size(); i++) {
            ItemStack stack = contents.get(i);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            int cx = px + 4 + (i % cols) * 18;
            int cy = py + 14 + (i / cols) * 18;
            guiGraphics.renderItem(stack, cx, cy);
            guiGraphics.renderItemDecorations(this.betterfuel$font(), stack, cx, cy);
        }
    }

    private String betterfuel$modeHint(int mode, boolean locked) {
        if (locked) {
            return "燃料槽已锁定";
        }
        return switch (mode) {
            case 1 -> "手动选择菜谱后点确定";
            case 2 -> "自动选最优菜谱";
            default -> "原版熔炼";
        };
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
        int x = this.betterfuel$panelX();
        int modeY = this.betterfuel$modeY();
        int recipeY = this.betterfuel$recipeY();
        int confirmY = this.betterfuel$confirmY();
        int capacityY = this.betterfuel$capacityY();
        int bundleY = this.betterfuel$bundleY();
        boolean locked = state.locked();
        boolean manual = state.mode() == 1;

        if (this.betterfuel$inside(mouseX, mouseY, x, modeY, PANEL_WIDTH, 16)) {
            if (!locked) {
                this.betterfuel$send(FuelActionPayload.ACTION_CYCLE_MODE);
            }
            cir.setReturnValue(true);
            return;
        }
        if (this.betterfuel$inside(mouseX, mouseY, x, recipeY, 16, 16)) {
            if (manual && !locked && state.recipeCount() > 0) {
                this.betterfuel$send(FuelActionPayload.ACTION_PREV_RECIPE);
            }
            cir.setReturnValue(true);
            return;
        }
        if (this.betterfuel$inside(mouseX, mouseY, x + PANEL_WIDTH - 16, recipeY, 16, 16)) {
            if (manual && !locked && state.recipeCount() > 0) {
                this.betterfuel$send(FuelActionPayload.ACTION_NEXT_RECIPE);
            }
            cir.setReturnValue(true);
            return;
        }
        if (this.betterfuel$inside(mouseX, mouseY, x, confirmY, PANEL_WIDTH, 16)) {
            if (manual && !locked && state.recipeCount() > 0) {
                this.betterfuel$send(FuelActionPayload.ACTION_CONFIRM);
            }
            cir.setReturnValue(true);
            return;
        }
        if (this.betterfuel$inside(mouseX, mouseY, x, capacityY, PANEL_WIDTH, 16)) {
            this.betterfuel$send(FuelActionPayload.ACTION_CYCLE_CAPACITY);
            cir.setReturnValue(true);
            return;
        }
        int halfWidth = (PANEL_WIDTH - 2) / 2;
        int shulkerX = x + halfWidth + 2;
        if (this.betterfuel$inside(mouseX, mouseY, x, bundleY, halfWidth, 20)) {
            if (state.returnItemCount() > 0) {
                this.betterfuel$send(FuelActionPayload.ACTION_TAKE_RETURN);
            }
            cir.setReturnValue(true);
            return;
        }
        if (this.betterfuel$inside(mouseX, mouseY, shulkerX, bundleY, halfWidth, 20)) {
            if (state.ashItemCount() > 0) {
                this.betterfuel$send(FuelActionPayload.ACTION_TAKE_ASH);
            }
            cir.setReturnValue(true);
            return;
        }
        if (this.betterfuel$inside(mouseX, mouseY, x, this.betterfuel$filterY(), PANEL_WIDTH, 16)) {
            this.betterfuel$send(FuelActionPayload.ACTION_TOGGLE_FILTER);
            cir.setReturnValue(true);
        }
    }

    private boolean betterfuel$inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
