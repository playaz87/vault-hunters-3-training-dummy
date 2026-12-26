package vhdummytypes;

import iskallia.vault.entity.dummy.TrainingDummyEntity;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import vhdummytypes.client.ClientHooks;

public final class Network {
    private static final String PROTOCOL = "2";
    /** How far a player may be from a dummy and still change it. */
    private static final double MAX_DISTANCE_SQR = 8.0D * 8.0D;
    private static final int MAX_ID_LENGTH = 256;

    // Either side may be missing the mod: nobody is refused a connection. The
    // channel is named for its protocol, so a side with an older version of
    // the mod is treated as not having it instead of being sent packets it
    // would misread.
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(VhDummyTypes.MOD_ID, "v" + PROTOCOL), () -> PROTOCOL, version -> true,
            version -> true);

    private Network() {
    }

    public static void register() {
        CHANNEL.messageBuilder(DummyState.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DummyState::write).decoder(DummyState::new).consumer(DummyState::handle).add();
        CHANNEL.messageBuilder(SetState.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SetState::write).decoder(SetState::new).consumer(SetState::handle).add();
        CHANNEL.messageBuilder(OpenScreen.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenScreen::write).decoder(OpenScreen::new).consumer(OpenScreen::handle).add();
    }

    public static boolean clientHasMod(ServerPlayer player) {
        return CHANNEL.isRemotePresent(player.connection.connection);
    }

    private static DummyState stateOf(TrainingDummyEntity dummy) {
        return new DummyState(dummy.getId(), DummyTypes.getMask(dummy), DummyTypes.getMob(dummy),
                DummyTypes.isBaby(dummy));
    }

    public static void openScreen(ServerPlayer player, TrainingDummyEntity dummy) {
        List<List<MobEntry>> pools = new ArrayList<>();
        Map<DummyType, List<DummyMobs.Entry>> byRole = DummyMobs.pools(player.getLevel());
        for (DummyType role : DummyType.ROLES) {
            List<MobEntry> pool = new ArrayList<>();
            for (DummyMobs.Entry entry : byRole.getOrDefault(role, List.of())) {
                pool.add(new MobEntry(entry.id(), entry.armor(), entry.canBaby()));
            }
            pools.add(pool);
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenScreen(stateOf(dummy), pools));
    }

    public static void syncTo(ServerPlayer player, TrainingDummyEntity dummy) {
        if (clientHasMod(player)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), stateOf(dummy));
        }
    }

    public static void syncToTrackers(TrainingDummyEntity dummy) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> dummy), stateOf(dummy));
    }

    /** A mob of a role, as the selector lists it. */
    public record MobEntry(ResourceLocation id, float armor, boolean canBaby) {
    }

    /** Server to client: what a dummy stands in for. */
    public record DummyState(int entityId, int mask, String mob, boolean baby) {
        DummyState(FriendlyByteBuf buffer) {
            this(buffer.readVarInt(), buffer.readVarInt(), buffer.readUtf(MAX_ID_LENGTH), buffer.readBoolean());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(this.entityId);
            buffer.writeVarInt(this.mask);
            buffer.writeUtf(this.mob, MAX_ID_LENGTH);
            buffer.writeBoolean(this.baby);
        }

        boolean handle(Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> ClientHooks.onDummyState(this)));
            return true;
        }
    }

    /** Server to client: open the selector, with each role's mobs in the order of DummyType.ROLES. */
    public record OpenScreen(DummyState state, List<List<MobEntry>> pools) {
        OpenScreen(FriendlyByteBuf buffer) {
            this(new DummyState(buffer), buffer.readList(pool -> pool.readList(
                    entry -> new MobEntry(entry.readResourceLocation(), entry.readFloat(), entry.readBoolean()))));
        }

        void write(FriendlyByteBuf buffer) {
            this.state.write(buffer);
            buffer.writeCollection(this.pools, (pool, entries) -> pool.writeCollection(entries, (out, entry) -> {
                out.writeResourceLocation(entry.id());
                out.writeFloat(entry.armor());
                out.writeBoolean(entry.canBaby());
            }));
        }

        public Map<DummyType, List<MobEntry>> byRole() {
            Map<DummyType, List<MobEntry>> byRole = new EnumMap<>(DummyType.class);
            for (int i = 0; i < DummyType.ROLES.size() && i < this.pools.size(); i++) {
                byRole.put(DummyType.ROLES.get(i), this.pools.get(i));
            }
            return byRole;
        }

        boolean handle(Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> ClientHooks.onOpenScreen(this)));
            return true;
        }
    }

    /** Client to server: what was picked in the selector. */
    public record SetState(int entityId, int mask, String mob, boolean baby) {
        SetState(FriendlyByteBuf buffer) {
            this(buffer.readVarInt(), buffer.readVarInt(), buffer.readUtf(MAX_ID_LENGTH), buffer.readBoolean());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(this.entityId);
            buffer.writeVarInt(this.mask);
            buffer.writeUtf(this.mob, MAX_ID_LENGTH);
            buffer.writeBoolean(this.baby);
        }

        boolean handle(Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player == null || player.isSpectator()) {
                    return;
                }
                Entity entity = player.getLevel().getEntity(this.entityId);
                if (entity instanceof TrainingDummyEntity dummy && dummy.isAlive()
                        && player.distanceToSqr(dummy) <= MAX_DISTANCE_SQR) {
                    DummyTypes.apply(dummy, this.mask, this.mob, this.baby);
                    syncToTrackers(dummy);
                }
            });
            return true;
        }
    }
}
