package vhdummytypes.mixin;

import iskallia.vault.entity.dummy.TrainingDummyEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vhdummytypes.DummyTypes;

@Mixin(TrainingDummyEntity.class)
public abstract class TrainingDummyEntityMixin extends Mob {
    protected TrainingDummyEntityMixin(EntityType<? extends Mob> type, Level level) {
        super(type, level);
    }

    /** Undead, Arthropod and Illager damage go by the vanilla creature type. */
    @Override
    public MobType getMobType() {
        MobType chosen = DummyTypes.creatureType(this);
        return chosen != null ? chosen : super.getMobType();
    }

    /** A picked-up dummy keeps its mob types. */
    @Inject(method = "asItem", at = @At("RETURN"), remap = false)
    private void vhdummytypes$keepTypesOnItem(CallbackInfoReturnable<ItemStack> cir) {
        DummyTypes.writeToStack(cir.getReturnValue(), DummyTypes.getMask(this));
    }
}
