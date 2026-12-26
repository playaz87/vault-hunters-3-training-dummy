package vhdummytypes;

import iskallia.vault.entity.dummy.TrainingDummyEntity;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import vhdummytypes.client.ClientHooks;

public final class DummyEvents {
    private DummyEvents() {
    }

    /**
     * Right-clicking a dummy opens the mob type selector. The dummy's own
     * gestures are left alone: sneaking (pick up), spawn eggs (appearance) and
     * name tags.
     */
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof TrainingDummyEntity dummy) || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack held = event.getItemStack();
        if (player.isShiftKeyDown() || player.isSpectator() || held.getItem() instanceof SpawnEggItem
                || held.is(Items.NAME_TAG)) {
            return;
        }

        if (player.level.isClientSide) {
            // Without the mod on the server nothing would answer; say so and
            // let the click through untouched.
            Boolean serverHasMod = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> ClientHooks::checkServerHasMod);
            if (!Boolean.TRUE.equals(serverHasMod)) {
                return;
            }
        } else if (player instanceof ServerPlayer serverPlayer) {
            if (Network.clientHasMod(serverPlayer)) {
                Network.openScreen(serverPlayer, dummy);
            } else {
                cycle(serverPlayer, dummy);
            }
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(player.level.isClientSide));
    }

    /** For a player without the mod: each click steps to the next mob type, then back to none. */
    private static void cycle(ServerPlayer player, TrainingDummyEntity dummy) {
        DummyType role = DummyType.roleOf(DummyTypes.getMask(dummy));
        int index = role == null ? 0 : DummyType.ROLES.indexOf(role) + 1;
        DummyType next = index < DummyType.ROLES.size() ? DummyType.ROLES.get(index) : null;
        int champion = DummyTypes.getMask(dummy) & DummyType.CHAMPION.bit;
        DummyTypes.apply(dummy, (next == null ? 0 : next.bit) | champion, "", false);
        Network.syncToTrackers(dummy);
        String name = next == null ? "none" : next.name().toLowerCase();
        player.displayClientMessage(new TextComponent("Dummy mob type: " + name), true);
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof TrainingDummyEntity dummy && event.getPlayer() instanceof ServerPlayer player
                && !DummyTypes.isPlain(dummy)) {
            Network.syncTo(player, dummy);
        }
    }
}
