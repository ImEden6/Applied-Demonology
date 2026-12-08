package com.mervyn.applieddemonology.part;

import java.util.Iterator;

import org.jetbrains.annotations.Nullable;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.blockentity.ContainmentCraftingBlockEntity;
import com.mervyn.applieddemonology.client.PactMonitorRenderer;
import com.mervyn.applieddemonology.crafting.IBoundSpiritMachine;
import com.mervyn.applieddemonology.crafting.SpiritTier;
import com.mervyn.applieddemonology.crafting.StrainBand;
import com.mervyn.applieddemonology.item.PactWandItem;
import com.mervyn.applieddemonology.registry.ModDataComponents;
import com.mojang.blaze3d.vertex.PoseStack;

import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.IGridTickable;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.api.parts.IPartItem;
import appeng.api.parts.IPartModel;
import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.parts.PartModel;
import appeng.parts.reporting.AbstractDisplayPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

public class PactMonitorPart extends AbstractDisplayPart implements IGridTickable {
    public static final ResourceLocation MODEL_FRONT_OFF =
            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "part/pact_monitor_off");
    public static final ResourceLocation MODEL_FRONT_ON =
            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "part/pact_monitor_on");

    public static final IPartModel MODELS_OFF = new PartModel(MODEL_BASE, MODEL_FRONT_OFF, MODEL_STATUS_OFF);
    public static final IPartModel MODELS_ON = new PartModel(MODEL_BASE, MODEL_FRONT_ON, MODEL_STATUS_ON);
    public static final IPartModel MODELS_HAS_CHANNEL = new PartModel(MODEL_BASE, MODEL_FRONT_ON, MODEL_STATUS_HAS_CHANNEL);

    @Nullable
    private GlobalPos linkedPos;
    private boolean hasTarget = false;
    private SpiritTier displayTier = SpiritTier.NONE;
    private String displayName = "";
    private float displayStrain = 0.0f;
    private boolean displayBreached = false;
    private int displayUnitCount = 0;
    private boolean displayMixedTiers = false;

    public PactMonitorPart(IPartItem<?> partItem) {
        super(partItem, false);
        getMainNode().addService(IGridTickable.class, this);
    }

    @Nullable
    public GlobalPos getLinkedPos() {
        return linkedPos;
    }

    public void setLinkedPos(@Nullable GlobalPos pos) {
        this.linkedPos = pos;
        if (!isClientSide()) {
            pollTarget();
            getHost().markForSave();
            getHost().markForUpdate();
        }
    }

    public boolean hasTarget() {
        return hasTarget;
    }

    public SpiritTier getDisplayTier() {
        return displayTier;
    }

    public String getDisplaySpiritName() {
        return displayName;
    }

    public float getDisplayStrain() {
        return displayStrain;
    }

    public boolean isDisplayBreached() {
        return displayBreached;
    }

    public int getDisplayUnitCount() {
        return displayUnitCount;
    }

    public boolean isDisplayMixedTiers() {
        return displayMixedTiers;
    }

    public StrainBand getDisplayBand() {
        return StrainBand.from(displayStrain, displayBreached);
    }

    @Override
    public boolean onUseItemOn(ItemStack heldItem, Player player, InteractionHand hand, Vec3 pos) {
        if (heldItem.getItem() instanceof PactWandItem) {
            GlobalPos target = heldItem.get(ModDataComponents.WAND_TARGET.get());
            if (target != null) {
                if (!isClientSide()) {
                    if (!canDisplay(target)) {
                        player.displayClientMessage(Component.translatable("message.applied_demonology.monitor_unsupported"), true);
                        return true;
                    }
                    this.linkedPos = target;
                    pollTarget();
                    getHost().markForSave();
                    getHost().markForUpdate();
                    Level level = getLevel();
                    if (level != null) {
                        level.playSound(null, getBlockEntity().getBlockPos(), SoundEvents.AMETHYST_BLOCK_CHIME,
                                SoundSource.BLOCKS, 0.8f, 1.4f);
                    }
                    BlockPos p = target.pos();
                    player.displayClientMessage(Component.translatable(
                            "message.applied_demonology.monitor_linked", p.getX(), p.getY(), p.getZ()
                    ), true);
                }
                return true;
            }
        }
        return super.onUseItemOn(heldItem, player, hand, pos);
    }

    private boolean canDisplay(GlobalPos target) {
        if (!(getLevel() instanceof ServerLevel serverLevel)) {
            return false;
        }
        ServerLevel targetLevel = serverLevel.getServer().getLevel(target.dimension());
        if (targetLevel == null || !targetLevel.isLoaded(target.pos())) {
            return true;
        }
        BlockEntity be = targetLevel.getBlockEntity(target.pos());
        return be instanceof CraftingBlockEntity || be instanceof IBoundSpiritMachine;
    }

    @Override
    public TickingRequest getTickingRequest(IGridNode node) {
        return new TickingRequest(10, 20, false);
    }

    @Override
    public TickRateModulation tickingRequest(IGridNode node, int ticksSinceLastCall) {
        if (pollTarget()) {
            getHost().markForUpdate();
        }
        return TickRateModulation.SAME;
    }

    private boolean pollTarget() {
        boolean prevHasTarget = this.hasTarget;
        SpiritTier prevTier = this.displayTier;
        String prevName = this.displayName;
        int prevStrainStep = Math.round(this.displayStrain * 100);
        boolean prevBreached = this.displayBreached;
        int prevCount = this.displayUnitCount;
        boolean prevMixed = this.displayMixedTiers;

        this.hasTarget = false;
        this.displayTier = SpiritTier.NONE;
        this.displayName = "";
        this.displayStrain = 0.0f;
        this.displayBreached = false;
        this.displayUnitCount = 0;
        this.displayMixedTiers = false;

        Level level = getLevel();
        if (this.linkedPos != null && level instanceof ServerLevel serverLevel) {
            MinecraftServer server = serverLevel.getServer();
            ServerLevel targetLevel = server.getLevel(this.linkedPos.dimension());
            BlockPos targetPos = this.linkedPos.pos();
            if (targetLevel != null && targetLevel.isLoaded(targetPos)) {
                BlockEntity be = targetLevel.getBlockEntity(targetPos);
                if (be instanceof CraftingBlockEntity cbe && cbe.getCluster() != null) {
                    readFromCluster(cbe.getCluster());
                } else if (be instanceof IBoundSpiritMachine machine) {
                    readFromMachine(machine);
                }
            }
        }

        return prevHasTarget != this.hasTarget
                || prevTier != this.displayTier
                || !prevName.equals(this.displayName)
                || prevStrainStep != Math.round(this.displayStrain * 100)
                || prevBreached != this.displayBreached
                || prevCount != this.displayUnitCount
                || prevMixed != this.displayMixedTiers;
    }

    private void readFromMachine(IBoundSpiritMachine machine) {
        this.hasTarget = true;
        this.displayTier = machine.getBoundTier();
        this.displayName = machine.getBoundSpiritName();
        this.displayStrain = machine.getStrainFraction();
        this.displayBreached = machine.isBreached();
        this.displayUnitCount = machine.hasBoundSpirit() ? 1 : 0;
    }

    private void readFromCluster(CraftingCPUCluster cluster) {
        this.hasTarget = true;
        SpiritTier bestTier = SpiritTier.NONE;
        SpiritTier firstTier = null;
        boolean mixed = false;
        String singleName = "";
        float maxStrain = 0.0f;
        boolean anyBreached = false;
        int boundCount = 0;

        Iterator<CraftingBlockEntity> it = cluster.getBlockEntities();
        while (it.hasNext()) {
            CraftingBlockEntity be = it.next();
            if (be instanceof ContainmentCraftingBlockEntity cbe) {
                if (cbe.isBreached()) {
                    anyBreached = true;
                }
                if (cbe.hasBoundSpirit()) {
                    boundCount++;
                    SpiritTier t = cbe.getBoundTier();
                    if (firstTier == null) {
                        firstTier = t;
                    } else if (t != firstTier) {
                        mixed = true;
                    }
                    if (t.ordinal() > bestTier.ordinal()) {
                        bestTier = t;
                    }
                    if (cbe.getStrainFraction() > maxStrain) {
                        maxStrain = cbe.getStrainFraction();
                    }
                    if (boundCount == 1) {
                        singleName = cbe.getBoundSpiritName();
                    } else {
                        singleName = "";
                    }
                }
            }
        }

        this.displayTier = bestTier;
        this.displayName = singleName;
        this.displayStrain = maxStrain;
        this.displayBreached = anyBreached;
        this.displayUnitCount = boundCount;
        this.displayMixedTiers = mixed;
    }

    @Override
    public boolean requireDynamicRender() {
        return true;
    }

    @Override
    public void renderDynamic(float partialTicks, PoseStack poseStack, MultiBufferSource buffers,
            int combinedLightIn, int combinedOverlayIn) {
        if (!isActive()) {
            return;
        }
        PactMonitorRenderer.render(this, poseStack, buffers);
    }

    @Override
    public IPartModel getStaticModels() {
        return selectModel(MODELS_OFF, MODELS_ON, MODELS_HAS_CHANNEL);
    }

    @Override
    public void writeToNBT(CompoundTag data, HolderLookup.Provider registries) {
        super.writeToNBT(data, registries);
        if (this.linkedPos != null) {
            data.putString("linkedDim", this.linkedPos.dimension().location().toString());
            data.putLong("linkedPos", this.linkedPos.pos().asLong());
        }
    }

    @Override
    public void readFromNBT(CompoundTag data, HolderLookup.Provider registries) {
        super.readFromNBT(data, registries);
        if (data.contains("linkedDim") && data.contains("linkedPos")) {
            ResourceLocation dimLoc = ResourceLocation.tryParse(data.getString("linkedDim"));
            if (dimLoc != null) {
                ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, dimLoc);
                this.linkedPos = GlobalPos.of(dim, BlockPos.of(data.getLong("linkedPos")));
            }
        } else {
            this.linkedPos = null;
        }
    }

    @Override
    public void writeToStream(RegistryFriendlyByteBuf data) {
        super.writeToStream(data);
        data.writeBoolean(this.hasTarget);
        data.writeEnum(this.displayTier);
        data.writeUtf(this.displayName);
        data.writeFloat(this.displayStrain);
        data.writeBoolean(this.displayBreached);
        data.writeVarInt(this.displayUnitCount);
        data.writeBoolean(this.displayMixedTiers);
    }

    @Override
    public boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean changed = super.readFromStream(data);
        this.hasTarget = data.readBoolean();
        this.displayTier = data.readEnum(SpiritTier.class);
        this.displayName = data.readUtf();
        this.displayStrain = data.readFloat();
        this.displayBreached = data.readBoolean();
        this.displayUnitCount = data.readVarInt();
        this.displayMixedTiers = data.readBoolean();
        return changed;
    }
}
