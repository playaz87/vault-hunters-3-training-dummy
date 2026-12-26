package vhdummytypes;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;

/**
 * A mob type the Vault Dummy can stand in for. Each one is a bit in the mask
 * stored on the dummy, so the order here must never change.
 */
public enum DummyType {
    HORDE("horde", 0xC7CE4C, "horde", "horde", "mob_type/horde"),
    ASSASSIN("assassin", 0xB54B67, "assassin", "assassin", "mob_type/assassin"),
    TANK("tank", 0xCE344C, "tank", "tank", "mob_type/tank"),
    DUNGEON("dungeon", 0x4FB0CE, "dungeon", "dungeon", "mob_type/dungeon"),
    DWELLER("dweller", 0xF28B1B, "dweller", "fighter", "mob_type/dweller"),
    CHAMPION("champion", 0x5ECE8C, "champion", "mob_type/champion");

    /**
     * The roles a Vault mob spawns as. No mob in the pack is in two of them, so
     * at most one may be set. Champion is not a role: any mob can be one.
     */
    public static final int ROLE_MASK = HORDE.bit | ASSASSIN.bit | TANK.bit | DUNGEON.bit | DWELLER.bit;
    public static final int ALL_MASK = (1 << values().length) - 1;
    public static final List<DummyType> ROLES = List.of(HORDE, ASSASSIN, TANK, DUNGEON, DWELLER);

    public final String key;
    public final int bit;
    public final int color;
    /** The Vault's own icon for this group. */
    public final ResourceLocation vaultIcon;
    /**
     * The Vault entity groups the dummy is a member of while this is on. For a
     * role, the first is the group that lists the role's mobs.
     */
    public final List<ResourceLocation> groups;

    DummyType(String key, int color, String vaultIcon, String... groups) {
        this.key = key;
        this.bit = 1 << this.ordinal();
        this.color = color;
        this.vaultIcon = new ResourceLocation("the_vault", "textures/gui/mob_groups/" + vaultIcon + ".png");
        List<ResourceLocation> ids = new ArrayList<>();
        for (String group : groups) {
            ids.add(new ResourceLocation("the_vault", group));
        }
        this.groups = List.copyOf(ids);
    }

    public boolean isRole() {
        return (ROLE_MASK & this.bit) != 0;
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

    /** The role set in the mask, or null. */
    public static DummyType roleOf(int mask) {
        for (DummyType type : ROLES) {
            if (type.in(mask)) {
                return type;
            }
        }
        return null;
    }

    /**
     * Drops unknown bits (including the types of older versions) and keeps a
     * single role, the lowest set.
     */
    public static int sanitize(int mask) {
        mask &= ALL_MASK;
        int roles = mask & ROLE_MASK;
        return Integer.bitCount(roles) > 1 ? (mask & ~ROLE_MASK) | Integer.lowestOneBit(roles) : mask;
    }

    /** The mask after clicking a type: toggles it, keeping one role. */
    public static int toggle(int mask, DummyType type) {
        if (type.in(mask)) {
            return mask & ~type.bit;
        }
        if (type.isRole()) {
            mask &= ~ROLE_MASK;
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
