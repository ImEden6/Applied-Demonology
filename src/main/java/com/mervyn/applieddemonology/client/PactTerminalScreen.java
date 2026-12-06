package com.mervyn.applieddemonology.client;

import java.util.ArrayList;
import java.util.List;

import com.mervyn.applieddemonology.crafting.RitualProviderTier;
import com.mervyn.applieddemonology.crafting.SpiritTier;
import com.mervyn.applieddemonology.crafting.StrainBand;
import com.mervyn.applieddemonology.menu.PactNetworkSnapshot;
import com.mervyn.applieddemonology.menu.PactTerminalMenu;
import com.mervyn.applieddemonology.registry.ModItems;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class PactTerminalScreen extends AbstractContainerScreen<PactTerminalMenu> {
    private static final int PANEL_FACE = 0xFF2B2636;
    private static final int PANEL_LIGHT = 0xFF4C455E;
    private static final int PANEL_DARK = 0xFF17141F;
    private static final int OUTLINE_BLACK = 0xFF0A090E;
    private static final int WELL_BG = 0xFF191622;
    private static final int WELL_DARK = 0xFF0E0C14;
    private static final int WELL_LIGHT = 0xFF3E384D;
    private static final int ROW_HOVER = 0xFF252133;
    private static final int SLOT_BG = 0xFF221E2C;
    private static final int BRASS = 0xFFC2923E;
    private static final int TEXT_LIGHT = 0xFFE6E0EE;
    private static final int TEXT_MUTED = 0xFF9B92AC;

    private final ItemStack unitIcon = new ItemStack(ModItems.CONTAINMENT_CRAFTING_UNIT.get());
    private final ItemStack chamberIcon = new ItemStack(ModItems.SPIRIT_PROCESSING_CHAMBER.get());
    private final ItemStack ritualBaseIcon = new ItemStack(ModItems.RITUAL_PATTERN_PROVIDER.get());
    private final ItemStack ritualIesniumIcon = new ItemStack(ModItems.IESNIUM_RITUAL_PATTERN_PROVIDER.get());
    private final ItemStack ritualEldritchIcon = new ItemStack(ModItems.ELDRITCH_RITUAL_PATTERN_PROVIDER.get());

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
        this.imageWidth = 256;
        this.imageHeight = 204;
    }

    @Override
    protected void renderLabels(GuiGraphics gfx, int mouseX, int mouseY) {
    }

    @Override
    protected void renderBg(GuiGraphics gfx, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        int w = this.imageWidth;
        int h = this.imageHeight;

        drawBeveledPanel(gfx, x, y, w, h);

        gfx.fill(x + 2, y + 2, x + 4, y + 4, BRASS);
        gfx.fill(x + w - 4, y + 2, x + w - 2, y + 4, BRASS);
        gfx.fill(x + 2, y + h - 4, x + 4, y + h - 2, BRASS);
        gfx.fill(x + w - 4, y + h - 4, x + w - 2, y + h - 2, BRASS);

        gfx.drawString(this.font, this.title, x + 8, y + 7, TEXT_LIGHT, true);

        int wellX = x + 7;
        int wellY = y + 19;
        int wellW = w - 24;
        int wellH = h - 26;
        drawInsetWell(gfx, wellX, wellY, wellW, wellH);

        int barX = wellX + wellW + 3;
        drawInsetWell(gfx, barX, wellY, 10, wellH);

        PactNetworkSnapshot snap = this.menu.getSnapshot();
        this.clickZones.clear();

        int viewX = wellX + 2;
        int viewY = wellY + 2;
        int viewW = wellW - 4;
        int viewH = wellH - 4;

        gfx.enableScissor(viewX, viewY, viewX + viewW, viewY + viewH);

        int cursorY = viewY - this.scrollOffset;
        int startY = cursorY;

        if (snap.cpus().isEmpty() && snap.chambers().isEmpty() && snap.rituals().isEmpty()) {
            gfx.drawCenteredString(this.font, Component.translatable("screen.applied_demonology.pact_terminal.empty"),
                    viewX + viewW / 2, viewY + viewH / 2 - 4, TEXT_MUTED);
        } else {
            if (!snap.cpus().isEmpty()) {
                cursorY = drawHeaderRow(gfx, viewX, cursorY, viewW,
                        Component.translatable("screen.applied_demonology.pact_terminal.section_cpus"));
                int cpuNum = 1;
                for (var cpu : snap.cpus()) {
                    cursorY = drawCpuRow(gfx, viewX, cursorY, viewW, cpu, cpuNum++, mouseX, mouseY, viewY, viewY + viewH);
                }
            }
            if (!snap.chambers().isEmpty()) {
                cursorY = drawHeaderRow(gfx, viewX, cursorY, viewW,
                        Component.translatable("screen.applied_demonology.pact_terminal.section_chambers"));
                for (var ch : snap.chambers()) {
                    cursorY = drawChamberRow(gfx, viewX, cursorY, viewW, ch, mouseX, mouseY, viewY, viewY + viewH);
                }
            }
            if (!snap.rituals().isEmpty()) {
                cursorY = drawHeaderRow(gfx, viewX, cursorY, viewW,
                        Component.translatable("screen.applied_demonology.pact_terminal.section_rituals"));
                for (var rit : snap.rituals()) {
                    cursorY = drawRitualRow(gfx, viewX, cursorY, viewW, rit, mouseX, mouseY, viewY, viewY + viewH);
                }
            }
        }

        this.contentHeight = Math.max(0, cursorY - startY);
        int maxScroll = Math.max(0, this.contentHeight - viewH);
        this.scrollOffset = Mth.clamp(this.scrollOffset, 0, maxScroll);

        gfx.disableScissor();

        int trackH = wellH - 2;
        if (maxScroll > 0) {
            int thumbH = Math.max(16, (int) ((float) trackH * viewH / this.contentHeight));
            int thumbY = wellY + 1 + (int) ((float) (trackH - thumbH) * this.scrollOffset / maxScroll);
            drawBeveledThumb(gfx, barX + 1, thumbY, 8, thumbH);
        } else {
            drawBeveledThumb(gfx, barX + 1, wellY + 1, 8, Math.min(24, trackH));
        }
    }

    private int drawHeaderRow(GuiGraphics gfx, int x, int y, int w, Component title) {
        gfx.fill(x, y, x + w, y + 12, 0xFF231F2E);
        gfx.fill(x, y + 12, x + w, y + 13, WELL_DARK);
        gfx.drawString(this.font, title, x + 4, y + 2, BRASS, true);
        return y + 14;
    }

    private int drawCpuRow(GuiGraphics gfx, int x, int y, int w, PactNetworkSnapshot.CpuEntry cpu, int index,
            int mouseX, int mouseY, int clipTop, int clipBottom) {
        int unitRows = Math.max(1, (cpu.units().size() + 1) / 2);
        int rowH = 24 + unitRows * 12;

        boolean hovered = isHovered(x, y, w, rowH, mouseX, mouseY, clipTop, clipBottom);
        if (hovered) {
            gfx.fill(x, y, x + w, y + rowH, ROW_HOVER);
        }

        drawSlotWithItem(gfx, x + 3, y + 3, this.unitIcon);

        String label;
        if ("__unformed__".equals(cpu.label())) {
            label = Component.translatable("screen.applied_demonology.pact_terminal.unformed").getString();
        } else if (cpu.label().isEmpty()) {
            label = Component.translatable("screen.applied_demonology.pact_terminal.cpu_default", index).getString();
        } else {
            label = cpu.label();
        }

        float maxStrain = cpu.maxStrain();
        boolean breached = cpu.anyBreached();
        StrainBand band = StrainBand.from(maxStrain, breached);
        String right = breached
                ? Component.translatable("monitor.applied_demonology.breach").getString()
                : Math.round(maxStrain * 100.0f) + "%";
        int rightW = this.font.width(right);
        String threads = Component.translatable("screen.applied_demonology.pact_terminal.threads", cpu.totalThreads()).getString();

        String clippedTitle = clip(label + " " + threads, w - 28 - rightW);
        gfx.drawString(this.font, clippedTitle, x + 24, y + 4, TEXT_LIGHT, false);
        gfx.drawString(this.font, right, x + w - rightW - 4, y + 4, bandColor(band), false);

        drawGauge(gfx, x + 24, y + 15, w - 28, 5, breached ? 1.0f : maxStrain, bandColor(band));

        int colW = (w - 28) / 2;
        for (int i = 0; i < cpu.units().size(); i++) {
            var u = cpu.units().get(i);
            int cx = x + 24 + (i % 2) * (colW + 2);
            int cy = y + 23 + (i / 2) * 12;
            int col = u.breached() ? 0xFF4444 : (u.tier() == SpiritTier.NONE ? 0x888888 : u.tier().getColor());

            gfx.fill(cx, cy + 2, cx + 4, cy + 6, 0xFF000000 | col);
            String txt;
            if (u.breached()) {
                txt = Component.translatable("monitor.applied_demonology.breach").getString();
            } else if (u.tier() == SpiritTier.NONE) {
                txt = Component.translatable("monitor.applied_demonology.empty").getString();
            } else {
                String n = u.spiritName().isEmpty()
                        ? Component.translatable("spirit_tier.applied_demonology." + u.tier().getSerializedName()).getString()
                        : u.spiritName();
                String pct = " " + Math.round(u.strain() * 100.0f) + "%";
                txt = clip(n, colW - 8 - this.font.width(pct)) + pct;
            }
            gfx.drawString(this.font, txt, cx + 6, cy, col, false);
            registerClick(cx, cy, cx + colW, cy + 11, u.pos(), clipTop, clipBottom);
        }

        gfx.fill(x + 2, y + rowH, x + w - 2, y + rowH + 1, WELL_DARK);
        registerClick(x, y, x + w, y + 22, cpu.pos(), clipTop, clipBottom);
        return y + rowH + 2;
    }

    private int drawChamberRow(GuiGraphics gfx, int x, int y, int w, PactNetworkSnapshot.ChamberEntry ch,
            int mouseX, int mouseY, int clipTop, int clipBottom) {
        int rowH = 26;
        boolean hovered = isHovered(x, y, w, rowH, mouseX, mouseY, clipTop, clipBottom);
        if (hovered) {
            gfx.fill(x, y, x + w, y + rowH, ROW_HOVER);
        }

        drawSlotWithItem(gfx, x + 3, y + 4, this.chamberIcon);

        int tierCol = ch.breached() ? 0xFF4444 : (ch.tier() == SpiritTier.NONE ? 0x888888 : ch.tier().getColor());
        String name;
        if (ch.breached()) {
            name = Component.translatable("monitor.applied_demonology.breach").getString();
        } else if (ch.tier() == SpiritTier.NONE) {
            name = Component.translatable("monitor.applied_demonology.empty").getString();
        } else {
            String tierLabel = Component.translatable("spirit_tier.applied_demonology." + ch.tier().getSerializedName()).getString();
            name = ch.spiritName().isEmpty() ? tierLabel : ch.spiritName() + " (" + tierLabel + ")";
        }

        String status;
        if (ch.outputFull()) {
            status = Component.translatable("screen.applied_demonology.pact_terminal.out_full").getString();
        } else if (ch.processing()) {
            status = clip(ch.outputName(), 68) + " " + ch.progress() + "%";
        } else {
            status = Component.translatable("jade.applied_demonology.idle").getString();
        }

        int statusW = this.font.width(status);
        gfx.drawString(this.font, clip(name, w - 30 - statusW), x + 24, y + 4, tierCol, false);
        gfx.drawString(this.font, status, x + w - statusW - 4, y + 4, TEXT_MUTED, false);

        StrainBand band = StrainBand.from(ch.strain(), ch.breached());
        int bandCol = bandColor(band);
        String pct = ch.breached()
                ? Component.translatable("monitor.applied_demonology.breach").getString()
                : Math.round(ch.strain() * 100.0f) + "%";
        int pctW = this.font.width(pct);
        drawGauge(gfx, x + 24, y + 16, w - 32 - pctW, 5, ch.breached() ? 1.0f : ch.strain(), bandCol);
        gfx.drawString(this.font, pct, x + w - pctW - 4, y + 14, bandCol, false);

        gfx.fill(x + 2, y + rowH, x + w - 2, y + rowH + 1, WELL_DARK);
        registerClick(x, y, x + w, y + rowH, ch.pos(), clipTop, clipBottom);
        return y + rowH + 2;
    }

    private int drawRitualRow(GuiGraphics gfx, int x, int y, int w, PactNetworkSnapshot.RitualEntry rit,
            int mouseX, int mouseY, int clipTop, int clipBottom) {
        int rowH = 26;
        boolean hovered = isHovered(x, y, w, rowH, mouseX, mouseY, clipTop, clipBottom);
        if (hovered) {
            gfx.fill(x, y, x + w, y + rowH, ROW_HOVER);
        }

        ItemStack icon = switch (rit.tier()) {
            case BASE -> this.ritualBaseIcon;
            case IESNIUM -> this.ritualIesniumIcon;
            case ELDRITCH -> this.ritualEldritchIcon;
        };
        drawSlotWithItem(gfx, x + 3, y + 4, icon);

        String speed = String.format("%.0fx", rit.tier().getSpeedMultiplier());
        String pentacle = formatPentacleName(rit.pentacle());
        String bowls = Component.translatable("screen.applied_demonology.pact_terminal.bowls", rit.bowls()).getString();
        int bowlsW = this.font.width(bowls);

        gfx.drawString(this.font, clip("[" + speed + "] " + pentacle, w - 30 - bowlsW), x + 24, y + 4,
                rit.pentacle().isEmpty() ? 0xFFFFAA00 : TEXT_LIGHT, false);
        gfx.drawString(this.font, bowls, x + w - bowlsW - 4, y + 4, TEXT_MUTED, false);

        String line2;
        int line2Col = TEXT_MUTED;
        if (rit.casting()) {
            line2 = Component.translatable("jade.applied_demonology.casting_progress", rit.castingName(), rit.progress()).getString();
            line2Col = 0xFFD2A8FF;
        } else if (!rit.rejectReason().isEmpty()) {
            line2 = Component.translatable("jade.applied_demonology." + rit.rejectReason()).getString();
            line2Col = 0xFFFF5555;
        } else {
            line2 = Component.translatable("jade.applied_demonology.idle").getString();
        }
        gfx.drawString(this.font, clip(line2, w - 28), x + 24, y + 14, line2Col, false);

        gfx.fill(x + 2, y + rowH, x + w - 2, y + rowH + 1, WELL_DARK);
        registerClick(x, y, x + w, y + rowH, rit.pos(), clipTop, clipBottom);
        return y + rowH + 2;
    }

    private static void drawBeveledPanel(GuiGraphics gfx, int x, int y, int w, int h) {
        gfx.fill(x - 1, y - 1, x + w + 1, y + h + 1, OUTLINE_BLACK);
        gfx.fill(x, y, x + w, y + h, PANEL_FACE);
        gfx.fill(x, y, x + w - 1, y + 1, PANEL_LIGHT);
        gfx.fill(x, y, x + 1, y + h - 1, PANEL_LIGHT);
        gfx.fill(x + 1, y + h - 1, x + w, y + h, PANEL_DARK);
        gfx.fill(x + w - 1, y + 1, x + w, y + h, PANEL_DARK);
    }

    private static void drawInsetWell(GuiGraphics gfx, int x, int y, int w, int h) {
        gfx.fill(x, y, x + w, y + h, WELL_BG);
        gfx.fill(x, y, x + w - 1, y + 1, WELL_DARK);
        gfx.fill(x, y, x + 1, y + h - 1, WELL_DARK);
        gfx.fill(x + 1, y + h - 1, x + w, y + h, WELL_LIGHT);
        gfx.fill(x + w - 1, y + 1, x + w, y + h, WELL_LIGHT);
    }

    private static void drawBeveledThumb(GuiGraphics gfx, int x, int y, int w, int h) {
        gfx.fill(x, y, x + w, y + h, 0xFF5D5373);
        gfx.fill(x, y, x + w - 1, y + 1, 0xFF81759C);
        gfx.fill(x, y, x + 1, y + h - 1, 0xFF81759C);
        gfx.fill(x + 1, y + h - 1, x + w, y + h, 0xFF2F2A3B);
        gfx.fill(x + w - 1, y + 1, x + w, y + h, 0xFF2F2A3B);
    }

    private void drawSlotWithItem(GuiGraphics gfx, int x, int y, ItemStack stack) {
        gfx.fill(x, y, x + 18, y + 18, SLOT_BG);
        gfx.fill(x, y, x + 17, y + 1, WELL_DARK);
        gfx.fill(x, y, x + 1, y + 17, WELL_DARK);
        gfx.fill(x + 1, y + 17, x + 18, y + 18, WELL_LIGHT);
        gfx.fill(x + 17, y + 1, x + 18, y + 18, WELL_LIGHT);
        gfx.renderFakeItem(stack, x + 1, y + 1);
    }

    private static void drawGauge(GuiGraphics gfx, int x, int y, int w, int h, float frac, int color) {
        gfx.fill(x, y, x + w, y + h, WELL_DARK);
        gfx.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF14111C);
        int innerW = Math.max(0, w - 2);
        int fill = (int) (innerW * Mth.clamp(frac, 0.0f, 1.0f));
        if (fill > 0) {
            gfx.fill(x + 1, y + 1, x + 1 + fill, y + h - 1, 0xFF000000 | color);
        }
    }

    private static boolean isHovered(int x, int y, int w, int h, int mx, int my, int clipTop, int clipBottom) {
        return mx >= x && mx <= x + w && my >= Math.max(y, clipTop) && my <= Math.min(y + h, clipBottom);
    }

    private String clip(String text, int maxWidth) {
        if (maxWidth <= 0) return "";
        if (this.font.width(text) <= maxWidth) return text;
        int dotsW = this.font.width("...");
        if (maxWidth <= dotsW) return "";
        return this.font.plainSubstrByWidth(text, maxWidth - dotsW) + "...";
    }

    private static String formatPentacleName(String idStr) {
        if (idStr == null || idStr.isEmpty()) {
            return Component.translatable("screen.applied_demonology.pact_terminal.no_pentacle").getString();
        }
        ResourceLocation id = ResourceLocation.tryParse(idStr);
        if (id == null) {
            return idStr;
        }
        String key = "multiblock." + id.getNamespace() + "." + id.getPath();
        String fallback = id.getPath().replace('_', ' ');
        return Component.translatableWithFallback(key, fallback).getString();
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
                    if (this.minecraft != null && this.minecraft.level != null) {
                        PactWandHighlightRenderer.highlightBlock(GlobalPos.of(this.minecraft.level.dimension(), z.pos()), 10_000L);
                    }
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
        int viewH = this.imageHeight - 30;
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
}
