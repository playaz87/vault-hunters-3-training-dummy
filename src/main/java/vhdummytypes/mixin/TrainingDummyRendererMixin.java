package vhdummytypes.mixin;

import iskallia.vault.entity.dummy.TrainingDummyEntity;
import iskallia.vault.entity.renderer.TrainingDummyRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vhdummytypes.DummyTypes;

/** Client only. The mob the dummy is drawn as is made a baby when the dummy is one. */
@Mixin(value = TrainingDummyRenderer.class, remap = false)
public abstract class TrainingDummyRendererMixin {
    @Inject(method = "appearanceOf", at = @At("RETURN"))
    private void vhdummytypes$babyAppearance(TrainingDummyEntity dummy, CallbackInfoReturnable<LivingEntity> cir) {
        if (cir.getReturnValue() instanceof Mob mob) {
            boolean baby = DummyTypes.isBaby(dummy);
            if (mob.isBaby() != baby) {
                mob.setBaby(baby);
            }
        }
    }
}
