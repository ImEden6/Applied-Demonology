package com.mervyn.applieddemonology.menu;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.mervyn.applieddemonology.blockentity.ContainmentCraftingBlockEntity;
import com.mervyn.applieddemonology.blockentity.RitualPatternProviderBlockEntity;
import com.mervyn.applieddemonology.blockentity.SpiritProcessingChamberBlockEntity;
import com.mervyn.applieddemonology.crafting.RitualProviderTier;
import com.mervyn.applieddemonology.crafting.SpiritTier;

import appeng.api.networking.IGrid;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public record PactNetworkSnapshot(
        List<CpuEntry> cpus,
        List<ChamberEntry> chambers,
        List<RitualEntry> rituals) {

    public static final PactNetworkSnapshot EMPTY = new PactNetworkSnapshot(List.of(), List.of(), List.of());

    private static final Comparator<GlobalPos> GLOBAL_POS_ORDER = Comparator
            .comparing((GlobalPos gp) -> gp.dimension().location())
            .thenComparing(GlobalPos::pos);

    public record SpiritChip(GlobalPos pos, SpiritTier tier, String spiritName, float strain, boolean breached) {
        public void write(RegistryFriendlyByteBuf buf) {
            buf.writeGlobalPos(pos);
            buf.writeEnum(tier);
            buf.writeUtf(spiritName);
            buf.writeFloat(strain);
            buf.writeBoolean(breached);
        }

        public static SpiritChip read(RegistryFriendlyByteBuf buf) {
            return new SpiritChip(
                    buf.readGlobalPos(),
                    buf.readEnum(SpiritTier.class),
                    buf.readUtf(),
                    buf.readFloat(),
                    buf.readBoolean()
            );
        }
    }

    public record CpuEntry(GlobalPos pos, boolean formed, String label, int totalThreads, boolean busy, List<SpiritChip> units) {
        public float maxStrain() {
            float max = 0.0f;
            for (SpiritChip u : units) {
                if (u.strain() > max) max = u.strain();
            }
            return max;
        }

        public boolean anyBreached() {
            for (SpiritChip u : units) {
                if (u.breached()) return true;
            }
            return false;
        }

        public void write(RegistryFriendlyByteBuf buf) {
            buf.writeGlobalPos(pos);
            buf.writeBoolean(formed);
            buf.writeUtf(label);
            buf.writeVarInt(totalThreads);
            buf.writeBoolean(busy);
            buf.writeVarInt(units.size());
            for (SpiritChip u : units) {
                u.write(buf);
            }
        }

        public static CpuEntry read(RegistryFriendlyByteBuf buf) {
            GlobalPos pos = buf.readGlobalPos();
            boolean formed = buf.readBoolean();
            String label = buf.readUtf();
            int threads = buf.readVarInt();
            boolean busy = buf.readBoolean();
            int count = buf.readVarInt();
            List<SpiritChip> units = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                units.add(SpiritChip.read(buf));
            }
            return new CpuEntry(pos, formed, label, threads, busy, units);
        }
    }

    public record ChamberEntry(GlobalPos pos, SpiritTier tier, String spiritName, float strain, boolean breached,
            boolean processing, int progress, Component outputName, boolean outputFull) {
        public void write(RegistryFriendlyByteBuf buf) {
            buf.writeGlobalPos(pos);
            buf.writeEnum(tier);
            buf.writeUtf(spiritName);
            buf.writeFloat(strain);
            buf.writeBoolean(breached);
            buf.writeBoolean(processing);
            buf.writeVarInt(progress);
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, outputName);
            buf.writeBoolean(outputFull);
        }

        public static ChamberEntry read(RegistryFriendlyByteBuf buf) {
            return new ChamberEntry(
                    buf.readGlobalPos(),
                    buf.readEnum(SpiritTier.class),
                    buf.readUtf(),
                    buf.readFloat(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readVarInt(),
                    ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf),
                    buf.readBoolean()
            );
        }
    }

    public record RitualEntry(GlobalPos pos, RitualProviderTier tier, String pentacle, int bowls,
            boolean casting, Component castingName, int progress, String rejectReason) {
        public void write(RegistryFriendlyByteBuf buf) {
            buf.writeGlobalPos(pos);
            buf.writeEnum(tier);
            buf.writeUtf(pentacle);
            buf.writeVarInt(bowls);
            buf.writeBoolean(casting);
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, castingName);
            buf.writeVarInt(progress);
            buf.writeUtf(rejectReason);
        }

        public static RitualEntry read(RegistryFriendlyByteBuf buf) {
            return new RitualEntry(
                    buf.readGlobalPos(),
                    buf.readEnum(RitualProviderTier.class),
                    buf.readUtf(),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf),
                    buf.readVarInt(),
                    buf.readUtf()
            );
        }
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, PactNetworkSnapshot> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public PactNetworkSnapshot decode(RegistryFriendlyByteBuf buf) {
            int cpuCount = buf.readVarInt();
            List<CpuEntry> cpus = new ArrayList<>(cpuCount);
            for (int i = 0; i < cpuCount; i++) cpus.add(CpuEntry.read(buf));

            int chCount = buf.readVarInt();
            List<ChamberEntry> chambers = new ArrayList<>(chCount);
            for (int i = 0; i < chCount; i++) chambers.add(ChamberEntry.read(buf));

            int ritCount = buf.readVarInt();
            List<RitualEntry> rituals = new ArrayList<>(ritCount);
            for (int i = 0; i < ritCount; i++) rituals.add(RitualEntry.read(buf));

            return new PactNetworkSnapshot(cpus, chambers, rituals);
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, PactNetworkSnapshot value) {
            buf.writeVarInt(value.cpus.size());
            for (CpuEntry c : value.cpus) c.write(buf);

            buf.writeVarInt(value.chambers.size());
            for (ChamberEntry c : value.chambers) c.write(buf);

            buf.writeVarInt(value.rituals.size());
            for (RitualEntry r : value.rituals) r.write(buf);
        }
    };

    private static GlobalPos globalPos(BlockEntity be) {
        Level level = be.getLevel();
        return GlobalPos.of(level != null ? level.dimension() : Level.OVERWORLD, be.getBlockPos());
    }

    public static PactNetworkSnapshot capture(IGrid grid) {
        Map<CraftingCPUCluster, List<ContainmentCraftingBlockEntity>> byCluster = new IdentityHashMap<>();
        List<ContainmentCraftingBlockEntity> unformed = new ArrayList<>();

        for (ContainmentCraftingBlockEntity unit : grid.getMachines(ContainmentCraftingBlockEntity.class)) {
            CraftingCPUCluster cluster = unit.getCluster();
            if (cluster != null) {
                byCluster.computeIfAbsent(cluster, k -> new ArrayList<>()).add(unit);
            } else {
                unformed.add(unit);
            }
        }

        List<CpuEntry> cpus = new ArrayList<>();
        for (var entry : byCluster.entrySet()) {
            CraftingCPUCluster cluster = entry.getKey();
            List<ContainmentCraftingBlockEntity> units = entry.getValue();
            units.sort(Comparator.comparing(PactNetworkSnapshot::globalPos, GLOBAL_POS_ORDER));
            List<SpiritChip> chips = new ArrayList<>(units.size());
            for (ContainmentCraftingBlockEntity u : units) {
                chips.add(new SpiritChip(
                        globalPos(u),
                        u.getBoundTier(),
                        u.getBoundSpiritName(),
                        u.getStrainFraction(),
                        u.isBreached()
                ));
            }
            String label = cluster.getName() != null ? cluster.getName().getString() : "";
            GlobalPos anchor = globalPos(units.get(0));
            cpus.add(new CpuEntry(anchor, true, label, cluster.getCoProcessors(), cluster.isBusy(), chips));
        }

        if (!unformed.isEmpty()) {
            unformed.sort(Comparator.comparing(PactNetworkSnapshot::globalPos, GLOBAL_POS_ORDER));
            for (ContainmentCraftingBlockEntity u : unformed) {
                GlobalPos gp = globalPos(u);
                cpus.add(new CpuEntry(
                        gp,
                        false,
                        "",
                        u.getAcceleratorThreads(),
                        false,
                        List.of(new SpiritChip(gp, u.getBoundTier(), u.getBoundSpiritName(), u.getStrainFraction(), u.isBreached()))
                ));
            }
        }
        cpus.sort(Comparator.comparing(CpuEntry::pos, GLOBAL_POS_ORDER));

        List<ChamberEntry> chambers = new ArrayList<>();
        for (SpiritProcessingChamberBlockEntity ch : grid.getMachines(SpiritProcessingChamberBlockEntity.class)) {
            Component outName = ch.getActiveOutput().isEmpty() ? Component.empty() : ch.getActiveOutput().getHoverName();
            chambers.add(new ChamberEntry(
                    globalPos(ch),
                    ch.getBoundTier(),
                    ch.getBoundSpiritName(),
                    ch.getStrainFraction(),
                    ch.isBreached(),
                    ch.isProcessing(),
                    Math.round(ch.getProgress() * 100.0f),
                    outName,
                    ch.hasPendingOutputs()
            ));
        }
        chambers.sort(Comparator.comparing(ChamberEntry::pos, GLOBAL_POS_ORDER));

        List<RitualEntry> rituals = new ArrayList<>();
        for (RitualPatternProviderBlockEntity rp : grid.getMachines(RitualPatternProviderBlockEntity.class)) {
            var logic = rp.getLogic();
            ResourceLocation pentacleId = logic.getDetectedPentacleId();
            String pentacle = pentacleId != null ? pentacleId.toString() : "";
            Component castingName = logic.getCastingItem().isEmpty() ? Component.empty() : logic.getCastingItem().getHoverName();
            rituals.add(new RitualEntry(
                    globalPos(rp),
                    rp.getTier(),
                    pentacle,
                    logic.getCachedSecondaryBowlPositions().size(),
                    logic.isCasting(),
                    castingName,
                    Math.round(logic.getProgress() * 100.0f),
                    logic.getLastRejectReason()
            ));
        }
        rituals.sort(Comparator.comparing(RitualEntry::pos, GLOBAL_POS_ORDER));

        return new PactNetworkSnapshot(cpus, chambers, rituals);
    }
}
