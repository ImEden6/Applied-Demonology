package com.mervyn.applieddemonology.menu;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.mervyn.applieddemonology.blockentity.ContainmentCraftingBlockEntity;
import com.mervyn.applieddemonology.blockentity.RitualPatternProviderBlockEntity;
import com.mervyn.applieddemonology.blockentity.SpiritProcessingChamberBlockEntity;
import com.mervyn.applieddemonology.crafting.RitualProviderTier;
import com.mervyn.applieddemonology.crafting.SpiritTier;

import appeng.api.networking.IGrid;
import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

public record PactNetworkSnapshot(
        List<CpuEntry> cpus,
        List<ChamberEntry> chambers,
        List<RitualEntry> rituals) {

    public static final PactNetworkSnapshot EMPTY = new PactNetworkSnapshot(List.of(), List.of(), List.of());

    public record SpiritChip(BlockPos pos, SpiritTier tier, String spiritName, float strain, boolean breached) {
        public void write(RegistryFriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
            buf.writeEnum(tier);
            buf.writeUtf(spiritName);
            buf.writeFloat(strain);
            buf.writeBoolean(breached);
        }

        public static SpiritChip read(RegistryFriendlyByteBuf buf) {
            return new SpiritChip(
                    buf.readBlockPos(),
                    buf.readEnum(SpiritTier.class),
                    buf.readUtf(),
                    buf.readFloat(),
                    buf.readBoolean()
            );
        }
    }

    public record CpuEntry(BlockPos pos, String label, int totalThreads, boolean busy, List<SpiritChip> units) {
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
            buf.writeBlockPos(pos);
            buf.writeUtf(label);
            buf.writeVarInt(totalThreads);
            buf.writeBoolean(busy);
            buf.writeVarInt(units.size());
            for (SpiritChip u : units) {
                u.write(buf);
            }
        }

        public static CpuEntry read(RegistryFriendlyByteBuf buf) {
            BlockPos pos = buf.readBlockPos();
            String label = buf.readUtf();
            int threads = buf.readVarInt();
            boolean busy = buf.readBoolean();
            int count = buf.readVarInt();
            List<SpiritChip> units = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                units.add(SpiritChip.read(buf));
            }
            return new CpuEntry(pos, label, threads, busy, units);
        }
    }

    public record ChamberEntry(BlockPos pos, SpiritTier tier, String spiritName, float strain, boolean breached,
            boolean processing, int progress, String outputName, boolean outputFull) {
        public void write(RegistryFriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
            buf.writeEnum(tier);
            buf.writeUtf(spiritName);
            buf.writeFloat(strain);
            buf.writeBoolean(breached);
            buf.writeBoolean(processing);
            buf.writeVarInt(progress);
            buf.writeUtf(outputName);
            buf.writeBoolean(outputFull);
        }

        public static ChamberEntry read(RegistryFriendlyByteBuf buf) {
            return new ChamberEntry(
                    buf.readBlockPos(),
                    buf.readEnum(SpiritTier.class),
                    buf.readUtf(),
                    buf.readFloat(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readVarInt(),
                    buf.readUtf(),
                    buf.readBoolean()
            );
        }
    }

    public record RitualEntry(BlockPos pos, RitualProviderTier tier, String pentacle, int bowls,
            boolean casting, String castingName, int progress, String rejectReason) {
        public void write(RegistryFriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
            buf.writeEnum(tier);
            buf.writeUtf(pentacle);
            buf.writeVarInt(bowls);
            buf.writeBoolean(casting);
            buf.writeUtf(castingName);
            buf.writeVarInt(progress);
            buf.writeUtf(rejectReason);
        }

        public static RitualEntry read(RegistryFriendlyByteBuf buf) {
            return new RitualEntry(
                    buf.readBlockPos(),
                    buf.readEnum(RitualProviderTier.class),
                    buf.readUtf(),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readUtf(),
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
        int cpuIdx = 1;
        for (var entry : byCluster.entrySet()) {
            CraftingCPUCluster cluster = entry.getKey();
            List<ContainmentCraftingBlockEntity> units = entry.getValue();
            units.sort(Comparator.comparing(ContainmentCraftingBlockEntity::getBlockPos));
            List<SpiritChip> chips = new ArrayList<>(units.size());
            for (ContainmentCraftingBlockEntity u : units) {
                chips.add(new SpiritChip(
                        u.getBlockPos(),
                        u.getBoundTier(),
                        u.getBoundSpiritName(),
                        u.getStrainFraction(),
                        u.isBreached()
                ));
            }
            String label = cluster.getName() != null ? cluster.getName().getString() : "Crafting CPU #" + cpuIdx;
            BlockPos anchor = units.get(0).getBlockPos();
            cpus.add(new CpuEntry(anchor, label, cluster.getCoProcessors(), cluster.isBusy(), chips));
            cpuIdx++;
        }

        if (!unformed.isEmpty()) {
            unformed.sort(Comparator.comparing(ContainmentCraftingBlockEntity::getBlockPos));
            for (ContainmentCraftingBlockEntity u : unformed) {
                cpus.add(new CpuEntry(
                        u.getBlockPos(),
                        "Unformed Unit",
                        u.getAcceleratorThreads(),
                        false,
                        List.of(new SpiritChip(u.getBlockPos(), u.getBoundTier(), u.getBoundSpiritName(), u.getStrainFraction(), u.isBreached()))
                ));
            }
        }
        cpus.sort(Comparator.comparing(CpuEntry::pos));

        List<ChamberEntry> chambers = new ArrayList<>();
        for (SpiritProcessingChamberBlockEntity ch : grid.getMachines(SpiritProcessingChamberBlockEntity.class)) {
            String outName = ch.getActiveOutput().isEmpty() ? "" : ch.getActiveOutput().getHoverName().getString();
            chambers.add(new ChamberEntry(
                    ch.getBlockPos(),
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
        chambers.sort(Comparator.comparing(ChamberEntry::pos));

        List<RitualEntry> rituals = new ArrayList<>();
        for (RitualPatternProviderBlockEntity rp : grid.getMachines(RitualPatternProviderBlockEntity.class)) {
            var logic = rp.getLogic();
            ResourceLocation pentacleId = logic.getDetectedPentacleId();
            String pentacle = pentacleId != null ? pentacleId.getPath().replace('_', ' ') : "";
            String castingName = logic.getCastingItem().isEmpty() ? "" : logic.getCastingItem().getHoverName().getString();
            rituals.add(new RitualEntry(
                    rp.getBlockPos(),
                    rp.getTier(),
                    pentacle,
                    logic.getCachedSecondaryBowlPositions().size(),
                    logic.isCasting(),
                    castingName,
                    Math.round(logic.getProgress() * 100.0f),
                    logic.getLastRejectReason()
            ));
        }
        rituals.sort(Comparator.comparing(RitualEntry::pos));

        return new PactNetworkSnapshot(cpus, chambers, rituals);
    }
}
