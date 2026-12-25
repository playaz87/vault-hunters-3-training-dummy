package vhdummytypes.mixin;

import iskallia.vault.entity.champion.ChampionLogic;
import iskallia.vault.greed.tree.GreedTreeMechanics;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import vhdummytypes.DummyType;
import vhdummytypes.DummyTypes;

/**
 * The Greed tree's champion bonuses (Victor's Edge, All Damage to Champions)
 * look for the champion tag rather than the group. The dummy must not carry
 * the real tag, or it would roll a champion aura, so only these two checks see
 * it as a champion.
 */
@Mixin(value = GreedTreeMechanics.class, remap = false)
public abstract class GreedTreeMechanicsMixin {
    @Redirect(
            method = {"getAllDamage", "getMajorDamageMultiplier"},
            at = @At(
                    value = "INVOKE",
                    target = "Liskallia/vault/entity/champion/ChampionLogic;isChampion(Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private static boolean vhdummytypes$dummyChampion(LivingEntity target) {
        return ChampionLogic.isChampion(target) || DummyTypes.has(target, DummyType.CHAMPION);
    }
}
