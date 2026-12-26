package vhdummytypes.mixin;

import iskallia.vault.entity.dummy.TrainingDummyEntity;
import iskallia.vault.item.TrainingDummyItem;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import vhdummytypes.DummyTypes;

/** A placed dummy takes the mob types, mob and baby setting saved on its item. */
@Mixin(value = TrainingDummyItem.class, remap = false)
public abstract class TrainingDummyItemMixin {
    // useOn is named m_6225_ in the released game; both names are listed so no
    // refmap is needed.
    @Redirect(
            method = {"useOn", "m_6225_"},
            at = @At(
                    value = "INVOKE",
                    target = "Liskallia/vault/entity/dummy/TrainingDummyEntity;setAppearance(Lnet/minecraft/world/entity/EntityType;)V"))
    private void vhdummytypes$placeWithTypes(TrainingDummyEntity dummy, EntityType<?> appearance, UseOnContext context) {
        dummy.setAppearance(appearance);
        ItemStack stack = context.getItemInHand();
        DummyTypes.apply(dummy, DummyTypes.readFromStack(stack), DummyTypes.readMobFromStack(stack),
                DummyTypes.readBabyFromStack(stack));
    }
}
