package vhdummytypes.mixin;

import iskallia.vault.config.EntityGroupsConfig;
import iskallia.vault.core.world.data.entity.LiveEntityView;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vhdummytypes.DummyTypes;

/**
 * Every "is this entity in group X" question about a live entity ends up in
 * this one method, including groups nested inside other groups. Answering it
 * for the dummy is what makes Horde Damage, Tank Damage and the rest apply.
 */
@Mixin(value = EntityGroupsConfig.class, remap = false)
public abstract class EntityGroupsConfigMixin {
    @Inject(
            method = "isInGroup(Lnet/minecraft/resources/ResourceLocation;Liskallia/vault/core/world/data/entity/LiveEntityView;)Z",
            at = @At("HEAD"),
            cancellable = true,
            require = 1)
    private void vhdummytypes$dummyInGroup(ResourceLocation groupId, LiveEntityView entity,
            CallbackInfoReturnable<Boolean> cir) {
        if (entity != null && DummyTypes.inGroup(entity.getEntity(), groupId)) {
            cir.setReturnValue(true);
        }
    }
}
