package com.mervyn.applieddemonology.crafting;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

public record BoundSpiritData(
        SpiritTier tier,
        String spiritName,
        Optional<CompoundTag> spiritTag,
        boolean breached) {

    public static final BoundSpiritData EMPTY = new BoundSpiritData(SpiritTier.NONE, "", Optional.empty(), false);

    public static final Codec<BoundSpiritData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            StringRepresentable.fromEnum(SpiritTier::values).fieldOf("tier").forGetter(BoundSpiritData::tier),
            Codec.STRING.optionalFieldOf("spiritName", "").forGetter(BoundSpiritData::spiritName),
            CompoundTag.CODEC.optionalFieldOf("spiritTag").forGetter(BoundSpiritData::spiritTag),
            Codec.BOOL.optionalFieldOf("breached", false).forGetter(BoundSpiritData::breached)
    ).apply(instance, BoundSpiritData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, BoundSpiritData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.fromCodec(StringRepresentable.fromEnum(SpiritTier::values)), BoundSpiritData::tier,
            ByteBufCodecs.STRING_UTF8, BoundSpiritData::spiritName,
            ByteBufCodecs.optional(ByteBufCodecs.COMPOUND_TAG), BoundSpiritData::spiritTag,
            ByteBufCodecs.BOOL, BoundSpiritData::breached,
            BoundSpiritData::new
    );

    public boolean isEmpty() {
        return !breached && tier == SpiritTier.NONE && spiritTag.isEmpty();
    }
}
