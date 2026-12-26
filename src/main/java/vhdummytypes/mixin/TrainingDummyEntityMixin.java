package vhdummytypes.mixin;

import iskallia.vault.entity.dummy.TrainingDummyAppearance;
import iskallia.vault.entity.dummy.TrainingDummyEntity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vhdummytypes.DummyMobs;
import vhdummytypes.DummyTypes;

@Mixin(value = TrainingDummyEntity.class, remap = false)
public abstract class TrainingDummyEntityMixin {
    /** A picked-up dummy keeps its mob types, mob and baby setting. */
    @Inject(method = "asItem", at = @At("RETURN"))
    private void vhdummytypes$keepTypesOnItem(CallbackInfoReturnable<ItemStack> cir) {
        TrainingDummyEntity dummy = (TrainingDummyEntity) (Object) this;
        DummyTypes.writeToStack(cir.getReturnValue(), DummyTypes.getMask(dummy), DummyTypes.getMob(dummy),
                DummyTypes.isBaby(dummy));
    }

    /** The Vault only lets the dummy look like a few humanoid mobs; any living mob is let through. */
    @Redirect(
            method = "setAppearance",
            at = @At(
                    value = "INVOKE",
                    target = "Liskallia/vault/entity/dummy/TrainingDummyAppearance;supports(Lnet/minecraft/world/entity/EntityType;)Z"))
    private boolean vhdummytypes$supportsAnyMob(EntityType<?> type) {
        return TrainingDummyAppearance.supports(type) || DummyMobs.isAllowed(type);
    }

    /** A spawn egg used on a dummy that had a mob picked: the pick no longer holds. */
    @Inject(method = "setAppearance", at = @At("TAIL"))
    private void vhdummytypes$appearanceChanged(EntityType<?> type, CallbackInfo ci) {
        DummyTypes.onAppearanceChanged((TrainingDummyEntity) (Object) this);
    }

    // getDimensions is named m_6972_ in the released game; both names are
    // listed so no refmap is needed.
    /** A baby is half the size of its mob, standing on the same base. */
    @Inject(method = {"getDimensions", "m_6972_"}, at = @At("RETURN"), cancellable = true)
    private void vhdummytypes$babyDimensions(CallbackInfoReturnable<EntityDimensions> cir) {
        if (DummyTypes.isBaby((TrainingDummyEntity) (Object) this)) {
            EntityDimensions full = cir.getReturnValue();
            float base = TrainingDummyEntity.BASE_HEIGHT;
            cir.setReturnValue(EntityDimensions.scalable(full.width * 0.5F, (full.height - base) * 0.5F + base));
        }
    }
}
