package com.mervyn.applieddemonology.blockentity;

import com.mervyn.applieddemonology.AppliedDemonologyConfig;
import com.mervyn.applieddemonology.block.PactStabilizerBlock;
import com.mervyn.applieddemonology.crafting.IBoundSpiritMachine;
import com.mervyn.applieddemonology.registry.ModBlockEntities;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.networking.IGrid;
import appeng.api.networking.energy.IEnergyService;
import appeng.blockentity.grid.AENetworkedBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PactStabilizerBlockEntity extends AENetworkedBlockEntity {
    private int ventingMask = 0;

    public PactStabilizerBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.PACT_STABILIZER.get(), pos, blockState);
        getMainNode().setIdlePowerUsage(2.0);
    }

    public int getVentingMask() {
        return this.ventingMask;
    }

    public boolean isVenting(Direction dir) {
        return (this.ventingMask & (1 << dir.get3DDataValue())) != 0;
    }

    public int getActiveVentCount() {
        return Integer.bitCount(this.ventingMask);
    }

    public void serverTick(Level level, BlockPos pos, BlockState state) {
        int newMask = 0;
        IGrid grid = getMainNode().getGrid();
        boolean powered = getMainNode().isActive() && grid != null;

        if (powered) {
            IEnergyService energy = grid.getEnergyService();
            double aeCost = AppliedDemonologyConfig.SERVER.pactStabilizerAePerTick.get();
            float ventRate = (float) (double) AppliedDemonologyConfig.SERVER.pactStabilizerVentPerTick.get();

            for (Direction dir : Direction.values()) {
                BlockEntity neighbor = level.getBlockEntity(pos.relative(dir));
                if (neighbor instanceof IBoundSpiritMachine machine
                        && machine.hasBoundSpirit()
                        && !machine.isBreached()
                        && machine.getBindingStrain() > 0.0f) {
                    if (aeCost <= 0.0 || energy.extractAEPower(aeCost, Actionable.SIMULATE, PowerMultiplier.CONFIG) >= aeCost * 0.99) {
                        if (aeCost > 0.0) {
                            energy.extractAEPower(aeCost, Actionable.MODULATE, PowerMultiplier.CONFIG);
                        }
                        machine.ventStrain(ventRate);
                        newMask |= (1 << dir.get3DDataValue());
                    }
                }
            }
        }

        if (newMask != this.ventingMask) {
            this.ventingMask = newMask;
            boolean active = newMask != 0;
            if (state.hasProperty(PactStabilizerBlock.ACTIVE) && state.getValue(PactStabilizerBlock.ACTIVE) != active) {
                level.setBlock(pos, state.setValue(PactStabilizerBlock.ACTIVE, active), 3);
            }
            markForUpdate();
        }
    }

    @Override
    protected void writeToStream(RegistryFriendlyByteBuf data) {
        super.writeToStream(data);
        data.writeByte(this.ventingMask);
    }

    @Override
    protected boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean changed = super.readFromStream(data);
        int mask = data.readUnsignedByte();
        if (mask != this.ventingMask) {
            this.ventingMask = mask;
            changed = true;
        }
        return changed;
    }
}
