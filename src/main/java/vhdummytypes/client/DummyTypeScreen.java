package vhdummytypes.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import iskallia.vault.entity.dummy.TrainingDummyEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import vhdummytypes.DummyType;
import vhdummytypes.DummyTypes;
import vhdummytypes.Network;

/**
 * The selector opened by right-clicking a Vault Dummy: its mob type on the
 * left, and on the right the mobs of that type to make it look like.
 */
public class DummyTypeScreen extends Screen {
    private static final int LEFT_WIDTH = 118;
    private static final int LIST_WIDTH = 206;
    private static final int GAP = 6;
    private static final int PANEL_WIDTH = LEFT_WIDTH + GAP + LIST_WIDTH;
    private static final int ROW = 21;
    private static final int LIST_ROW = 12;
    private static final int PADDING = 8;
    private static final int BABY_COLOR = 0xFFB7E0;
    private static final double MAX_DISTANCE_SQR = 8.0D * 8.0D;

    private final TrainingDummyEntity dummy;
    private final Map<DummyType, List<Network.MobEntry>> pools;
    private final List<Toggle> toggles = new ArrayList<>();
    private int mask;
    private String mob;
    private boolean baby;
    private int scroll;

    private int left;
    private int top;
    private int groupsHeaderY;
    private int extrasHeaderY;
    private int listX;
    private int listY;
    private int listRows;
    private int statusY;
    private int bottom;

    public DummyTypeScreen(TrainingDummyEntity dummy, Map<DummyType, List<Network.MobEntry>> pools) {
        super(new TranslatableComponent("vhdummytypes.screen.title"));
        this.dummy = dummy;
        this.pools = pools;
        this.mask = DummyTypes.getMask(dummy);
        this.mob = DummyTypes.getMob(dummy);
        this.baby = DummyTypes.isBaby(dummy);
    }

    public boolean isFor(TrainingDummyEntity other) {
        return this.dummy == other;
    }

    /** What the server settled on, after this or another player changed the dummy. */
    public void onServerState(Network.DummyState state) {
        this.mask = state.mask();
        this.mob = state.mob();
        this.baby = state.baby();
        this.clampScroll();
    }

    private List<Network.MobEntry> pool() {
        DummyType role = DummyType.roleOf(this.mask);
        return role == null ? List.of() : this.pools.getOrDefault(role, List.of());
    }

    @Nullable
    private Network.MobEntry selected() {
        for (Network.MobEntry entry : this.pool()) {
            if (entry.id().toString().equals(this.mob)) {
                return entry;
            }
        }
        return null;
    }

    @Override
    protected void init() {
        this.toggles.clear();
        int columnHeight = 11 + DummyType.ROLES.size() * ROW + 3 + 11 + 2 * ROW;
        int height = 14 + columnHeight + 4 + 12 + 4 + 20;
        this.left = (this.width - PANEL_WIDTH) / 2;
        this.top = Math.max(PADDING + 2, (this.height - height) / 2);

        int y = this.top + 14;
        this.groupsHeaderY = y;
        this.listX = this.left + LEFT_WIDTH + GAP;
        this.listY = y + 11;
        this.listRows = (columnHeight - 11) / LIST_ROW;
        y += 11;
        for (DummyType role : DummyType.ROLES) {
            this.addToggle(new Toggle(this.left, y, role.label(), role.color, role.vaultIcon,
                    () -> role.in(this.mask), () -> true, () -> this.pick(DummyType.toggle(this.mask, role)),
                    role::description));
            y += ROW;
        }
        y += 3;
        this.extrasHeaderY = y;
        y += 11;
        DummyType champion = DummyType.CHAMPION;
        this.addToggle(new Toggle(this.left, y, champion.label(), champion.color, champion.vaultIcon,
                () -> champion.in(this.mask), () -> true,
                () -> this.send(DummyType.toggle(this.mask, champion), this.mob, this.baby),
                champion::description));
        y += ROW;
        this.addToggle(new Toggle(this.left, y, new TranslatableComponent("vhdummytypes.screen.baby"), BABY_COLOR,
                null, () -> this.baby, () -> {
                    Network.MobEntry entry = this.selected();
                    return entry != null && entry.canBaby();
                }, () -> this.send(this.mask, this.mob, !this.baby),
                () -> new TranslatableComponent(this.selected() != null && this.selected().canBaby()
                        ? "vhdummytypes.screen.baby.desc" : "vhdummytypes.screen.baby.unavailable")));
        y += ROW;

        y += 4;
        this.statusY = y;
        y += 12 + 4;
        int half = (PANEL_WIDTH - GAP) / 2;
        this.addRenderableWidget(new Button(this.left, y, half, 20,
                new TranslatableComponent("vhdummytypes.screen.clear"), button -> this.send(0, "", false)));
        this.addRenderableWidget(new Button(this.left + half + GAP, y, half, 20, CommonComponents.GUI_DONE,
                button -> this.onClose()));
        this.bottom = y + 20;
        this.clampScroll();
    }

    private void addToggle(Toggle toggle) {
        this.toggles.add(toggle);
        this.addRenderableWidget(toggle);
    }

    /** A mob type was clicked: a mob picked from another type's list no longer applies. */
    private void pick(int newMask) {
        DummyType role = DummyType.roleOf(newMask);
        boolean keep = false;
        if (role != null) {
            for (Network.MobEntry entry : this.pools.getOrDefault(role, List.of())) {
                keep |= entry.id().toString().equals(this.mob);
            }
        }
        this.scroll = 0;
        this.send(newMask, keep ? this.mob : "", keep && this.baby);
    }

    private void send(int newMask, String newMob, boolean newBaby) {
        this.mask = DummyType.sanitize(newMask);
        this.mob = newMob;
        Network.MobEntry entry = this.selected();
        if (entry == null) {
            this.mob = "";
        }
        this.baby = newBaby && entry != null && entry.canBaby();
        this.clampScroll();
        // Shown at once; the server's answer follows and is what counts.
        DummyTypes.store(this.dummy, this.mask, this.mob, this.baby);
        Network.CHANNEL.sendToServer(new Network.SetState(this.dummy.getId(), this.mask, this.mob, this.baby));
    }

    private void clampScroll() {
        this.scroll = Mth.clamp(this.scroll, 0, Math.max(0, this.pool().size() - this.listRows));
    }

    private int rowAt(double mouseX, double mouseY) {
        if (mouseX < this.listX || mouseX >= this.listX + LIST_WIDTH - 4 || mouseY < this.listY) {
            return -1;
        }
        int row = (int) ((mouseY - this.listY) / LIST_ROW);
        int index = this.scroll + row;
        return row < this.listRows && index < this.pool().size() ? index : -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int index = button == 0 ? this.rowAt(mouseX, mouseY) : -1;
        if (index >= 0) {
            Network.MobEntry entry = this.pool().get(index);
            boolean wasSelected = entry.id().toString().equals(this.mob);
            // Clicking the picked mob again unpicks it.
            this.send(this.mask, wasSelected ? "" : entry.id().toString(), !wasSelected && this.baby);
            Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance
                    .forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX >= this.listX && mouseX < this.listX + LIST_WIDTH && mouseY >= this.listY
                && mouseY < this.listY + this.listRows * LIST_ROW) {
            this.scroll -= (int) Math.signum(delta) * 3;
            this.clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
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

        drawCenteredString(poseStack, this.font, this.title, this.left + PANEL_WIDTH / 2, this.top, 0xFFFFFF);
        this.font.draw(poseStack, new TranslatableComponent("vhdummytypes.screen.groups"), this.left,
                this.groupsHeaderY, 0xA0A0A0);
        this.font.draw(poseStack, new TranslatableComponent("vhdummytypes.screen.extras"), this.left,
                this.extrasHeaderY, 0xA0A0A0);
        this.font.draw(poseStack, new TranslatableComponent("vhdummytypes.screen.mobs"), this.listX,
                this.groupsHeaderY, 0xA0A0A0);

        int hoveredRow = this.rowAt(mouseX, mouseY);
        this.renderList(poseStack, hoveredRow);

        MutableComponent status = this.mask == 0 ? new TranslatableComponent("vhdummytypes.screen.plain")
                : new TranslatableComponent("vhdummytypes.screen.counts_as", DummyType.describe(this.mask));
        Network.MobEntry entry = this.selected();
        if (entry != null) {
            status.append(new TextComponent("  \u00B7  ")).append(new TranslatableComponent(
                    this.baby ? "vhdummytypes.tooltip.mob.baby" : "vhdummytypes.tooltip.mob",
                    ClientHooks.mobName(this.mob)));
            if (entry.armor() > 0.0F) {
                status.append(new TextComponent(", ")).append(
                        new TranslatableComponent("vhdummytypes.screen.armor", number(entry.armor())));
            }
        }
        // A long line is cut to the panel rather than spilling out.
        this.font.draw(poseStack, this.font.split(status, PANEL_WIDTH).get(0), this.left, this.statusY, 0xA0A0A0);

        super.render(poseStack, mouseX, mouseY, partialTick);

        for (Toggle toggle : this.toggles) {
            if (toggle.isMouseOver(mouseX, mouseY)) {
                this.renderTooltip(poseStack, this.font.split(toggle.tooltip.get(), 190), mouseX, mouseY);
            }
        }
        if (hoveredRow >= 0) {
            Network.MobEntry hovered = this.pool().get(hoveredRow);
            List<Component> lines = new ArrayList<>();
            lines.add(ClientHooks.mobName(hovered.id().toString()));
            lines.add(new TextComponent(hovered.id().toString()).withStyle(ChatFormatting.DARK_GRAY));
            lines.add((hovered.armor() > 0.0F
                    ? new TranslatableComponent("vhdummytypes.screen.mob.tooltip.armor", number(hovered.armor()))
                    : new TranslatableComponent("vhdummytypes.screen.mob.tooltip.no_armor"))
                    .withStyle(ChatFormatting.GRAY));
            if (hovered.canBaby()) {
                lines.add(new TranslatableComponent("vhdummytypes.screen.mob.tooltip.baby")
                        .withStyle(ChatFormatting.GRAY));
            }
            this.renderComponentTooltip(poseStack, lines, mouseX, mouseY);
        }
    }

    private void renderList(PoseStack poseStack, int hoveredRow) {
        int listHeight = this.listRows * LIST_ROW;
        fill(poseStack, this.listX - 1, this.listY - 1, this.listX + LIST_WIDTH + 1, this.listY + listHeight + 1,
                0xFF55555A);
        fill(poseStack, this.listX, this.listY, this.listX + LIST_WIDTH, this.listY + listHeight, 0xFF141416);

        List<Network.MobEntry> pool = this.pool();
        if (pool.isEmpty()) {
            Component hint = new TranslatableComponent(DummyType.roleOf(this.mask) == null
                    ? "vhdummytypes.screen.mobs.pick_type" : "vhdummytypes.screen.mobs.empty");
            drawCenteredString(poseStack, this.font, hint, this.listX + LIST_WIDTH / 2,
                    this.listY + listHeight / 2 - 4, 0x808080);
            return;
        }

        int rowWidth = LIST_WIDTH - 4;
        for (int row = 0; row < this.listRows && this.scroll + row < pool.size(); row++) {
            int index = this.scroll + row;
            Network.MobEntry entry = pool.get(index);
            int y = this.listY + row * LIST_ROW;
            boolean picked = entry.id().toString().equals(this.mob);
            if (picked) {
                fill(poseStack, this.listX, y, this.listX + rowWidth, y + LIST_ROW, 0xFF2F3A30);
            } else if (index == hoveredRow) {
                fill(poseStack, this.listX, y, this.listX + rowWidth, y + LIST_ROW, 0xFF2A2A2E);
            }

            int right = this.listX + rowWidth - 3;
            if (entry.armor() > 0.0F) {
                String armor = new TranslatableComponent("vhdummytypes.screen.armor", number(entry.armor()))
                        .getString();
                right -= this.font.width(armor);
                this.font.draw(poseStack, armor, right, y + 2, 0x8FA8C8);
                right -= 4;
            }
            // The name, then the mob's id: tiers of one mob often share a name.
            int x = this.listX + 3;
            String name = this.font.plainSubstrByWidth(ClientHooks.mobName(entry.id().toString()).getString(),
                    Math.max(0, right - x));
            this.font.draw(poseStack, name, x, y + 2, picked ? 0xFFFFFF : 0xC8C8C8);
            x += this.font.width(name) + 5;
            String id = this.font.plainSubstrByWidth(entry.id().getPath(), Math.max(0, right - x));
            this.font.draw(poseStack, id, x, y + 2, 0x6A6A70);
        }

        if (pool.size() > this.listRows) {
            int barX = this.listX + LIST_WIDTH - 3;
            int barHeight = Math.max(8, listHeight * this.listRows / pool.size());
            int barY = this.listY + (listHeight - barHeight) * this.scroll / (pool.size() - this.listRows);
            fill(poseStack, barX, this.listY, barX + 3, this.listY + listHeight, 0xFF2A2A2E);
            fill(poseStack, barX, barY, barX + 3, barY + barHeight, 0xFF8A8A90);
        }
    }

    private static String number(float value) {
        return value == Math.round(value) ? Integer.toString(Math.round(value)) : String.format("%.1f", value);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** A toggle: icon, name, and a box that fills when it is on. */
    private class Toggle extends Button {
        private final int color;
        @Nullable
        private final ResourceLocation icon;
        private final BooleanSupplier on;
        private final BooleanSupplier available;
        private final Runnable action;
        private final java.util.function.Supplier<Component> tooltip;

        Toggle(int x, int y, Component label, int color, @Nullable ResourceLocation icon, BooleanSupplier on,
                BooleanSupplier available, Runnable action, java.util.function.Supplier<Component> tooltip) {
            super(x, y, LEFT_WIDTH, 20, label, button -> {
            });
            this.color = color;
            this.icon = icon;
            this.on = on;
            this.available = available;
            this.action = action;
            this.tooltip = tooltip;
        }

        @Override
        public void onPress() {
            if (this.available.getAsBoolean()) {
                this.action.run();
            }
        }

        @Override
        public void renderButton(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
            boolean usable = this.available.getAsBoolean();
            boolean isOn = usable && this.on.getAsBoolean();
            boolean hovered = usable && this.isHoveredOrFocused();
            int x1 = this.x + this.width;
            int y1 = this.y + this.height;
            int border = isOn ? 0xFF000000 | this.color : hovered ? 0xFFB0B0B0 : usable ? 0xFF55555A : 0xFF3A3A3E;
            int inside = isOn ? 0xFF2F3A30 : hovered ? 0xFF3A3A40 : usable ? 0xFF2A2A2E : 0xFF222225;
            fill(poseStack, this.x, this.y, x1, y1, border);
            fill(poseStack, this.x + 1, this.y + 1, x1 - 1, y1 - 1, inside);

            int textX = this.x + 6;
            if (this.icon != null) {
                RenderSystem.setShader(GameRenderer::getPositionTexShader);
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                RenderSystem.setShaderTexture(0, this.icon);
                RenderSystem.enableBlend();
                blit(poseStack, this.x + 3, this.y + 2, 0.0F, 0.0F, 16, 16, 16, 16);
                textX = this.x + 23;
            }
            DummyTypeScreen.this.font.draw(poseStack, this.getMessage(), textX, this.y + 6,
                    isOn ? this.color : usable ? 0xC8C8C8 : 0x606064);

            int box = 8;
            int bx = x1 - box - 5;
            int by = this.y + (this.height - box) / 2;
            fill(poseStack, bx, by, bx + box, by + box, isOn ? 0xFF000000 | this.color : usable ? 0xFF77777C
                    : 0xFF46464A);
            if (!isOn) {
                fill(poseStack, bx + 1, by + 1, bx + box - 1, by + box - 1, 0xFF1E1E22);
            }
        }
    }
}
