package vhdummytypes;

import iskallia.vault.config.EntityGroupsConfig;
import iskallia.vault.core.world.data.entity.EntityPredicate;
import iskallia.vault.entity.dummy.TrainingDummyEntity;
import iskallia.vault.init.ModConfigs;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraftforge.registries.ForgeRegistries;

/** The mobs of each role, read from the pack's own entity groups on the server. */
public final class DummyMobs {
    /** A mob the dummy can be made to look like, with what it brings along. */
    public record Entry(ResourceLocation id, float armor, float toughness, boolean canBaby) {
    }

    private static EntityGroupsConfig cachedFor;
    private static Map<DummyType, List<Entry>> cache = Map.of();

    private DummyMobs() {
    }

    /**
     * The entity type for this id if the dummy may look like it: any living
     * entity. The Vault itself only allows a short list of humanoid mobs.
     */
    @Nullable
    public static EntityType<?> allowedType(@Nullable ResourceLocation id) {
        if (id == null || !ForgeRegistries.ENTITIES.containsKey(id)) {
            return null;
        }
        EntityType<?> type = ForgeRegistries.ENTITIES.getValue(id);
        return type != null && DefaultAttributes.hasSupplier(type) ? type : null;
    }

    public static boolean isAllowed(@Nullable EntityType<?> type) {
        return type != null && allowedType(type.getRegistryName()) == type;
    }

    /** Every role's mobs. Rebuilt when the Vault reloads its configs. */
    public static synchronized Map<DummyType, List<Entry>> pools(ServerLevel level) {
        EntityGroupsConfig config = ModConfigs.ENTITY_GROUPS;
        if (config == null) {
            return Map.of();
        }
        if (config != cachedFor) {
            Map<DummyType, List<Entry>> built = new EnumMap<>(DummyType.class);
            for (DummyType role : DummyType.ROLES) {
                built.put(role, List.copyOf(build(level, config, role)));
            }
            cache = built;
            cachedFor = config;
        }
        return cache;
    }

    /** The entry for this mob if it is one of the role's mobs. */
    @Nullable
    public static Entry find(ServerLevel level, @Nullable DummyType role, String mob) {
        if (role == null || mob.isEmpty()) {
            return null;
        }
        for (Entry entry : pools(level).getOrDefault(role, List.of())) {
            if (entry.id.toString().equals(mob)) {
                return entry;
            }
        }
        return null;
    }

    private static List<Entry> build(ServerLevel level, EntityGroupsConfig config, DummyType role) {
        List<Entry> entries = new ArrayList<>();
        EntityPredicate group = config.getGroups().get(role.groups.get(0));
        if (group == null) {
            return entries;
        }
        for (EntityType<?> type : ForgeRegistries.ENTITIES.getValues()) {
            ResourceLocation id = type.getRegistryName();
            if (id == null || !DefaultAttributes.hasSupplier(type) || !group.test(id)) {
                continue;
            }
            entries.add(describe(level, id, type));
        }
        entries.sort(Comparator.comparing((Entry entry) -> entry.id.getPath())
                .thenComparing(entry -> entry.id.getNamespace()));
        return entries;
    }

    @SuppressWarnings("unchecked")
    private static Entry describe(ServerLevel level, ResourceLocation id, EntityType<?> type) {
        float armor = 0.0F;
        float toughness = 0.0F;
        boolean canBaby = false;
        try {
            AttributeSupplier attributes = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type);
            if (attributes.hasAttribute(Attributes.ARMOR)) {
                armor = (float) attributes.getBaseValue(Attributes.ARMOR);
            }
            if (attributes.hasAttribute(Attributes.ARMOR_TOUGHNESS)) {
                toughness = (float) attributes.getBaseValue(Attributes.ARMOR_TOUGHNESS);
            }
            // The only sure way to know a mob has a baby form is to ask one.
            // It is never added to the world.
            Entity probe = type.create(level);
            if (probe instanceof Mob mob && !(probe instanceof TrainingDummyEntity)) {
                mob.setBaby(true);
                canBaby = mob.isBaby();
            }
            if (probe != null) {
                probe.discard();
            }
        } catch (Throwable ignored) {
            // A mob from another mod that will not be probed is listed without a baby form.
        }
        return new Entry(id, armor, toughness, canBaby);
    }
}
