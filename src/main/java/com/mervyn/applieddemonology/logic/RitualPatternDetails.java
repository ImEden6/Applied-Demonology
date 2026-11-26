package com.mervyn.applieddemonology.logic;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import com.klikli_dev.occultism.common.item.spirit.BookOfBindingBoundItem;

import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsTooltip;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class RitualPatternDetails implements IPatternDetails {
    private final IPatternDetails delegate;
    private final IInput[] inputs;

    private RitualPatternDetails(IPatternDetails delegate, IInput[] inputs) {
        this.delegate = delegate;
        this.inputs = inputs;
    }

    public static IPatternDetails wrapIfNeeded(IPatternDetails delegate) {
        IInput[] raw = delegate.getInputs();
        IInput[] wrapped = null;
        for (int i = 0; i < raw.length; i++) {
            GenericStack[] possible = raw[i].getPossibleInputs();
            if (possible.length > 0 && possible[0].what() instanceof AEItemKey itemKey
                    && itemKey.getItem() instanceof BookOfBindingBoundItem) {
                if (wrapped == null) {
                    wrapped = Arrays.copyOf(raw, raw.length, IInput[].class);
                }
                wrapped[i] = new BoundBookInput(raw[i], itemKey.getItem(), possible[0].amount());
            }
        }
        return wrapped == null ? delegate : new RitualPatternDetails(delegate, wrapped);
    }

    @Override
    public AEItemKey getDefinition() {
        return delegate.getDefinition();
    }

    @Override
    public IInput[] getInputs() {
        return inputs;
    }

    @Override
    public GenericStack getPrimaryOutput() {
        return delegate.getPrimaryOutput();
    }

    @Override
    public List<GenericStack> getOutputs() {
        return delegate.getOutputs();
    }

    @Override
    public boolean supportsPushInputsToExternalInventory() {
        return delegate.supportsPushInputsToExternalInventory();
    }

    @Override
    public void pushInputsToExternalInventory(KeyCounter[] inputHolder, PatternInputSink inputSink) {
        delegate.pushInputsToExternalInventory(inputHolder, inputSink);
    }

    @Override
    public PatternDetailsTooltip getTooltip(Level level, TooltipFlag flags) {
        return delegate.getTooltip(level, flags);
    }

    @Override
    public int hashCode() {
        return Objects.hash(RitualPatternDetails.class, delegate.getDefinition());
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof RitualPatternDetails other
                && delegate.getDefinition().equals(other.delegate.getDefinition());
    }

    private static final class BoundBookInput implements IInput {
        private final IInput delegate;
        private final Item bookItem;
        private final GenericStack[] possibleInputs;

        private BoundBookInput(IInput delegate, Item bookItem, long amount) {
            this.delegate = delegate;
            this.bookItem = bookItem;
            this.possibleInputs = new GenericStack[] { new GenericStack(AEItemKey.of(bookItem), amount) };
        }

        @Override
        public GenericStack[] getPossibleInputs() {
            return possibleInputs;
        }

        @Override
        public long getMultiplier() {
            return delegate.getMultiplier();
        }

        @Override
        public boolean isValid(AEKey input, Level level) {
            return input instanceof AEItemKey itemKey && itemKey.getItem() == bookItem;
        }

        @Override
        public AEKey getRemainingKey(AEKey template) {
            return delegate.getRemainingKey(template);
        }
    }
}
