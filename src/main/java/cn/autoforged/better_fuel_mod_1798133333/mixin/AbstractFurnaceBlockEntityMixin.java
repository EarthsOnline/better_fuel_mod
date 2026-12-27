package cn.autoforged.better_fuel_mod_1798133333.mixin;

import cn.autoforged.better_fuel_mod_1798133333.fuel.FuelData;
import cn.autoforged.better_fuel_mod_1798133333.fuel.FuelDataHolder;
import cn.autoforged.better_fuel_mod_1798133333.fuel.FuelMode;
import cn.autoforged.better_fuel_mod_1798133333.fuel.FuelRecipeInfo;
import cn.autoforged.better_fuel_mod_1798133333.fuel.FuelRecipes;
import cn.autoforged.better_fuel_mod_1798133333.fuel.FuelServerActions;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin implements FuelDataHolder {
    @Shadow
    int litTime;

    @Unique
    private FuelData betterfuel$data;

    @Unique
    @Override
    public FuelData betterfuel$getData() {
        if (this.betterfuel$data == null) {
            this.betterfuel$data = new FuelData();
        }
        return this.betterfuel$data;
    }

    @Unique
    @Override
    public int betterfuel$getLitTime() {
        return this.litTime;
    }

    @Unique
    @Override
    public void betterfuel$setLitTime(int litTime) {
        this.litTime = litTime;
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void betterfuel$load(CompoundTag tag, HolderLookup.Provider provider, CallbackInfo ci) {
        if (tag.contains("BetterFuel")) {
            this.betterfuel$getData().load(tag.getCompound("BetterFuel"), provider);
        }
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void betterfuel$save(CompoundTag tag, HolderLookup.Provider provider, CallbackInfo ci) {
        CompoundTag dataTag = new CompoundTag();
        this.betterfuel$getData().save(dataTag, provider);
        tag.put("BetterFuel", dataTag);
    }

    @Inject(method = "getBurnDuration", at = @At("HEAD"), cancellable = true)
    private void betterfuel$burnDuration(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        FuelData data = this.betterfuel$getData();
        data.pendingBurnRecipe = null;
        if (stack.isEmpty()) {
            return;
        }
        if (!(((AbstractFurnaceBlockEntity) (Object) this).getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (FuelRecipes.isAsh(serverLevel, stack, data)) {
            cir.setReturnValue(0);
            return;
        }
        FuelMode mode = data.getMode();
        if (mode == FuelMode.VANILLA) {
            return;
        }
        if (mode == FuelMode.MANUAL && !data.isLocked()) {
            cir.setReturnValue(0);
            return;
        }
        List<FuelRecipeInfo> recipes = FuelRecipes.compute(serverLevel, stack);
        FuelRecipeInfo chosen = null;
        if (mode == FuelMode.AUTO) {
            chosen = recipes.isEmpty() ? null : FuelRecipes.pickBest(recipes);
        } else if (mode == FuelMode.MANUAL) {
            chosen = FuelRecipes.findById(recipes, data.getSelectedRecipeId());
        }
        if (chosen == null) {
            if (mode == FuelMode.MANUAL) {
                cir.setReturnValue(0);
            }
            return;
        }
        data.pendingBurnRecipe = chosen;
        cir.setReturnValue(chosen.heat());
    }

    @Inject(method = "canPlaceItem", at = @At("HEAD"), cancellable = true)
    private void betterfuel$canPlace(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (slot != 1) {
            return;
        }
        if (this.betterfuel$getData().isLocked()) {
            cir.setReturnValue(false);
            return;
        }
        if (AbstractFurnaceBlockEntity.isFuel(stack)) {
            return;
        }
        AbstractFurnaceBlockEntity self = (AbstractFurnaceBlockEntity) (Object) this;
        if (self.getLevel() != null && !FuelRecipes.compute(self.getLevel(), stack).isEmpty()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "canTakeItemThroughFace", at = @At("HEAD"), cancellable = true)
    private void betterfuel$canTake(int slot, ItemStack stack, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (slot == 1 && direction == Direction.DOWN && this.betterfuel$getData().isLocked()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "serverTick", at = @At("HEAD"))
    private static void betterfuel$tickHead(Level level, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity be, CallbackInfo ci) {
        if (be instanceof FuelDataHolder holder) {
            FuelData data = holder.betterfuel$getData();
            ItemStack fuel = be.getItem(1);
            data.headFuelCount = fuel.getCount();
            data.headFuelItem = fuel.isEmpty() ? null : fuel.getItem();
            data.headHadFuel = !fuel.isEmpty();
            data.pendingBurnRecipe = null;
        }
    }

    @Inject(method = "serverTick", at = @At("TAIL"))
    private static void betterfuel$tickTail(Level level, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity be, CallbackInfo ci) {
        if (!(level instanceof ServerLevel serverLevel) || !(be instanceof FuelDataHolder holder)) {
            return;
        }
        FuelData data = holder.betterfuel$getData();
        ItemStack fuel = be.getItem(1);
        boolean consumed = data.headHadFuel
            && data.headFuelItem != null
            && (fuel.isEmpty() || fuel.getItem() == data.headFuelItem)
            && fuel.getCount() < data.headFuelCount;
        boolean changedForSave = false;
        boolean needsSync = false;

        if (consumed && data.pendingBurnRecipe != null) {
            for (ItemStack zero : data.pendingBurnRecipe.zeroHeatItems()) {
                if (!zero.isEmpty()) {
                    data.addReturnItem(zero.copy(), serverLevel, pos);
                    changedForSave = true;
                }
            }
            needsSync = true;
        }
        data.pendingBurnRecipe = null;

        if (data.isFilterAsh() && !fuel.isEmpty() && FuelRecipes.isAsh(serverLevel, fuel, data)) {
            ItemStack ashStack = fuel.copy();
            be.setItem(1, ItemStack.EMPTY);
            data.addAshItem(ashStack, serverLevel, pos);
            fuel = ItemStack.EMPTY;
            changedForSave = true;
            needsSync = true;
        }

        if (data.isLocked() && fuel.isEmpty() && holder.betterfuel$getLitTime() <= 0) {
            data.setMode(FuelMode.VANILLA);
            data.setLocked(false);
            data.setSelectedRecipeId(null);
            changedForSave = true;
            needsSync = true;
        }

        boolean nowHasFuel = !fuel.isEmpty();
        Item nowItem = fuel.isEmpty() ? null : fuel.getItem();
        boolean fuelChanged = data.tickHadFuel != nowHasFuel
            || data.tickFuelItem != nowItem
            || fuel.getCount() != data.tickFuelCount;
        if (fuelChanged) {
            needsSync = true;
            if (data.getMode() == FuelMode.MANUAL && !data.isLocked()) {
                List<FuelRecipeInfo> candidates = FuelRecipes.compute(serverLevel, fuel);
                if (candidates.isEmpty()) {
                    data.setSelectedRecipeId(null);
                } else if (FuelRecipes.findById(candidates, data.getSelectedRecipeId()) == null) {
                    data.setSelectedRecipeId(candidates.get(0).id());
                }
            }
        }
        data.tickHadFuel = nowHasFuel;
        data.tickFuelItem = nowItem;
        data.tickFuelCount = fuel.getCount();

        if (changedForSave) {
            be.setChanged();
        }
        if (needsSync) {
            FuelServerActions.syncOpenMenus(serverLevel, be, data);
        }
    }

}
