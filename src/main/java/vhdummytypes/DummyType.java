package vhdummytypes;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobType;

/**
 * A mob type the Vault Dummy can stand in for. Each one is a bit in the mask
 * stored on the dummy, so the order here must never change.
 */
public enum DummyType {
    HORDE("horde", 0xC7CE4C, "horde", null, "horde", "mob_type/horde"),
    ASSASSIN("assassin", 0xB54B67, "assassin", null, "assassin", "mob_type/assassin"),
    TANK("tank", 0xCE344C, "tank", null, "tank", "mob_type/tank"),
    DUNGEON("dungeon", 0x4FB0CE, "dungeon", null, "dungeon", "mob_type/dungeon"),
    DWELLER("dweller", 0xF28B1B, "dweller", null, "fighter", "mob_type/dweller"),
    CHAMPION("champion", 0x5ECE8C, "champion", null, "mob_type/champion"),
    NETHER("nether", 0xFF945E, null, null, "mob_type/nether"),
    GREED("greed", 0xE5C04B, "greed_assassin", null, "greed_assassin"),
    UNDEAD("undead", 0xF9F9F0, null, MobType.UNDEAD),
    ARTHROPOD("arthropod", 0xDAC8AD, null, MobType.ARTHROPOD),
    ILLAGER("illager", 0x4F9FB2, "illagers", MobType.ILLAGER);

    /** Every bit that is a creature type; at most one of these may be set. */
    public static final int CREATURE_MASK = UNDEAD.bit | ARTHROPOD.bit | ILLAGER.bit;
    public static final int ALL_MASK = (1 << values().length) - 1;

    public final String key;
    public final int bit;
    public final int color;
    /** The Vault's own icon for this group, or null where it has none. */
    @Nullable
    public final ResourceLocation vaultIcon;
    /** The vanilla creature type this stands for, or null for a Vault group. */
    @Nullable
    public final MobType creatureType;
    /** The Vault entity groups the dummy is a member of while this is on. */
    public final List<ResourceLocation> groups;

    DummyType(String key, int color, @Nullable String vaultIcon, @Nullable MobType creatureType, String... groups) {
        this.key = key;
        this.bit = 1 << this.ordinal();
        this.color = color;
        this.vaultIcon = vaultIcon == null ? null
                : new ResourceLocation("the_vault", "textures/gui/mob_groups/" + vaultIcon + ".png");
        this.creatureType = creatureType;
        List<ResourceLocation> ids = new ArrayList<>();
        for (String group : groups) {
            ids.add(new ResourceLocation("the_vault", group));
        }
        this.groups = List.copyOf(ids);
    }

    public boolean isCreatureType() {
        return this.creatureType != null;
    }

    public boolean in(int mask) {
        return (mask & this.bit) != 0;
    }

    public MutableComponent label() {
        return new TranslatableComponent("vhdummytypes.type." + this.key);
    }

    public MutableComponent description() {
        return new TranslatableComponent("vhdummytypes.type." + this.key + ".desc");
    }

    /** Drops unknown bits and keeps a single creature type (the lowest set). */
    public static int sanitize(int mask) {
        mask &= ALL_MASK;
        int creature = mask & CREATURE_MASK;
        if (Integer.bitCount(creature) > 1) {
            mask = (mask & ~CREATURE_MASK) | Integer.lowestOneBit(creature);
        }
        return mask;
    }

    /** The mask after clicking a type: toggles it, keeping one creature type. */
    public static int toggle(int mask, DummyType type) {
        if (type.in(mask)) {
            return mask & ~type.bit;
        }
        if (type.isCreatureType()) {
            mask &= ~CREATURE_MASK;
        }
        return mask | type.bit;
    }

    /** "Horde, Champion", each in its own colour; empty when nothing is set. */
    public static MutableComponent describe(int mask) {
        MutableComponent text = new TextComponent("");
        boolean first = true;
        for (DummyType type : values()) {
            if (!type.in(mask)) {
                continue;
            }
            if (!first) {
                text.append(new TextComponent(", ").withStyle(style -> style.withColor(0xAAAAAA)));
            }
            text.append(type.label().withStyle(style -> style.withColor(type.color)));
            first = false;
        }
        return text;
    }
}
