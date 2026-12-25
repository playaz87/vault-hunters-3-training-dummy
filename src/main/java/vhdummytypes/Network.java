package vhdummytypes;

import iskallia.vault.entity.dummy.TrainingDummyEntity;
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
    private static final String PROTOCOL = "1";
    /** How far a player may be from a dummy and still change it. */
    private static final double MAX_DISTANCE_SQR = 8.0D * 8.0D;

    // Either side may be missing the mod: nobody is refused a connection.
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(VhDummyTypes.MOD_ID, "main"), () -> PROTOCOL, version -> true, version -> true);

    private Network() {
    }

    public static void register() {
        CHANNEL.messageBuilder(DummyState.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DummyState::write).decoder(DummyState::new).consumer(DummyState::handle).add();
        CHANNEL.messageBuilder(SetTypes.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SetTypes::write).decoder(SetTypes::new).consumer(SetTypes::handle).add();
    }

    public static boolean clientHasMod(ServerPlayer player) {
        return CHANNEL.isRemotePresent(player.connection.connection);
    }

    public static void openScreen(ServerPlayer player, TrainingDummyEntity dummy) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new DummyState(dummy.getId(), DummyTypes.getMask(dummy), true));
    }

    public static void syncTo(ServerPlayer player, TrainingDummyEntity dummy) {
        if (clientHasMod(player)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new DummyState(dummy.getId(), DummyTypes.getMask(dummy), false));
        }
    }

    public static void syncToTrackers(TrainingDummyEntity dummy) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> dummy),
                new DummyState(dummy.getId(), DummyTypes.getMask(dummy), false));
    }

    /** Server to client: a dummy's mob types, optionally opening the selector. */
    public record DummyState(int entityId, int mask, boolean openScreen) {
        DummyState(FriendlyByteBuf buffer) {
            this(buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(this.entityId);
            buffer.writeVarInt(this.mask);
            buffer.writeBoolean(this.openScreen);
        }

        boolean handle(Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> ClientHooks.onDummyState(this.entityId, this.mask, this.openScreen)));
            return true;
        }
    }

    /** Client to server: the mob types picked in the selector. */
    public record SetTypes(int entityId, int mask) {
        SetTypes(FriendlyByteBuf buffer) {
            this(buffer.readVarInt(), buffer.readVarInt());
        }

        void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(this.entityId);
            buffer.writeVarInt(this.mask);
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
                    DummyTypes.setMask(dummy, this.mask);
                    syncToTrackers(dummy);
                }
            });
            return true;
        }
    }
}
