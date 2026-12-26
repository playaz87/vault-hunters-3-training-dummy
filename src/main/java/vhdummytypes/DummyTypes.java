package vhdummytypes;

import iskallia.vault.entity.dummy.TrainingDummyAppearance;
import iskallia.vault.entity.dummy.TrainingDummyEntity;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/**
 * Reads and writes what a Vault Dummy stands in for, on the entity and its
 * item: its mob types, the specific mob picked for it, and whether it is a baby.
 */
public final class DummyTypes {
    /** In the entity's Forge persistent data, so they save with the dummy. */
    public static final String ENTITY_KEY = "VhDummyMobTypes";
    public static final String ENTITY_MOB = "VhDummyMob";
    public static final String ENTITY_BABY = "VhDummyBaby";
    /** In the item's tag, beside the Vault's own DummyAppearance. */
    public static final String ITEM_KEY = "DummyMobTypes";
    public static final String ITEM_MOB = "DummyMob";
    public static final String ITEM_BABY = "DummyBaby";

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
        // Sanitised on the way out too: a dummy saved by an older version may
        // hold types that no longer exist.
        return DummyType.sanitize(entity.getPersistentData().getInt(ENTITY_KEY));
    }

    /** The id of the mob picked for the dummy, or "" for none. */
    public static String getMob(@Nullable Entity entity) {
        return entity instanceof TrainingDummyEntity ? entity.getPersistentData().getString(ENTITY_MOB) : "";
    }

    public static boolean isBaby(@Nullable Entity entity) {
        return entity instanceof TrainingDummyEntity && entity.getPersistentData().getBoolean(ENTITY_BABY);
    }

    public static boolean has(@Nullable Entity entity, DummyType type) {
        return type.in(getMask(entity));
    }

    /** Whether there is anything a client needs to be told about this dummy. */
    public static boolean isPlain(TrainingDummyEntity dummy) {
        return getMask(dummy) == 0 && getMob(dummy).isEmpty() && !isBaby(dummy);
    }

    /**
     * Writes the values as they are, on either side. The server decides what is
     * valid with {@link #apply}; a client only stores what it is sent.
     */
    public static void store(TrainingDummyEntity dummy, int mask, String mob, boolean baby) {
        CompoundTag data = dummy.getPersistentData();
        mask = DummyType.sanitize(mask);
        if (mask == 0) {
            data.remove(ENTITY_KEY);
        } else {
            data.putInt(ENTITY_KEY, mask);
        }
        if (mob.isEmpty()) {
            data.remove(ENTITY_MOB);
        } else {
            data.putString(ENTITY_MOB, mob);
        }
        if (baby) {
            data.putBoolean(ENTITY_BABY, true);
        } else {
            data.remove(ENTITY_BABY);
        }
        // A baby is half the size.
        dummy.refreshDimensions();
    }

    /**
     * Server only. Sets the dummy's types and, if a mob of its role was picked,
     * makes it look like that mob and gives it that mob's base armour. A mob
     * that is not one of the role's is dropped, as is "baby" for a mob with no
     * baby form.
     */
    public static void apply(TrainingDummyEntity dummy, int mask, String mob, boolean baby) {
        if (!(dummy.level instanceof ServerLevel level)) {
            return;
        }
        mask = DummyType.sanitize(mask);
        DummyMobs.Entry entry = DummyMobs.find(level, DummyType.roleOf(mask), mob);
        EntityType<?> type = entry == null ? null : DummyMobs.allowedType(entry.id());
        boolean hadMob = !getMob(dummy).isEmpty();
        if (entry == null || type == null) {
            store(dummy, mask, "", false);
            if (hadMob) {
                // Back to the Vault's default look, with no armour.
                dummy.setAppearance(TrainingDummyAppearance.resolve(""));
                setArmor(dummy, 0.0F, 0.0F);
            }
            return;
        }
        store(dummy, mask, entry.id().toString(), baby && entry.canBaby());
        dummy.setAppearance(type);
        setArmor(dummy, entry.armor(), entry.toughness());
        dummy.refreshDimensions();
    }

    /**
     * Server only, after the dummy's look was changed by anything (a spawn egg,
     * say). A picked mob that is no longer what the dummy looks like is
     * forgotten, with its armour.
     */
    public static void onAppearanceChanged(TrainingDummyEntity dummy) {
        if (dummy.level == null || dummy.level.isClientSide) {
            return;
        }
        String mob = getMob(dummy);
        if (mob.isEmpty()) {
            return;
        }
        ResourceLocation now = dummy.getAppearance() == null ? null : dummy.getAppearance().getRegistryName();
        if (now == null || !mob.equals(now.toString())) {
            store(dummy, getMask(dummy), "", false);
            setArmor(dummy, 0.0F, 0.0F);
            Network.syncToTrackers(dummy);
        }
    }

    private static void setArmor(TrainingDummyEntity dummy, float armor, float toughness) {
        setBase(dummy, Attributes.ARMOR, armor);
        setBase(dummy, Attributes.ARMOR_TOUGHNESS, toughness);
    }

    private static void setBase(TrainingDummyEntity dummy, Attribute attribute, float value) {
        AttributeInstance instance = dummy.getAttribute(attribute);
        if (instance != null && instance.getBaseValue() != value) {
            instance.setBaseValue(value);
        }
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

    public static int readFromStack(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : DummyType.sanitize(tag.getInt(ITEM_KEY));
    }

    public static String readMobFromStack(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? "" : tag.getString(ITEM_MOB);
    }

    public static boolean readBabyFromStack(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(ITEM_BABY);
    }

    public static void writeToStack(ItemStack stack, int mask, String mob, boolean baby) {
        mask = DummyType.sanitize(mask);
        if (mask != 0) {
            stack.getOrCreateTag().putInt(ITEM_KEY, mask);
        }
        if (!mob.isEmpty()) {
            stack.getOrCreateTag().putString(ITEM_MOB, mob);
        }
        if (baby) {
            stack.getOrCreateTag().putBoolean(ITEM_BABY, true);
        }
    }
}
