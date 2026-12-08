package com.mervyn.applieddemonology.blockentity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import com.mervyn.applieddemonology.block.RitualPatternProviderBlock;
import com.mervyn.applieddemonology.crafting.RitualProviderTier;
import com.mervyn.applieddemonology.logic.RitualPatternProviderLogic;
import com.mervyn.applieddemonology.registry.ModBlockEntities;

import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.me.helpers.MachineSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class RitualPatternProviderBlockEntity extends PatternProviderBlockEntity {
    private final IActionSource actionSource = new MachineSource(this);

    public RitualPatternProviderBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.RITUAL_PATTERN_PROVIDER.get(), pos, blockState);
        getMainNode().setExposedOnSides(EnumSet.of(Direction.DOWN));
    }

    @Override
    protected PatternProviderLogic createLogic() {
        return new RitualPatternProviderLogic(this.getMainNode(), this);
    }

    @Override
    public RitualPatternProviderLogic getLogic() {
        return (RitualPatternProviderLogic) super.getLogic();
    }

    public RitualProviderTier getTier() {
        if (getBlockState().getBlock() instanceof RitualPatternProviderBlock rpp) {
            return rpp.getTier();
        }
        return RitualProviderTier.BASE;
    }

    @Override
    public AEItemKey getTerminalIcon() {
        return AEItemKey.of(getBlockState().getBlock());
    }

    @Override
    protected void writeToStream(RegistryFriendlyByteBuf data) {
        super.writeToStream(data);
        RitualPatternProviderLogic logic = getLogic();
        ItemStack.OPTIONAL_STREAM_CODEC.encode(data, logic.getCastingItem());
        ResourceLocation pentacle = logic.getDetectedPentacleId();
        data.writeBoolean(pentacle != null);
        if (pentacle != null) {
            data.writeResourceLocation(pentacle);
        }
        List<BlockPos> secondary = logic.getCachedSecondaryBowlPositions();
        data.writeVarInt(secondary.size());
        for (BlockPos p : secondary) {
            data.writeBlockPos(p);
        }
        List<BlockPos> active = logic.getActiveBowlPositions();
        data.writeVarInt(active.size());
        for (BlockPos p : active) {
            data.writeBlockPos(p);
        }
    }

    @Override
    protected boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean changed = super.readFromStream(data);
        RitualPatternProviderLogic logic = getLogic();
        logic.setCastingItem(ItemStack.OPTIONAL_STREAM_CODEC.decode(data));
        logic.setDetectedPentacleId(data.readBoolean() ? data.readResourceLocation() : null);
        int secCount = data.readVarInt();
        List<BlockPos> secList = new ArrayList<>(secCount);
        for (int i = 0; i < secCount; i++) {
            secList.add(data.readBlockPos());
        }
        logic.setCachedSecondaryBowlPositions(secList);
        int actCount = data.readVarInt();
        List<BlockPos> actList = new ArrayList<>(actCount);
        for (int i = 0; i < actCount; i++) {
            actList.add(data.readBlockPos());
        }
        logic.setActiveBowlPositions(actList);
        return changed;
    }

    public void serverTick(Level level, BlockPos pos, BlockState state) {
        RitualPatternProviderLogic logic = getLogic();
        boolean changed = logic.serverTick(level, pos, this.actionSource);
        boolean active = logic.isCasting() && !logic.isPaused();
        if (state.getValue(RitualPatternProviderBlock.RITUAL_ACTIVE) != active) {
            level.setBlock(pos, state.setValue(RitualPatternProviderBlock.RITUAL_ACTIVE, active), 3);
            changed = true;
        }
        if (changed) {
            markForUpdate();
        }
    }
}
