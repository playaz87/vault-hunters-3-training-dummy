package vhdummytypes.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import iskallia.vault.entity.dummy.TrainingDummyEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import vhdummytypes.DummyType;
import vhdummytypes.DummyTypes;
import vhdummytypes.Network;

/** The mob type selector opened by right-clicking a Vault Dummy. */
public class DummyTypeScreen extends Screen {
    private static final int PANEL_WIDTH = 244;
    private static final int GAP = 4;
    private static final int ROW = 22;
    private static final int PADDING = 8;
    private static final double MAX_DISTANCE_SQR = 8.0D * 8.0D;

    private final TrainingDummyEntity dummy;
    private final List<TypeButton> typeButtons = new ArrayList<>();
    private int mask;
    private int left;
    private int top;
    private int groupsHeaderY;
    private int creatureHeaderY;
    private int statusY;
    private int bottom;

    public DummyTypeScreen(TrainingDummyEntity dummy) {
        super(new TranslatableComponent("vhdummytypes.screen.title"));
        this.dummy = dummy;
        this.mask = DummyTypes.getMask(dummy);
    }

    public boolean isFor(TrainingDummyEntity other) {
        return this.dummy == other;
    }

    /** Someone else changed the same dummy while this was open. */
    public void onServerMask(int serverMask) {
        this.mask = serverMask;
    }

    @Override
    protected void init() {
        this.typeButtons.clear();
        List<DummyType> groups = new ArrayList<>();
        List<DummyType> creatures = new ArrayList<>();
        for (DummyType type : DummyType.values()) {
            (type.isCreatureType() ? creatures : groups).add(type);
        }

        int groupRows = (groups.size() + 1) / 2;
        int height = 14 + 12 + groupRows * ROW + 4 + 12 + ROW + 2 + 12 + 6 + 20;
        this.left = (this.width - PANEL_WIDTH) / 2;
        this.top = Math.max(PADDING + 2, (this.height - height) / 2);

        int y = this.top + 14;
        this.groupsHeaderY = y;
        y += 12;
        int half = (PANEL_WIDTH - GAP) / 2;
        for (int i = 0; i < groups.size(); i++) {
            int x = this.left + (i % 2) * (half + GAP);
            this.addType(groups.get(i), x, y + (i / 2) * ROW, half);
        }
        y += groupRows * ROW + 4;

        this.creatureHeaderY = y;
        y += 12;
        int third = (PANEL_WIDTH - GAP * (creatures.size() - 1)) / creatures.size();
        for (int i = 0; i < creatures.size(); i++) {
            this.addType(creatures.get(i), this.left + i * (third + GAP), y, third);
        }
        y += ROW + 2;

        this.statusY = y;
        y += 12 + 6;
        this.addRenderableWidget(new Button(this.left, y, half, 20,
                new TranslatableComponent("vhdummytypes.screen.clear"), button -> this.apply(0)));
        this.addRenderableWidget(new Button(this.left + half + GAP, y, half, 20, CommonComponents.GUI_DONE,
                button -> this.onClose()));
        this.bottom = y + 20;
    }

    private void addType(DummyType type, int x, int y, int width) {
        TypeButton button = new TypeButton(type, x, y, width);
        this.typeButtons.add(button);
        this.addRenderableWidget(button);
    }

    private void apply(int newMask) {
        this.mask = DummyType.sanitize(newMask);
        DummyTypes.setMask(this.dummy, this.mask);
        Network.CHANNEL.sendToServer(new Network.SetTypes(this.dummy.getId(), this.mask));
    }

    @Override
    public void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!this.dummy.isAlive() || minecraft.player == null
                || minecraft.player.distanceToSqr(this.dummy) > MAX_DISTANCE_SQR) {
            this.onClose();
        }
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(poseStack);
        int x0 = this.left - PADDING;
        int y0 = this.top - PADDING;
        int x1 = this.left + PANEL_WIDTH + PADDING;
        int y1 = this.bottom + PADDING;
        fill(poseStack, x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xFF000000);
        fill(poseStack, x0, y0, x1, y1, 0xFF1E1E22);

        int centre = this.left + PANEL_WIDTH / 2;
        drawCenteredString(poseStack, this.font, this.title, centre, this.top, 0xFFFFFF);
        this.font.draw(poseStack, new TranslatableComponent("vhdummytypes.screen.groups"), this.left,
                this.groupsHeaderY, 0xA0A0A0);
        this.font.draw(poseStack, new TranslatableComponent("vhdummytypes.screen.creature"), this.left,
                this.creatureHeaderY, 0xA0A0A0);

        Component status = this.mask == 0 ? new TranslatableComponent("vhdummytypes.screen.plain")
                : new TranslatableComponent("vhdummytypes.screen.counts_as", DummyType.describe(this.mask));
        // A long list of types is cut to the panel rather than spilling out.
        this.font.draw(poseStack, this.font.split(status, PANEL_WIDTH).get(0), this.left, this.statusY, 0xA0A0A0);

        super.render(poseStack, mouseX, mouseY, partialTick);

        for (TypeButton button : this.typeButtons) {
            if (button.isHoveredOrFocused() && button.isMouseOver(mouseX, mouseY)) {
                this.renderTooltip(poseStack, this.font.split(button.type.description(), 190), mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static ItemStack itemIcon(DummyType type) {
        return switch (type) {
            case NETHER -> new ItemStack(Items.NETHERRACK);
            case UNDEAD -> new ItemStack(Items.ROTTEN_FLESH);
            case ARTHROPOD -> new ItemStack(Items.SPIDER_EYE);
            default -> new ItemStack(Items.ARMOR_STAND);
        };
    }

    /** A toggle: icon, name, and a box that fills when the type is on. */
    private class TypeButton extends Button {
        private final DummyType type;
        private final ItemStack item;

        TypeButton(DummyType type, int x, int y, int width) {
            super(x, y, width, 20, type.label(), button -> {
            });
            this.type = type;
            this.item = type.vaultIcon == null ? itemIcon(type) : ItemStack.EMPTY;
        }

        @Override
        public void onPress() {
            DummyTypeScreen.this.apply(DummyType.toggle(DummyTypeScreen.this.mask, this.type));
        }

        @Override
        public void renderButton(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
            boolean on = this.type.in(DummyTypeScreen.this.mask);
            boolean hovered = this.isHoveredOrFocused();
            int x1 = this.x + this.width;
            int y1 = this.y + this.height;
            int border = on ? 0xFF000000 | this.type.color : hovered ? 0xFFB0B0B0 : 0xFF55555A;
            int inside = on ? 0xFF2F3A30 : hovered ? 0xFF3A3A40 : 0xFF2A2A2E;
            fill(poseStack, this.x, this.y, x1, y1, border);
            fill(poseStack, this.x + 1, this.y + 1, x1 - 1, y1 - 1, inside);

            if (this.type.vaultIcon != null) {
                RenderSystem.setShader(GameRenderer::getPositionTexShader);
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                RenderSystem.setShaderTexture(0, this.type.vaultIcon);
                RenderSystem.enableBlend();
                blit(poseStack, this.x + 3, this.y + 2, 0.0F, 0.0F, 16, 16, 16, 16);
            } else {
                Minecraft.getInstance().getItemRenderer().renderGuiItem(this.item, this.x + 3, this.y + 2);
            }

            DummyTypeScreen.this.font.draw(poseStack, this.getMessage(), this.x + 23, this.y + 6,
                    on ? this.type.color : 0xC8C8C8);

            int box = 8;
            int bx = x1 - box - 5;
            int by = this.y + (this.height - box) / 2;
            fill(poseStack, bx, by, bx + box, by + box, on ? 0xFF000000 | this.type.color : 0xFF77777C);
            if (!on) {
                fill(poseStack, bx + 1, by + 1, bx + box - 1, by + box - 1, 0xFF1E1E22);
            }
        }
    }
}
