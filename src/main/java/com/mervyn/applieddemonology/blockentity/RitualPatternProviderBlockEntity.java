package com.mervyn.applieddemonology.blockentity;

import com.klikli_dev.occultism.common.blockentity.GoldenSacrificialBowlBlockEntity;
import com.klikli_dev.occultism.common.blockentity.SacrificialBowlBlockEntity;
import com.mervyn.applieddemonology.block.RitualPatternProviderBlock;
import com.mervyn.applieddemonology.logic.RitualPatternProviderLogic;
import com.mervyn.applieddemonology.registry.ModBlockEntities;
import com.mervyn.applieddemonology.registry.ModBlocks;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.me.helpers.MachineSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class RitualPatternProviderBlockEntity extends PatternProviderBlockEntity {
    private final IActionSource actionSource = new MachineSource(this);

    public RitualPatternProviderBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.RITUAL_PATTERN_PROVIDER.get(), pos, blockState);
    }

    @Override
    protected PatternProviderLogic createLogic() {
        return new RitualPatternProviderLogic(this.getMainNode(), this);
    }

    @Override
    public RitualPatternProviderLogic getLogic() {
        return (RitualPatternProviderLogic) super.getLogic();
    }

    @Override
    public AEItemKey getTerminalIcon() {
        return AEItemKey.of(ModBlocks.RITUAL_PATTERN_PROVIDER.get());
    }

    @Override
    protected void writeToStream(RegistryFriendlyByteBuf data) {
        super.writeToStream(data);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(data, getLogic().getCastingItem());
    }

    @Override
    protected boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean changed = super.readFromStream(data);
        getLogic().setCastingItem(ItemStack.OPTIONAL_STREAM_CODEC.decode(data));
        return changed;
    }

    public void serverTick(Level level, BlockPos pos, BlockState state) {
        RitualPatternProviderLogic logic = getLogic();
        if (state.getValue(RitualPatternProviderBlock.RITUAL_ACTIVE) != logic.isWaitingForOutput()) {
            level.setBlock(pos, state.setValue(RitualPatternProviderBlock.RITUAL_ACTIVE, logic.isWaitingForOutput()), 3);
            markForUpdate();
        }
        if (!logic.isWaitingForOutput()) {
            return;
        }

        BlockPos outPos = logic.getCachedOutputBowlPos();
        if (outPos != null) {
            BlockEntity outBe = level.getBlockEntity(outPos);
            if (outBe instanceof SacrificialBowlBlockEntity outBowl) {
                ItemStack current = outBowl.itemStackHandler.getStackInSlot(0);
                if (!current.isEmpty()) {
                    var returnInv = logic.getReturnInv();
                    var itemKey = AEItemKey.of(current);
                    long canInsert = returnInv.insert(itemKey, current.getCount(), Actionable.SIMULATE, this.actionSource);
                    if (canInsert > 0) {
                        ItemStack extracted = outBowl.itemStackHandler.extractItem(0, (int) canInsert, false);
                        if (!extracted.isEmpty()) {
                            returnInv.insert(AEItemKey.of(extracted), extracted.getCount(), Actionable.MODULATE, this.actionSource);
                        }
                    }
                    if (outBowl.itemStackHandler.getStackInSlot(0).isEmpty()) {
                        logic.setWaitingForOutput(false);
                    }
                } else if (!(level.getBlockEntity(logic.getCachedGoldenBowlPos()) instanceof GoldenSacrificialBowlBlockEntity goldenBowl)
                        || !goldenBowl.ritualActive) {
                    logic.setWaitingForOutput(false);
                }
            }
        }
    }
}
