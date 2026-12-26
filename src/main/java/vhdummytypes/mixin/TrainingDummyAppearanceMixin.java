package vhdummytypes.mixin;

import iskallia.vault.entity.dummy.TrainingDummyAppearance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vhdummytypes.DummyMobs;

/**
 * The saved or synced name of the dummy's look is turned back into a mob here.
 * The Vault falls back to its default for anything off its short list; any
 * living mob is accepted instead, so a picked mob survives saving and reaches
 * the client.
 */
@Mixin(value = TrainingDummyAppearance.class, remap = false)
public abstract class TrainingDummyAppearanceMixin {
    @Inject(method = "resolve", at = @At("HEAD"), cancellable = true)
    private static void vhdummytypes$resolveAnyMob(String id, CallbackInfoReturnable<EntityType<?>> cir) {
        if (id == null || id.isEmpty()) {
            return;
        }
        EntityType<?> type = DummyMobs.allowedType(ResourceLocation.tryParse(id));
        if (type != null) {
            cir.setReturnValue(type);
        }
    }
}
