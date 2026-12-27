package cn.autoforged.better_fuel_mod_1798133333.mixin;

import cn.autoforged.better_fuel_mod_1798133333.fuel.FuelDataHolder;
import cn.autoforged.better_fuel_mod_1798133333.fuel.FuelMenuAccess;
import cn.autoforged.better_fuel_mod_1798133333.fuel.FuelRecipes;
import cn.autoforged.better_fuel_mod_1798133333.fuel.FuelServerActions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractFurnaceMenu.class)
public abstract class AbstractFurnaceMenuMixin implements FuelMenuAccess {
    @Shadow
    private Container container;

    @Unique
    @Override
    public Container betterfuel$getContainer() {
        return this.container;
    }

    @Inject(
        method = "<init>(Lnet/minecraft/world/inventory/MenuType;Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/inventory/RecipeBookType;ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/Container;Lnet/minecraft/world/inventory/ContainerData;)V",
        at = @At("TAIL")
    )
    private void betterfuel$init(
        MenuType<?> menuType,
        RecipeType<? extends AbstractCookingRecipe> recipeType,
        RecipeBookType recipeBookType,
        int syncId,
        Inventory inventory,
        Container container,
        ContainerData containerData,
        CallbackInfo ci
    ) {
        if (container instanceof AbstractFurnaceBlockEntity be
            && be instanceof FuelDataHolder holder
            && inventory.player instanceof ServerPlayer serverPlayer) {
            FuelServerActions.sendSync(serverPlayer, syncId, be, holder.betterfuel$getData());
        }
    }

    @Inject(method = "isFuel", at = @At("HEAD"), cancellable = true)
    private void betterfuel$isFuel(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (AbstractFurnaceBlockEntity.isFuel(stack)) {
            return;
        }
        if (this.container instanceof AbstractFurnaceBlockEntity be
            && be.getLevel() != null
            && !FuelRecipes.compute(be.getLevel(), stack).isEmpty()) {
            cir.setReturnValue(true);
        }
    }
}
