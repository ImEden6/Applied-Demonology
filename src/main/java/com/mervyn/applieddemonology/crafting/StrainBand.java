package com.mervyn.applieddemonology.crafting;

import java.util.Locale;

import net.minecraft.ChatFormatting;
import net.minecraft.util.StringRepresentable;

public enum StrainBand implements StringRepresentable {
    CALM(ChatFormatting.GREEN),
    STRAINED(ChatFormatting.GOLD),
    CRITICAL(ChatFormatting.RED),
    BREACH(ChatFormatting.DARK_RED);

    private final ChatFormatting color;

    StrainBand(ChatFormatting color) {
        this.color = color;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public static StrainBand from(float strainFraction, boolean breached) {
        if (breached || strainFraction >= 1.0f) {
            return BREACH;
        }
        if (strainFraction >= 0.75f) {
            return CRITICAL;
        }
        if (strainFraction >= 0.50f) {
            return STRAINED;
        }
        return CALM;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
