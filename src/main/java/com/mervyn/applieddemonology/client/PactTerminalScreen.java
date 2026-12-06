package com.mervyn.applieddemonology.client;

import java.util.ArrayList;
import java.util.List;

import com.mervyn.applieddemonology.crafting.SpiritTier;
import com.mervyn.applieddemonology.crafting.StrainBand;
import com.mervyn.applieddemonology.menu.PactNetworkSnapshot;
import com.mervyn.applieddemonology.menu.PactTerminalMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public class PactTerminalScreen extends AbstractContainerScreen<PactTerminalMenu> {
    private static final int BG_DARK = 0xFF17151F;
    private static final int CARD_BG = 0xFF231F30;
    private static final int CARD_HOVER = 0xFF2E2840;
    private static final int BRASS_OUTER = 0xFFB88838;
    private static final int BRASS_INNER = 0xFF6B4D1E;
    private static final int FLUIX = 0xFF8E55D9;
    private static final int TEXT_MAIN = 0xFFEAE4F2;
    private static final int TEXT_DIM = 0xFF9C93AD;

    private int scrollOffset = 0;
    private int contentHeight = 0;
    private final List<ClickZone> clickZones = new ArrayList<>();

    private record ClickZone(int x1, int y1, int x2, int y2, BlockPos pos) {
        boolean contains(double mx, double my) {
            return mx >= x1 && mx <= x2 && my >= y1 && my <= y2;
        }
    }

    public PactTerminalScreen(PactTerminalMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 280;
        this.imageHeight = 210;
    }

    @Override
    protected void renderLabels(GuiGraphics gfx, int mouseX, int mouseY) {
    }

    @Override
    protected void renderBg(GuiGraphics gfx, float partialTick, int mouseX, int mouseY) {
        int left = this.leftPos;
        int top = this.topPos;
        int w = this.imageWidth;
        int h = this.imageHeight;

        gfx.fill(left - 2, top - 2, left + w + 2, top + h + 2, BRASS_OUTER);
        gfx.fill(left - 1, top - 1, left + w + 1, top + h + 1, BRASS_INNER);
        gfx.fill(left, top, left + w, top + h, BG_DARK);

        gfx.fill(left, top, left + w, top + 20, 0xFF1F1B2B);
        gfx.fill(left, top + 20, left + w, top + 21, FLUIX);
        gfx.drawString(this.font, this.title, left + 8, top + 6, 0xFFE3BA64, false);

        PactNetworkSnapshot snap = this.menu.getSnapshot();
        String summary = snap.cpus().size() + " CPU  |  " + snap.chambers().size() + " Ch  |  " + snap.rituals().size() + " Rit";
        gfx.drawString(this.font, summary, left + w - this.font.width(summary) - 8, top + 6, TEXT_DIM, false);

        int viewX = left + 6;
        int viewY = top + 25;
        int viewW = w - 18;
        int viewH = h - 32;

        this.clickZones.clear();
        gfx.enableScissor(viewX, viewY, viewX + viewW, viewY + viewH);

        int y = viewY - this.scrollOffset;
        int startY = y;

        if (snap.cpus().isEmpty() && snap.chambers().isEmpty() && snap.rituals().isEmpty()) {
            gfx.drawCenteredString(this.font, Component.translatable("screen.applied_demonology.pact_terminal.empty"),
                    viewX + viewW / 2, viewY + viewH / 2 - 4, TEXT_DIM);
        } else {
            if (!snap.cpus().isEmpty()) {
                y = drawSectionHeader(gfx, viewX, y, viewW, "Crafting CPUs");
                for (var cpu : snap.cpus()) {
                    y = drawCpuCard(gfx, viewX, y, viewW, cpu, mouseX, mouseY, viewY, viewY + viewH);
                }
            }
            if (!snap.chambers().isEmpty()) {
                y = drawSectionHeader(gfx, viewX, y, viewW, "Spirit Processing Chambers");
                for (var ch : snap.chambers()) {
                    y = drawChamberCard(gfx, viewX, y, viewW, ch, mouseX, mouseY, viewY, viewY + viewH);
                }
            }
            if (!snap.rituals().isEmpty()) {
                y = drawSectionHeader(gfx, viewX, y, viewW, "Ritual Pattern Providers");
                for (var rit : snap.rituals()) {
                    y = drawRitualCard(gfx, viewX, y, viewW, rit, mouseX, mouseY, viewY, viewY + viewH);
                }
            }
        }

        this.contentHeight = Math.max(0, y - startY);
        int maxScroll = Math.max(0, this.contentHeight - viewH);
        this.scrollOffset = Mth.clamp(this.scrollOffset, 0, maxScroll);

        gfx.disableScissor();

        if (maxScroll > 0) {
            int barX = left + w - 8;
            gfx.fill(barX, viewY, barX + 4, viewY + viewH, 0xFF100E16);
            int thumbH = Math.max(18, (int) ((float) viewH * viewH / this.contentHeight));
            int thumbY = viewY + (int) ((float) (viewH - thumbH) * this.scrollOffset / maxScroll);
            gfx.fill(barX, thumbY, barX + 4, thumbY + thumbH, FLUIX);
        }
    }

    private int drawSectionHeader(GuiGraphics gfx, int x, int y, int w, String label) {
        gfx.drawString(this.font, label, x + 2, y + 2, 0xFFD2A8FF, false);
        gfx.fill(x, y + 12, x + w, y + 13, 0xFF3A3150);
        return y + 16;
    }

    private int drawCpuCard(GuiGraphics gfx, int x, int y, int w, PactNetworkSnapshot.CpuEntry cpu,
            int mouseX, int mouseY, int clipTop, int clipBottom) {
        int chipsPerRow = 2;
        int chipRows = Math.max(1, (cpu.units().size() + chipsPerRow - 1) / chipsPerRow);
        int cardH = 26 + chipRows * 14;

        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= Math.max(y, clipTop) && mouseY <= Math.min(y + cardH, clipBottom);
        gfx.fill(x, y, x + w, y + cardH, hovered ? CARD_HOVER : CARD_BG);
        gfx.fill(x, y, x + 2, y + cardH, cpu.anyBreached() ? 0xFFFF3333 : FLUIX);

        String header = cpu.label() + " (" + cpu.totalThreads() + "t)";
        gfx.drawString(this.font, header, x + 6, y + 4, TEXT_MAIN, false);

        float maxStrain = cpu.maxStrain();
        boolean breached = cpu.anyBreached();
        StrainBand band = StrainBand.from(maxStrain, breached);
        String rightText = breached ? "BREACH" : Math.round(maxStrain * 100.0f) + "%";
        int bandColor = bandColor(band);
        gfx.drawString(this.font, rightText, x + w - this.font.width(rightText) - 5, y + 4, bandColor, false);

        drawStrainBar(gfx, x + 6, y + 15, w - 12, 4, breached ? 1.0f : maxStrain, bandColor);

        int chipW = (w - 16) / 2;
        for (int i = 0; i < cpu.units().size(); i++) {
            var u = cpu.units().get(i);
            int col = i % 2;
            int row = i / 2;
            int cx = x + 6 + col * (chipW + 4);
            int cy = y + 23 + row * 14;
            int tierCol = u.breached() ? 0xFF4444 : (u.tier() == SpiritTier.NONE ? 0x888888 : u.tier().getColor());

            gfx.fill(cx, cy, cx + chipW, cy + 12, 0xFF191624);
            gfx.fill(cx, cy, cx + 2, cy + 12, 0xFF000000 | tierCol);

            String chipLabel;
            if (u.breached()) {
                chipLabel = "BREACHED";
            } else if (u.tier() == SpiritTier.NONE) {
                chipLabel = "Empty";
            } else {
                String name = u.spiritName().isEmpty() ? capitalize(u.tier().getSerializedName()) : u.spiritName();
                if (name.length() > 9) name = name.substring(0, 9);
                chipLabel = name + " " + Math.round(u.strain() * 100.0f) + "%";
            }
            gfx.drawString(this.font, chipLabel, cx + 5, cy + 2, tierCol, false);
            registerClick(cx, cy, cx + chipW, cy + 12, u.pos(), clipTop, clipBottom);
        }

        registerClick(x, y, x + w, y + 22, cpu.pos(), clipTop, clipBottom);
        return y + cardH + 4;
    }

    private int drawChamberCard(GuiGraphics gfx, int x, int y, int w, PactNetworkSnapshot.ChamberEntry ch,
            int mouseX, int mouseY, int clipTop, int clipBottom) {
        int cardH = 30;
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= Math.max(y, clipTop) && mouseY <= Math.min(y + cardH, clipBottom);
        gfx.fill(x, y, x + w, y + cardH, hovered ? CARD_HOVER : CARD_BG);
        int tierCol = ch.breached() ? 0xFF4444 : (ch.tier() == SpiritTier.NONE ? 0x888888 : ch.tier().getColor());
        gfx.fill(x, y, x + 2, y + cardH, 0xFF000000 | tierCol);

        String title;
        if (ch.breached()) {
            title = "Chamber — BREACHED";
        } else if (ch.tier() == SpiritTier.NONE) {
            title = "Chamber (Empty)";
        } else {
            String n = ch.spiritName().isEmpty() ? capitalize(ch.tier().getSerializedName()) : ch.spiritName();
            title = n + " (" + capitalize(ch.tier().getSerializedName()) + ")";
        }
        gfx.drawString(this.font, title, x + 6, y + 4, tierCol, false);

        String status;
        if (ch.outputFull()) {
            status = "OUT FULL";
        } else if (ch.processing()) {
            String out = ch.outputName().length() > 14 ? ch.outputName().substring(0, 14) : ch.outputName();
            status = out + " " + ch.progress() + "%";
        } else {
            status = "Idle";
        }
        gfx.drawString(this.font, status, x + w - this.font.width(status) - 5, y + 4, TEXT_DIM, false);

        StrainBand band = StrainBand.from(ch.strain(), ch.breached());
        int bandCol = bandColor(band);
        drawStrainBar(gfx, x + 6, y + 17, w - 42, 4, ch.breached() ? 1.0f : ch.strain(), bandCol);
        String pct = ch.breached() ? "BREACH" : Math.round(ch.strain() * 100.0f) + "%";
        gfx.drawString(this.font, pct, x + w - this.font.width(pct) - 5, y + 15, bandCol, false);

        registerClick(x, y, x + w, y + cardH, ch.pos(), clipTop, clipBottom);
        return y + cardH + 4;
    }

    private int drawRitualCard(GuiGraphics gfx, int x, int y, int w, PactNetworkSnapshot.RitualEntry rit,
            int mouseX, int mouseY, int clipTop, int clipBottom) {
        int cardH = 26;
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= Math.max(y, clipTop) && mouseY <= Math.min(y + cardH, clipBottom);
        gfx.fill(x, y, x + w, y + cardH, hovered ? CARD_HOVER : CARD_BG);
        gfx.fill(x, y, x + 2, y + cardH, BRASS_OUTER);

        String speedTag = String.format("%.0fx", rit.tier().getSpeedMultiplier());
        String pent = rit.pentacle().isEmpty() ? "No Pentacle" : capitalize(rit.pentacle());
        gfx.drawString(this.font, "[" + speedTag + "] " + pent, x + 6, y + 4, rit.pentacle().isEmpty() ? 0xFFFFAA00 : 0xFFE3BA64, false);

        String bowls = rit.bowls() + " bowls";
        gfx.drawString(this.font, bowls, x + w - this.font.width(bowls) - 5, y + 4, TEXT_DIM, false);

        String line2;
        int line2Col = TEXT_DIM;
        if (rit.casting()) {
            line2 = "Casting: " + rit.castingName() + " (" + rit.progress() + "%)";
            line2Col = 0xFFD2A8FF;
        } else if (!rit.rejectReason().isEmpty()) {
            line2 = "Rejected: " + rit.rejectReason().replace('_', ' ');
            line2Col = 0xFFFF5555;
        } else {
            line2 = "Idle";
        }
        gfx.drawString(this.font, line2, x + 6, y + 14, line2Col, false);

        registerClick(x, y, x + w, y + cardH, rit.pos(), clipTop, clipBottom);
        return y + cardH + 4;
    }

    private void drawStrainBar(GuiGraphics gfx, int x, int y, int w, int h, float frac, int color) {
        gfx.fill(x, y, x + w, y + h, 0xFF100E16);
        int fill = (int) (w * Mth.clamp(frac, 0.0f, 1.0f));
        if (fill > 0) {
            gfx.fill(x, y, x + fill, y + h, 0xFF000000 | color);
        }
    }

    private void registerClick(int x1, int y1, int x2, int y2, BlockPos pos, int clipTop, int clipBottom) {
        int cy1 = Math.max(y1, clipTop);
        int cy2 = Math.min(y2, clipBottom);
        if (cy2 > cy1) {
            this.clickZones.add(new ClickZone(x1, cy1, x2, cy2, pos));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (ClickZone z : this.clickZones) {
                if (z.contains(mouseX, mouseY)) {
                    PactWandHighlightRenderer.highlightBlock(z.pos(), 10_000L);
                    if (this.minecraft != null && this.minecraft.player != null) {
                        this.minecraft.player.displayClientMessage(
                                Component.translatable("message.applied_demonology.highlighted",
                                        z.pos().getX(), z.pos().getY(), z.pos().getZ()),
                                true
                        );
                    }
                    this.onClose();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int viewH = this.imageHeight - 32;
        int maxScroll = Math.max(0, this.contentHeight - viewH);
        this.scrollOffset = Mth.clamp(this.scrollOffset - (int) (scrollY * 16.0), 0, maxScroll);
        return true;
    }

    private static int bandColor(StrainBand band) {
        return switch (band) {
            case CALM -> 0x55FF55;
            case STRAINED -> 0xFFAA00;
            case CRITICAL -> 0xFF4526;
            case BREACH -> 0xFF2222;
        };
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return "";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
