package vhdummytypes.mixin;

import iskallia.vault.task.DealDamageTask;
import iskallia.vault.task.TaskContext;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vhdummytypes.DummyTypes;

/**
 * A dummy posing as a Horde mob must not complete "deal damage to Hordes"
 * tasks, so a dummy with any mob type set never counts towards damage tasks.
 */
@Mixin(value = DealDamageTask.class, remap = false)
public abstract class DealDamageTaskMixin {
    @Inject(method = "onDealDamage", at = @At("HEAD"), cancellable = true)
    private void vhdummytypes$skipTypedDummy(TaskContext context, Entity attacker, Entity attacked, float amount,
            CallbackInfo ci) {
        if (DummyTypes.getMask(attacked) != 0) {
            ci.cancel();
        }
    }
}
