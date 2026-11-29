package com.mervyn.applieddemonology.part;

import java.util.Iterator;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.AppliedDemonologyConfig;
import com.mervyn.applieddemonology.blockentity.ContainmentCraftingBlockEntity;
import com.mervyn.applieddemonology.client.BindingStrainEmitterRenderer;
import com.mervyn.applieddemonology.crafting.IBoundSpiritMachine;
import com.mervyn.applieddemonology.item.PactWandItem;
import com.mervyn.applieddemonology.registry.ModDataComponents;
import com.mojang.blaze3d.vertex.PoseStack;

import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.ticking.IGridTickable;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.api.parts.IPartCollisionHelper;
import appeng.api.parts.IPartItem;
import appeng.api.parts.IPartModel;
import appeng.api.util.AECableType;
import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.parts.AEBasePart;
import appeng.parts.PartModel;
import appeng.parts.automation.StorageLevelEmitterPart;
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

public class BindingStrainEmitterPart extends AEBasePart implements IGridTickable {
    public static final ResourceLocation MODEL_OFF =
            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "part/binding_strain_emitter_off");
    public static final ResourceLocation MODEL_ON =
            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "part/binding_strain_emitter_on");

    public static final IPartModel MODEL_OFF_OFF = new PartModel(MODEL_OFF, StorageLevelEmitterPart.MODEL_STATUS_OFF);
    public static final IPartModel MODEL_OFF_ON = new PartModel(MODEL_OFF, StorageLevelEmitterPart.MODEL_STATUS_ON);
    public static final IPartModel MODEL_OFF_HAS_CHANNEL = new PartModel(MODEL_OFF, StorageLevelEmitterPart.MODEL_STATUS_HAS_CHANNEL);
    public static final IPartModel MODEL_ON_OFF = new PartModel(MODEL_ON, StorageLevelEmitterPart.MODEL_STATUS_OFF);
    public static final IPartModel MODEL_ON_ON = new PartModel(MODEL_ON, StorageLevelEmitterPart.MODEL_STATUS_ON);
    public static final IPartModel MODEL_ON_HAS_CHANNEL = new PartModel(MODEL_ON, StorageLevelEmitterPart.MODEL_STATUS_HAS_CHANNEL);

    @Nullable
    private GlobalPos linkedPos;
    private boolean hasTarget = false;
    private int presetIndex = 1;
    private boolean emitting = false;
    private boolean targetBreached = false;
    private float measuredStrain = 0.0f;

    public BindingStrainEmitterPart(IPartItem<?> partItem) {
        super(partItem);
        getMainNode().setIdlePowerUsage(1.0);
        getMainNode().addService(IGridTickable.class, this);
    }

    @Nullable
    public GlobalPos getLinkedPos() {
        return linkedPos;
    }

    public void setLinkedPos(@Nullable GlobalPos pos) {
        this.linkedPos = pos;
        if (!isClientSide()) {
            updateEmission();
            getHost().markForSave();
            getHost().markForUpdate();
        }
    }

    public boolean hasTarget() {
        return hasTarget;
    }

    public boolean isTargetBreached() {
        return targetBreached;
    }

    public int getThresholdPercent() {
        List<? extends Integer> presets = getPresets();
        if (presets.isEmpty()) {
            return 50;
        }
        int idx = Math.floorMod(this.presetIndex, presets.size());
        return presets.get(idx);
    }

    public boolean isEmitting() {
        return this.emitting;
    }

    public float getMeasuredStrain() {
        return this.measuredStrain;
    }

    private List<? extends Integer> getPresets() {
        if (AppliedDemonologyConfig.SERVER_SPEC.isLoaded()) {
            List<? extends Integer> list = AppliedDemonologyConfig.SERVER.emitterPresets.get();
            if (!list.isEmpty()) {
                return list;
            }
        }
        return List.of(25, 50, 75, 90);
    }

    private void cyclePreset(Player player) {
        if (!isClientSide()) {
            List<? extends Integer> presets = getPresets();
            this.presetIndex = (this.presetIndex + 1) % Math.max(1, presets.size());
            updateEmission();
            getHost().markForSave();
            getHost().markForUpdate();
            Level level = getLevel();
            if (level != null) {
                level.playSound(null, getBlockEntity().getBlockPos(), SoundEvents.LEVER_CLICK,
                        SoundSource.BLOCKS, 0.5f, 1.1f);
            }
            player.displayClientMessage(Component.translatable(
                    "message.applied_demonology.emitter_threshold", getThresholdPercent()
            ), true);
        }
    }

    @Override
    public boolean onUseWithoutItem(Player player, Vec3 pos) {
        cyclePreset(player);
        return true;
    }

    @Override
    public boolean onUseItemOn(ItemStack heldItem, Player player, InteractionHand hand, Vec3 pos) {
        if (heldItem.getItem() instanceof PactWandItem) {
            GlobalPos target = heldItem.get(ModDataComponents.WAND_TARGET.get());
            if (target != null) {
                if (!isClientSide()) {
                    setLinkedPos(target);
                    Level level = getLevel();
                    if (level != null) {
                        level.playSound(null, getBlockEntity().getBlockPos(), SoundEvents.AMETHYST_BLOCK_CHIME,
                                SoundSource.BLOCKS, 0.8f, 1.4f);
                    }
                    BlockPos p = target.pos();
                    player.displayClientMessage(Component.translatable(
                            "message.applied_demonology.emitter_linked", p.getX(), p.getY(), p.getZ()
                    ), true);
                }
                return true;
            }
        }
        if (heldItem.isEmpty()) {
            cyclePreset(player);
            return true;
        }
        return super.onUseItemOn(heldItem, player, hand, pos);
    }

    @Override
    protected void onMainNodeStateChanged(IGridNodeListener.State reason) {
        super.onMainNodeStateChanged(reason);
        if (!isClientSide()) {
            updateEmission();
        }
    }

    @Override
    public TickingRequest getTickingRequest(IGridNode node) {
        return new TickingRequest(5, 10, false);
    }

    @Override
    public TickRateModulation tickingRequest(IGridNode node, int ticksSinceLastCall) {
        updateEmission();
        return TickRateModulation.SAME;
    }

    private void updateEmission() {
        boolean prevHasTarget = this.hasTarget;
        boolean prevBreached = this.targetBreached;
        int prevStrainStep = Math.round(this.measuredStrain * 100.0f);
        boolean prevEmitting = this.emitting;

        boolean shouldEmit = false;
        boolean foundTarget = false;
        boolean breached = false;
        float maxStrain = 0.0f;

        if (isActive() && getLevel() instanceof ServerLevel serverLevel && this.linkedPos != null) {
            MinecraftServer server = serverLevel.getServer();
            ServerLevel targetLevel = server.getLevel(this.linkedPos.dimension());
            BlockPos targetPos = this.linkedPos.pos();
            if (targetLevel != null && targetLevel.isLoaded(targetPos)) {
                BlockEntity target = targetLevel.getBlockEntity(targetPos);
                if (target instanceof CraftingBlockEntity cbe && cbe.getCluster() != null) {
                    foundTarget = true;
                    CraftingCPUCluster cluster = cbe.getCluster();
                    Iterator<CraftingBlockEntity> it = cluster.getBlockEntities();
                    while (it.hasNext()) {
                        CraftingBlockEntity member = it.next();
                        if (member instanceof ContainmentCraftingBlockEntity unit) {
                            if (unit.isBreached()) {
                                breached = true;
                            }
                            if (unit.getStrainFraction() > maxStrain) {
                                maxStrain = unit.getStrainFraction();
                            }
                        }
                    }
                } else if (target instanceof IBoundSpiritMachine machine) {
                    foundTarget = true;
                    breached = machine.isBreached();
                    maxStrain = machine.getStrainFraction();
                }
            }

            if (foundTarget) {
                float threshold = getThresholdPercent() / 100.0f;
                shouldEmit = breached || maxStrain >= threshold;
            }
        }

        this.hasTarget = foundTarget;
        this.targetBreached = breached;
        this.measuredStrain = maxStrain;
        this.emitting = shouldEmit;

        boolean stateChanged = prevEmitting != this.emitting
                || prevHasTarget != this.hasTarget
                || prevBreached != this.targetBreached
                || prevStrainStep != Math.round(this.measuredStrain * 100.0f);

        if (stateChanged) {
            getHost().markForUpdate();
        }
        if (prevEmitting != this.emitting) {
            Level level = getLevel();
            if (level != null) {
                BlockPos pos = getBlockEntity().getBlockPos();
                level.updateNeighborsAt(pos, getBlockEntity().getBlockState().getBlock());
                if (getSide() != null) {
                    level.updateNeighborsAt(pos.relative(getSide()), getBlockEntity().getBlockState().getBlock());
                }
            }
        }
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
        BindingStrainEmitterRenderer.render(this, poseStack, buffers);
    }

    @Override
    public boolean canConnectRedstone() {
        return true;
    }

    @Override
    public int isProvidingStrongPower() {
        return this.emitting ? 15 : 0;
    }

    @Override
    public int isProvidingWeakPower() {
        return this.emitting ? 15 : 0;
    }

    @Override
    public void getBoxes(IPartCollisionHelper bch) {
        bch.addBox(7, 7, 11, 9, 9, 16);
    }

    @Override
    public float getCableConnectionLength(AECableType cable) {
        return 16.0f;
    }

    @Override
    public IPartModel getStaticModels() {
        if (this.emitting) {
            if (isActive() && isPowered()) {
                return MODEL_ON_HAS_CHANNEL;
            } else if (isPowered()) {
                return MODEL_ON_ON;
            } else {
                return MODEL_ON_OFF;
            }
        } else {
            if (isActive() && isPowered()) {
                return MODEL_OFF_HAS_CHANNEL;
            } else if (isPowered()) {
                return MODEL_OFF_ON;
            } else {
                return MODEL_OFF_OFF;
            }
        }
    }

    @Override
    public void writeToNBT(CompoundTag data, HolderLookup.Provider registries) {
        super.writeToNBT(data, registries);
        data.putInt("presetIndex", this.presetIndex);
        if (this.linkedPos != null) {
            data.putString("linkedDim", this.linkedPos.dimension().location().toString());
            data.putLong("linkedPos", this.linkedPos.pos().asLong());
        }
    }

    @Override
    public void readFromNBT(CompoundTag data, HolderLookup.Provider registries) {
        super.readFromNBT(data, registries);
        this.presetIndex = data.getInt("presetIndex");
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
        data.writeBoolean(this.emitting);
        data.writeBoolean(this.targetBreached);
        data.writeVarInt(this.presetIndex);
        data.writeFloat(this.measuredStrain);
    }

    @Override
    public boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean changed = super.readFromStream(data);
        boolean newHasTarget = data.readBoolean();
        boolean newEmit = data.readBoolean();
        boolean newBreached = data.readBoolean();
        int newPreset = data.readVarInt();
        float newStrain = data.readFloat();
        if (newHasTarget != this.hasTarget || newEmit != this.emitting || newBreached != this.targetBreached
                || newPreset != this.presetIndex || Math.round(newStrain * 100) != Math.round(this.measuredStrain * 100)) {
            this.hasTarget = newHasTarget;
            this.emitting = newEmit;
            this.targetBreached = newBreached;
            this.presetIndex = newPreset;
            this.measuredStrain = newStrain;
            changed = true;
        }
        return changed;
    }
}
