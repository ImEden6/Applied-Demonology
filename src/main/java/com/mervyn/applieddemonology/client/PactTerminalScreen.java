package com.mervyn.applieddemonology.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.crafting.SpiritTier;
import com.mervyn.applieddemonology.crafting.StrainBand;
import com.mervyn.applieddemonology.menu.PactNetworkSnapshot;
import com.mervyn.applieddemonology.menu.PactTerminalMenu;
import com.mervyn.applieddemonology.registry.ModItems;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class PactTerminalScreen extends AbstractContainerScreen<PactTerminalMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            AppliedDemonology.MODID, "textures/gui/pact_terminal.png");
    private static final ResourceLocation PALETTE_ID = ResourceLocation.fromNamespaceAndPath(
            AppliedDemonology.MODID, "gui/pact_terminal_palette.json");
    private static final int TEX_W = 256;
    private static final int TEX_H = 256;

    private static final int VIEW_OFF_X = 9;
    private static final int VIEW_OFF_Y = 20;
    private static final int VIEW_W = 202;
    private static final int VIEW_H = 169;

    private static final int TRACK_OFF_X = 218;
    private static final int TRACK_OFF_Y = 19;
    private static final int TRACK_W = 12;
    private static final int TRACK_H = 171;
    private static final int THUMB_W = 12;
    private static final int THUMB_H = 15;
    private static final int THUMB_TRAVEL = TRACK_H - THUMB_H;

    private int textTitle = 0xFF2A2438;
    private boolean titleShadow = false;
    private int textPrimary = 0xFF1E1929;
    private int textMuted = 0xFF3B354D;
    private int textHeader = 0xFFF2DDA6;
    private int textCasting = 0xFF4F2285;
    private int textError = 0xFF9E1018;
    private int textWarning = 0xFF8C5200;
    private int tierNone = 0xFF474357;
    private int tierFoliot = 0xFF7A4800;
    private int tierDjinni = 0xFF0A5C56;
    private int tierAfrit = 0xFFA8220C;
    private int tierMarid = 0xFF531D8C;
    private int bandCalm = 0xFF176B24;
    private int bandStrained = 0xFF8C5200;
    private int bandCritical = 0xFFA82010;
    private int bandBreach = 0xFF9E1018;

    private final ItemStack unitIcon = new ItemStack(ModItems.CONTAINMENT_CRAFTING_UNIT.get());
    private final ItemStack chamberIcon = new ItemStack(ModItems.SPIRIT_PROCESSING_CHAMBER.get());
    private final ItemStack ritualBaseIcon = new ItemStack(ModItems.RITUAL_PATTERN_PROVIDER.get());
    private final ItemStack ritualIesniumIcon = new ItemStack(ModItems.IESNIUM_RITUAL_PATTERN_PROVIDER.get());
    private final ItemStack ritualEldritchIcon = new ItemStack(ModItems.ELDRITCH_RITUAL_PATTERN_PROVIDER.get());

    private int scrollOffset = 0;
    private int contentHeight = 0;
    private boolean scrolling = false;
    private final List<ClickZone> clickZones = new ArrayList<>();

    private record ClickZone(int x1, int y1, int x2, int y2, GlobalPos pos) {
        boolean contains(double mx, double my) {
            return mx >= x1 && mx <= x2 && my >= y1 && my <= y2;
        }
    }

    public PactTerminalScreen(PactTerminalMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 238;
        this.imageHeight = 198;
        loadPalette();
    }

    private void loadPalette() {
        var rm = Minecraft.getInstance().getResourceManager();
        rm.getResource(PALETTE_ID).ifPresent(res -> {
            try (var reader = res.openAsReader()) {
                JsonObject obj = JsonParser.parseReader(reader).getAsJsonObject();
                this.textTitle = readColor(obj, "title", this.textTitle);
                if (obj.has("titleShadow")) {
                    this.titleShadow = obj.get("titleShadow").getAsBoolean();
                }
                this.textPrimary = readColor(obj, "primary", this.textPrimary);
                this.textMuted = readColor(obj, "muted", this.textMuted);
                this.textHeader = readColor(obj, "header", this.textHeader);
                this.textCasting = readColor(obj, "casting", this.textCasting);
                this.textError = readColor(obj, "error", this.textError);
                this.textWarning = readColor(obj, "warning", this.textWarning);
                this.tierNone = readColor(obj, "tierNone", this.tierNone);
                this.tierFoliot = readColor(obj, "tierFoliot", this.tierFoliot);
                this.tierDjinni = readColor(obj, "tierDjinni", this.tierDjinni);
                this.tierAfrit = readColor(obj, "tierAfrit", this.tierAfrit);
                this.tierMarid = readColor(obj, "tierMarid", this.tierMarid);
                this.bandCalm = readColor(obj, "bandCalm", this.bandCalm);
                this.bandStrained = readColor(obj, "bandStrained", this.bandStrained);
                this.bandCritical = readColor(obj, "bandCritical", this.bandCritical);
                this.bandBreach = readColor(obj, "bandBreach", this.bandBreach);
            } catch (Exception ignored) {
            }
        });
    }

    private static int readColor(JsonObject obj, String key, int fallback) {
        if (!obj.has(key)) {
            return fallback;
        }
        String raw = obj.get(key).getAsString().trim();
        if (raw.startsWith("#")) {
            raw = raw.substring(1);
        }
        try {
            return 0xFF000000 | Integer.parseUnsignedInt(raw, 16);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    protected void renderLabels(GuiGraphics gfx, int mouseX, int mouseY) {
    }

    @Override
    protected void renderBg(GuiGraphics gfx, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        gfx.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight, TEX_W, TEX_H);
        gfx.drawString(this.font, this.title, x + 8, y + 6, this.textTitle, this.titleShadow);

        int viewX = x + VIEW_OFF_X;
        int viewY = y + VIEW_OFF_Y;

        PactNetworkSnapshot snap = this.menu.getSnapshot();
        this.clickZones.clear();

        gfx.enableScissor(viewX, viewY, viewX + VIEW_W, viewY + VIEW_H);

        int cursorY = viewY - this.scrollOffset;
        int startY = cursorY;

        if (snap.cpus().isEmpty() && snap.chambers().isEmpty() && snap.rituals().isEmpty()) {
            var lines = this.font.split(
                    Component.translatable("screen.applied_demonology.pact_terminal.empty"),
                    VIEW_W - 16);
            int totalH = lines.size() * this.font.lineHeight;
            int lineY = viewY + (VIEW_H - totalH) / 2;
            for (var line : lines) {
                int lw = this.font.width(line);
                gfx.drawString(this.font, line, viewX + (VIEW_W - lw) / 2, lineY, this.textMuted, false);
                lineY += this.font.lineHeight;
            }
        } else {
            if (!snap.cpus().isEmpty()) {
                cursorY = drawHeaderRow(gfx, viewX, cursorY,
                        Component.translatable("screen.applied_demonology.pact_terminal.section_cpus"));
                int cpuNum = 1;
                for (var cpu : snap.cpus()) {
                    cursorY = drawCpuRow(gfx, viewX, cursorY, cpu, cpuNum++, mouseX, mouseY, viewY, viewY + VIEW_H);
                }
            }
            if (!snap.chambers().isEmpty()) {
                cursorY = drawHeaderRow(gfx, viewX, cursorY,
                        Component.translatable("screen.applied_demonology.pact_terminal.section_chambers"));
                for (var ch : snap.chambers()) {
                    cursorY = drawChamberRow(gfx, viewX, cursorY, ch, mouseX, mouseY, viewY, viewY + VIEW_H);
                }
            }
            if (!snap.rituals().isEmpty()) {
                cursorY = drawHeaderRow(gfx, viewX, cursorY,
                        Component.translatable("screen.applied_demonology.pact_terminal.section_rituals"));
                for (var rit : snap.rituals()) {
                    cursorY = drawRitualRow(gfx, viewX, cursorY, rit, mouseX, mouseY, viewY, viewY + VIEW_H);
                }
            }
        }

        this.contentHeight = Math.max(0, cursorY - startY);
        int maxScroll = Math.max(0, this.contentHeight - VIEW_H);
        this.scrollOffset = Mth.clamp(this.scrollOffset, 0, maxScroll);

        gfx.disableScissor();

        int trackX = x + TRACK_OFF_X;
        int trackY = y + TRACK_OFF_Y;
        int thumbY = trackY + (maxScroll > 0 ? Math.round((float) THUMB_TRAVEL * this.scrollOffset / maxScroll) : 0);
        boolean thumbHovered = maxScroll > 0 && (this.scrolling
                || (mouseX >= trackX && mouseX < trackX + THUMB_W && mouseY >= thumbY && mouseY < thumbY + THUMB_H));
        int thumbV = maxScroll == 0 ? 37 : (thumbHovered ? 54 : 20);
        gfx.blit(TEXTURE, trackX, thumbY, 238, thumbV, THUMB_W, THUMB_H, TEX_W, TEX_H);
    }

    private int drawHeaderRow(GuiGraphics gfx, int x, int y, Component title) {
        gfx.blit(TEXTURE, x, y, 0, 200, VIEW_W, 13, TEX_W, TEX_H);
        gfx.drawString(this.font, title, x + 6, y + 3, this.textHeader, true);
        return y + 14;
    }

    private int drawCpuRow(GuiGraphics gfx, int x, int y, PactNetworkSnapshot.CpuEntry cpu, int index,
            int mouseX, int mouseY, int clipTop, int clipBottom) {
        int unitRows = Math.max(1, (cpu.units().size() + 1) / 2);
        int rowH = 24 + unitRows * 12;

        boolean hovered = isHovered(x, y, VIEW_W, rowH, mouseX, mouseY, clipTop, clipBottom);
        if (hovered) {
            drawRowHover(gfx, x, y, rowH);
            gfx.blit(TEXTURE, x + 190, y + 3, 238, 72, 9, 9, TEX_W, TEX_H);
        }

        drawSlotWithItem(gfx, x + 3, y + 3, this.unitIcon);

        String label;
        if (!cpu.formed()) {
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
        int rightPad = hovered ? 14 : 4;

        String clippedTitle = clip(label, VIEW_W - 28 - rightW - (hovered ? 10 : 0));
        gfx.drawString(this.font, clippedTitle, x + 24, y + 4, this.textPrimary, false);
        gfx.drawString(this.font, right, x + VIEW_W - rightW - rightPad, y + 4, bandColor(band), false);

        drawGauge(gfx, x + 24, y + 15, 174, breached ? 1.0f : maxStrain, band);

        int colW = 86;
        for (int i = 0; i < cpu.units().size(); i++) {
            var u = cpu.units().get(i);
            int cx = x + 24 + (i % 2) * 88;
            int cy = y + 23 + (i / 2) * 12;
            int col = tierInk(u.tier(), u.breached());

            drawPip(gfx, cx, cy + 2, u.tier(), u.breached());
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
            gfx.drawString(this.font, txt, cx + 7, cy, col, false);
            registerClick(cx, cy, cx + colW, cy + 11, u.pos(), clipTop, clipBottom);
        }

        gfx.blit(TEXTURE, x + 2, y + rowH + 1, 0, 243, 198, 2, TEX_W, TEX_H);
        registerClick(x, y, x + VIEW_W, y + 22, cpu.pos(), clipTop, clipBottom);
        return y + rowH + 3;
    }

    private int drawChamberRow(GuiGraphics gfx, int x, int y, PactNetworkSnapshot.ChamberEntry ch,
            int mouseX, int mouseY, int clipTop, int clipBottom) {
        int rowH = 26;
        boolean hovered = isHovered(x, y, VIEW_W, rowH, mouseX, mouseY, clipTop, clipBottom);
        if (hovered) {
            gfx.blit(TEXTURE, x, y, 0, 215, VIEW_W, rowH, TEX_W, TEX_H);
            gfx.blit(TEXTURE, x + 190, y + 3, 238, 72, 9, 9, TEX_W, TEX_H);
        }

        drawSlotWithItem(gfx, x + 3, y + 4, this.chamberIcon);

        int tierCol = tierInk(ch.tier(), ch.breached());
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
            status = clip(ch.outputName().getString(), 62) + " " + ch.progress() + "%";
        } else {
            status = Component.translatable("jade.applied_demonology.idle").getString();
        }

        int statusW = this.font.width(status);
        int rightPad = hovered ? 14 : 4;
        gfx.drawString(this.font, clip(name, VIEW_W - 28 - statusW - rightPad), x + 24, y + 4, tierCol, false);
        gfx.drawString(this.font, status, x + VIEW_W - statusW - rightPad, y + 4, this.textMuted, false);

        StrainBand band = StrainBand.from(ch.strain(), ch.breached());
        String pct = ch.breached()
                ? Component.translatable("monitor.applied_demonology.breach").getString()
                : Math.round(ch.strain() * 100.0f) + "%";
        int pctW = this.font.width(pct);
        drawGauge(gfx, x + 24, y + 16, VIEW_W - 32 - pctW, ch.breached() ? 1.0f : ch.strain(), band);
        gfx.drawString(this.font, pct, x + VIEW_W - pctW - 4, y + 14, bandColor(band), false);

        gfx.blit(TEXTURE, x + 2, y + rowH + 1, 0, 243, 198, 2, TEX_W, TEX_H);
        registerClick(x, y, x + VIEW_W, y + rowH, ch.pos(), clipTop, clipBottom);
        return y + rowH + 3;
    }

    private int drawRitualRow(GuiGraphics gfx, int x, int y, PactNetworkSnapshot.RitualEntry rit,
            int mouseX, int mouseY, int clipTop, int clipBottom) {
        int rowH = 26;
        boolean hovered = isHovered(x, y, VIEW_W, rowH, mouseX, mouseY, clipTop, clipBottom);
        if (hovered) {
            gfx.blit(TEXTURE, x, y, 0, 215, VIEW_W, rowH, TEX_W, TEX_H);
            gfx.blit(TEXTURE, x + 190, y + 3, 238, 72, 9, 9, TEX_W, TEX_H);
        }

        ItemStack icon = switch (rit.tier()) {
            case BASE -> this.ritualBaseIcon;
            case IESNIUM -> this.ritualIesniumIcon;
            case ELDRITCH -> this.ritualEldritchIcon;
        };
        drawSlotWithItem(gfx, x + 3, y + 4, icon);

        String speed = String.format(Locale.ROOT, "%.0fx", rit.tier().getSpeedMultiplier());
        String pentacle = formatPentacleName(rit.pentacle());
        String bowls = Component.translatable("screen.applied_demonology.pact_terminal.bowls", rit.bowls()).getString();
        int bowlsW = this.font.width(bowls);
        int rightPad = hovered ? 14 : 4;

        gfx.drawString(this.font, clip("[" + speed + "] " + pentacle, VIEW_W - 28 - bowlsW - rightPad), x + 24, y + 4,
                rit.pentacle().isEmpty() ? this.textWarning : this.textPrimary, false);
        gfx.drawString(this.font, bowls, x + VIEW_W - bowlsW - rightPad, y + 4, this.textMuted, false);

        String line2;
        int line2Col = this.textMuted;
        if (rit.casting()) {
            line2 = Component.translatable("jade.applied_demonology.casting_progress", rit.castingName(), rit.progress()).getString();
            line2Col = this.textCasting;
        } else if (!rit.rejectReason().isEmpty()) {
            line2 = Component.translatable("jade.applied_demonology." + rit.rejectReason()).getString();
            line2Col = this.textError;
        } else {
            line2 = Component.translatable("jade.applied_demonology.idle").getString();
        }
        gfx.drawString(this.font, clip(line2, VIEW_W - 28), x + 24, y + 14, line2Col, false);

        gfx.blit(TEXTURE, x + 2, y + rowH + 1, 0, 243, 198, 2, TEX_W, TEX_H);
        registerClick(x, y, x + VIEW_W, y + rowH, rit.pos(), clipTop, clipBottom);
        return y + rowH + 3;
    }

    private static void drawRowHover(GuiGraphics gfx, int x, int y, int h) {
        if (h == 26) {
            gfx.blit(TEXTURE, x, y, 0, 215, VIEW_W, 26, TEX_W, TEX_H);
            return;
        }
        gfx.blit(TEXTURE, x, y, 0, 215, VIEW_W, 3, TEX_W, TEX_H);
        int curY = y + 3;
        int endY = y + h - 3;
        while (curY < endY) {
            int chunk = Math.min(20, endY - curY);
            gfx.blit(TEXTURE, x, curY, 0, 218, VIEW_W, chunk, TEX_W, TEX_H);
            curY += chunk;
        }
        gfx.blit(TEXTURE, x, endY, 0, 238, VIEW_W, 3, TEX_W, TEX_H);
    }

    private void drawSlotWithItem(GuiGraphics gfx, int x, int y, ItemStack stack) {
        gfx.blit(TEXTURE, x, y, 238, 0, 18, 18, TEX_W, TEX_H);
        gfx.renderFakeItem(stack, x + 1, y + 1);
    }

    private static void drawPip(GuiGraphics gfx, int x, int y, SpiritTier tier, boolean breached) {
        int u;
        int v;
        if (breached) {
            u = 250;
            v = 91;
        } else {
            switch (tier) {
                case FOLIOT -> { u = 244; v = 84; }
                case DJINNI -> { u = 250; v = 84; }
                case AFRIT -> { u = 238; v = 91; }
                case MARID -> { u = 244; v = 91; }
                default -> { u = 238; v = 84; }
            }
        }
        gfx.blit(TEXTURE, x, y, u, v, 5, 5, TEX_W, TEX_H);
    }

    private static void drawGauge(GuiGraphics gfx, int x, int y, int w, float frac, StrainBand band) {
        if (w < 6) {
            return;
        }
        gfx.blit(TEXTURE, x, y, 0, 247, 2, 5, TEX_W, TEX_H);
        int curX = x + 2;
        int endX = x + w - 2;
        while (curX < endX) {
            int chunk = Math.min(16, endX - curX);
            gfx.blit(TEXTURE, curX, y, 2, 247, chunk, 5, TEX_W, TEX_H);
            curX += chunk;
        }
        gfx.blit(TEXTURE, endX, y, 18, 247, 2, 5, TEX_W, TEX_H);

        int innerW = w - 2;
        int fill = (int) (innerW * Mth.clamp(frac, 0.0f, 1.0f));
        if (fill <= 0) {
            return;
        }
        int fillU;
        int fillV;
        switch (band) {
            case CALM -> { fillU = 24; fillV = 247; }
            case STRAINED -> { fillU = 124; fillV = 247; }
            case CRITICAL -> { fillU = 24; fillV = 251; }
            case BREACH -> { fillU = 124; fillV = 251; }
            default -> { fillU = 24; fillV = 247; }
        }
        int drawn = 0;
        while (drawn < fill) {
            int chunk = Math.min(96, fill - drawn);
            gfx.blit(TEXTURE, x + 1 + drawn, y + 1, fillU, fillV, chunk, 3, TEX_W, TEX_H);
            drawn += chunk;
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

    private void registerClick(int x1, int y1, int x2, int y2, GlobalPos pos, int clipTop, int clipBottom) {
        int cy1 = Math.max(y1, clipTop);
        int cy2 = Math.min(y2, clipBottom);
        if (cy2 > cy1) {
            this.clickZones.add(new ClickZone(x1, cy1, x2, cy2, pos));
        }
    }

    private void updateScrollFromMouse(double mouseY) {
        int maxScroll = Math.max(0, this.contentHeight - VIEW_H);
        if (maxScroll <= 0) {
            this.scrollOffset = 0;
            return;
        }
        double trackTop = this.topPos + TRACK_OFF_Y;
        double frac = Mth.clamp((mouseY - trackTop - THUMB_H / 2.0) / THUMB_TRAVEL, 0.0, 1.0);
        this.scrollOffset = (int) Math.round(frac * maxScroll);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int trackX = this.leftPos + TRACK_OFF_X;
            int trackY = this.topPos + TRACK_OFF_Y;
            if (mouseX >= trackX && mouseX < trackX + TRACK_W && mouseY >= trackY && mouseY < trackY + TRACK_H) {
                if (this.contentHeight > VIEW_H) {
                    this.scrolling = true;
                    updateScrollFromMouse(mouseY);
                }
                return true;
            }
            for (ClickZone z : this.clickZones) {
                if (z.contains(mouseX, mouseY)) {
                    PactWandHighlightRenderer.highlightBlock(z.pos(), 10_000L);
                    if (this.minecraft != null && this.minecraft.player != null) {
                        var bp = z.pos().pos();
                        boolean sameDim = this.minecraft.level != null
                                && this.minecraft.level.dimension().equals(z.pos().dimension());
                        Component msg = sameDim
                                ? Component.translatable("message.applied_demonology.highlighted",
                                        bp.getX(), bp.getY(), bp.getZ())
                                : Component.translatable("message.applied_demonology.highlighted_other_dim",
                                        z.pos().dimension().location().getPath(), bp.getX(), bp.getY(), bp.getZ());
                        this.minecraft.player.displayClientMessage(msg, true);
                    }
                    this.onClose();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.scrolling && button == 0) {
            updateScrollFromMouse(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.scrolling) {
            this.scrolling = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int maxScroll = Math.max(0, this.contentHeight - VIEW_H);
        this.scrollOffset = Mth.clamp(this.scrollOffset - (int) (scrollY * 16.0), 0, maxScroll);
        return true;
    }

    private int tierInk(SpiritTier tier, boolean breached) {
        if (breached) {
            return this.bandBreach;
        }
        return switch (tier) {
            case FOLIOT -> this.tierFoliot;
            case DJINNI -> this.tierDjinni;
            case AFRIT -> this.tierAfrit;
            case MARID -> this.tierMarid;
            case NONE -> this.tierNone;
        };
    }

    private int bandColor(StrainBand band) {
        return switch (band) {
            case CALM -> this.bandCalm;
            case STRAINED -> this.bandStrained;
            case CRITICAL -> this.bandCritical;
            case BREACH -> this.bandBreach;
        };
    }
}
