package vhdummytypes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Matrix4f;
import iskallia.vault.entity.dummy.TrainingDummyEntity;
import iskallia.vault.item.TrainingDummyItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderNameplateEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import vhdummytypes.DummyType;
import vhdummytypes.DummyTypes;
import vhdummytypes.Network;
import vhdummytypes.VhDummyTypes;

@Mod.EventBusSubscriber(modid = VhDummyTypes.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientHooks {
    /** The label above a dummy is only drawn this close. */
    private static final double LABEL_DISTANCE_SQR = 24.0D * 24.0D;

    private ClientHooks() {
    }

    public static void onDummyState(int entityId, int mask, boolean openScreen) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        Entity entity = minecraft.level.getEntity(entityId);
        if (!(entity instanceof TrainingDummyEntity dummy)) {
            return;
        }
        DummyTypes.setMask(dummy, mask);
        if (openScreen) {
            minecraft.setScreen(new DummyTypeScreen(dummy));
        } else if (minecraft.screen instanceof DummyTypeScreen screen && screen.isFor(dummy)) {
            screen.onServerMask(mask);
        }
    }

    /** True when the server will answer; otherwise tells the player why not. */
    public static boolean checkServerHasMod() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientPacketListener connection = minecraft.getConnection();
        if (connection != null && Network.CHANNEL.isRemotePresent(connection.getConnection())) {
            return true;
        }
        if (minecraft.player != null) {
            minecraft.player.displayClientMessage(new TranslatableComponent("vhdummytypes.message.no_server"), true);
        }
        return false;
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof TrainingDummyItem)) {
            return;
        }
        int mask = DummyTypes.readFromStack(event.getItemStack());
        if (mask != 0) {
            event.getToolTip().add(new TranslatableComponent("vhdummytypes.tooltip.types", DummyType.describe(mask))
                    .withStyle(ChatFormatting.GRAY));
        }
        event.getToolTip().add(new TranslatableComponent("vhdummytypes.tooltip.hint").withStyle(ChatFormatting.GRAY));
    }

    /** Draws the dummy's mob types above it, over its name if it has one. */
    @SubscribeEvent
    public static void onNameplate(RenderNameplateEvent event) {
        if (!(event.getEntity() instanceof TrainingDummyEntity dummy)) {
            return;
        }
        int mask = DummyTypes.getMask(dummy);
        Minecraft minecraft = Minecraft.getInstance();
        if (mask == 0 || minecraft.getEntityRenderDispatcher().distanceToSqr(dummy) > LABEL_DISTANCE_SQR) {
            return;
        }

        Component text = DummyType.describe(mask);
        boolean nameShown = dummy.hasCustomName() && dummy.shouldShowName();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(0.0D, dummy.getBbHeight() + 0.5D + (nameShown ? 0.27D : 0.0D), 0.0D);
        poseStack.mulPose(minecraft.getEntityRenderDispatcher().cameraOrientation());
        poseStack.scale(-0.025F, -0.025F, 0.025F);
        Matrix4f matrix = poseStack.last().pose();
        int background = (int) (minecraft.options.getBackgroundOpacity(0.25F) * 255.0F) << 24;
        float x = -minecraft.font.width(text) / 2.0F;
        minecraft.font.drawInBatch(text, x, 0.0F, 0xFFFFFFFF, false, matrix, event.getMultiBufferSource(), false,
                background, event.getPackedLight());
        poseStack.popPose();
    }
}
