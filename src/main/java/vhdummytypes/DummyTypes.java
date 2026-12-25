package vhdummytypes;

import iskallia.vault.entity.dummy.TrainingDummyEntity;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.item.ItemStack;

/** Reads and writes the mob types of a Vault Dummy, on the entity and its item. */
public final class DummyTypes {
    /** In the entity's Forge persistent data, so it saves with the dummy. */
    public static final String ENTITY_KEY = "VhDummyMobTypes";
    /** In the item's tag, beside the Vault's own DummyAppearance. */
    public static final String ITEM_KEY = "DummyMobTypes";

    private static final Map<ResourceLocation, Integer> BITS_BY_GROUP = new HashMap<>();

    static {
        for (DummyType type : DummyType.values()) {
            for (ResourceLocation group : type.groups) {
                BITS_BY_GROUP.merge(group, type.bit, (a, b) -> a | b);
            }
        }
    }

    private DummyTypes() {
    }

    public static int getMask(@Nullable Entity entity) {
        if (!(entity instanceof TrainingDummyEntity)) {
            return 0;
        }
        return entity.getPersistentData().getInt(ENTITY_KEY);
    }

    public static void setMask(TrainingDummyEntity dummy, int mask) {
        mask = DummyType.sanitize(mask);
        if (mask == 0) {
            dummy.getPersistentData().remove(ENTITY_KEY);
        } else {
            dummy.getPersistentData().putInt(ENTITY_KEY, mask);
        }
    }

    public static boolean has(@Nullable Entity entity, DummyType type) {
        return type.in(getMask(entity));
    }

    /**
     * Whether a dummy has been made a member of this Vault entity group. Only
     * the groups named in {@link DummyType} are answered here; groups built from
     * those (such as the_vault:mobs) follow from the pack's own config.
     */
    public static boolean inGroup(@Nullable Entity entity, @Nullable ResourceLocation group) {
        if (group == null || !(entity instanceof TrainingDummyEntity)) {
            return false;
        }
        Integer bits = BITS_BY_GROUP.get(group);
        return bits != null && (getMask(entity) & bits) != 0;
    }

    @Nullable
    public static MobType creatureType(Entity entity) {
        int mask = getMask(entity);
        if ((mask & DummyType.CREATURE_MASK) == 0) {
            return null;
        }
        for (DummyType type : DummyType.values()) {
            if (type.isCreatureType() && type.in(mask)) {
                return type.creatureType;
            }
        }
        return null;
    }

    public static int readFromStack(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : DummyType.sanitize(tag.getInt(ITEM_KEY));
    }

    public static void writeToStack(ItemStack stack, int mask) {
        mask = DummyType.sanitize(mask);
        if (mask != 0) {
            stack.getOrCreateTag().putInt(ITEM_KEY, mask);
        }
    }
}
