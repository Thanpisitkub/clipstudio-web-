package com.fantasyclasses.client.hud;

import com.fantasyclasses.FantasyClasses;
import com.fantasyclasses.client.ClientState;
import com.fantasyclasses.client.Keys;
import com.fantasyclasses.client.ui.Ui;
import com.fantasyclasses.config.FcConfig;
import com.fantasyclasses.core.ClassType;
import com.fantasyclasses.core.Lang;
import com.fantasyclasses.core.SkillType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.List;

/**
 * The 6-slot skill bar. It looks like a piece of the vanilla hotbar, has the same height and sits right next to it
 * (on the other side for left-handed players or when there is no room). Small key labels float above the slots.
 * There are no energy / mana bars: skills only use a cooldown.
 */
public final class SkillBarOverlay implements IGuiOverlay {
    private static final ResourceLocation WIDGETS = new ResourceLocation("textures/gui/widgets.png");
    public static final int SLOT = 20;
    public static final int HEIGHT = 22;
    private static int errors;

    /** where the bar was drawn in the last frame (used by the settings window and the screenshot tool) */
    public static int lastX, lastY, lastW, lastH;

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int sw, int sh) {
        if (errors > 5) return;
        try {
            draw(g, sw, sh);
        } catch (Throwable t) {
            if (errors++ < 3) FantasyClasses.LOGGER.error("Skill bar failed to draw", t);
        }
    }

    private static void draw(GuiGraphics g, int sw, int sh) {
        if (!FcConfig.CLIENT.hudEnabled.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) return;
        Font f = mc.font;
        ClassType c = ClientState.type();
        double scale = FcConfig.CLIENT.hudScale.get();
        boolean hideEmpty = FcConfig.CLIENT.hideEmptySlots.get();

        int slots = 6;
        if (c != null && hideEmpty) slots = Math.max(1, c.actives().size());
        int barW = slots * SLOT + 2;
        int shownW = (int) Math.round(barW * scale);
        int shownH = (int) Math.round(HEIGHT * scale);

        // beside the hotbar: the side without the off-hand slot, the other one when there is no room
        boolean leftHanded = mc.options.mainHand().get() == HumanoidArm.LEFT;
        int right = sw / 2 + 91 + 4;
        int left = sw / 2 - 91 - 4 - shownW;
        int x = leftHanded ? left : right;
        if (x + shownW > sw - 2) x = left;
        if (x < 2) x = Math.max(2, sw - shownW - 2);
        int y = sh - shownH;
        x += FcConfig.CLIENT.hudOffsetX.get();
        y += FcConfig.CLIENT.hudOffsetY.get();
        lastX = x;
        lastY = y;
        lastW = shownW;
        lastH = shownH;

        if (c == null) {
            if (ClientState.synced) hint(g, f, x, y, shownH);
            return;
        }

        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale((float) scale, (float) scale, 1.0F);

        // background made of the vanilla hotbar texture (slots 20 px apart, 1 px frame)
        int bodyW = slots * SLOT + 1;
        g.blit(WIDGETS, 0, 0, 0, 0, bodyW, HEIGHT);
        g.blit(WIDGETS, bodyW, 0, 181, 0, 1, HEIGHT);

        boolean labels = FcConfig.CLIENT.showKeyLabels.get();
        for (int i = 0; i < slots; i++) {
            SkillType s = c.activeAt(i);
            int sx = 3 + i * SLOT;
            int sy = 3;
            if (s == null) continue;
            boolean locked = !ClientState.unlocked(s);
            Ui.skillIcon(g, s, sx, sy, 16, locked);
            int left2 = ClientState.cooldownLeft(i);
            if (locked) {
                Ui.small(g, f, "Lv." + s.unlock, sx + 1, sy + 5, 0.7F, 0xFFFFD0D0);
            } else if (left2 > 0) {
                int total = Math.max(left2, ClientState.cdTotal[i] <= 0 ? ClientState.expectedCooldown(s) : ClientState.cdTotal[i]);
                int cover = Math.min(16, (int) Math.ceil(16.0 * left2 / total));
                g.fill(sx, sy, sx + 16, sy + cover, 0xB0000000);
                String txt = left2 >= 200 ? Integer.toString((left2 + 19) / 20) : String.format(java.util.Locale.ROOT, "%.1f", left2 / 20.0);
                float ts = txt.length() > 3 ? 0.6F : 0.75F;
                Ui.small(g, f, txt, sx + 8 - Ui.smallWidth(f, txt, ts) / 2.0F, sy + 8 - 3.0F, ts, 0xFFFFFFFF);
            } else {
                long since = ClientState.tick - ClientState.readyAt[i];
                if (ClientState.readyAt[i] > 0 && since >= 0 && since < 8) {
                    int a = (int) (0x90 * (1.0 - since / 8.0));
                    g.fill(sx - 1, sy - 1, sx + 17, sy + 17, (a << 24) | 0xFFFFFF);
                }
            }
            if (Keys.SKILL[i] != null && Keys.SKILL[i].isDown() && !locked) {
                g.fill(sx - 1, sy - 1, sx + 17, sy, 0xFFFFFFFF);
                g.fill(sx - 1, sy + 16, sx + 17, sy + 17, 0xFFFFFFFF);
                g.fill(sx - 1, sy, sx, sy + 16, 0xFFFFFFFF);
                g.fill(sx + 16, sy, sx + 17, sy + 16, 0xFFFFFFFF);
            }
        }
        if (labels) {
            for (int i = 0; i < slots; i++) {
                if (c.activeAt(i) == null) continue;
                String k = Keys.label(Keys.SKILL[i]);
                float ls = 0.65F;
                float lw = Ui.smallWidth(f, k, ls);
                float lx = 3 + i * SLOT + 8 - lw / 2.0F;
                // small dark plate so the label stays readable over any background
                g.fill((int) lx - 1, -8, (int) (lx + lw) + 1, -1, 0x80000000);
                Ui.small(g, f, k, lx, -7, ls, 0xFFFFFFFF);
            }
        }
        g.pose().popPose();
    }

    private static void hint(GuiGraphics g, Font f, int x, int y, int h) {
        String s = Lang.t("hud.no_class") + " [" + Keys.label(Keys.CLASS_INFO) + "]";
        int w = f.width(s) + 8;
        g.fill(x, y + h - 16, x + w, y + h - 2, 0xB0000000);
        g.drawString(f, s, x + 4, y + h - 13, 0xFFFFE08A, false);
    }

    /** the active skills currently shown (used by tests / screenshots) */
    public static List<SkillType> shown() {
        ClassType c = ClientState.type();
        return c == null ? java.util.Collections.emptyList() : c.actives();
    }
}
