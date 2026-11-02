package com.mervyn.applieddemonology.logic;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.klikli_dev.occultism.common.blockentity.GoldenSacrificialBowlBlockEntity;
import com.klikli_dev.occultism.common.blockentity.SacrificialBowlBlockEntity;
import com.klikli_dev.occultism.crafting.recipe.RitualRecipe;
import com.klikli_dev.occultism.registry.OccultismRecipes;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IManagedGridNode;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;

public class RitualPatternProviderLogic extends PatternProviderLogic {
    private final IManagedGridNode mainNode;
    private final PatternProviderLogicHost host;

    private boolean waitingForOutput = false;
    private int waitingTicks = 0;
    @Nullable
    private BlockPos cachedGoldenBowlPos;
    @Nullable
    private BlockPos cachedOutputBowlPos;
    private final List<BlockPos> cachedSecondaryBowlPositions = new ArrayList<>();
    private long lastScanTime = -100L;

    public RitualPatternProviderLogic(IManagedGridNode mainNode, PatternProviderLogicHost host) {
        super(mainNode, host);
        this.mainNode = mainNode;
        this.host = host;
    }

    public boolean isWaitingForOutput() {
        return waitingForOutput;
    }

    public void setWaitingForOutput(boolean waiting) {
        this.waitingForOutput = waiting;
        this.waitingTicks = 0;
        this.host.saveChanges();
    }

    public int getWaitingTicks() {
        return waitingTicks;
    }

    public void incrementWaitingTicks() {
        this.waitingTicks++;
    }

    @Nullable
    public BlockPos getCachedOutputBowlPos() {
        return cachedOutputBowlPos;
    }

    @Nullable
    public BlockPos getCachedGoldenBowlPos() {
        return cachedGoldenBowlPos;
    }

    public void scanBowls() {
        BlockEntity hostBe = host.getBlockEntity();
        Level level = hostBe.getLevel();
        if (level == null) {
            return;
        }

        this.lastScanTime = level.getGameTime();
        this.cachedGoldenBowlPos = null;
        this.cachedOutputBowlPos = null;
        this.cachedSecondaryBowlPositions.clear();

        BlockPos hostPos = hostBe.getBlockPos();
        Iterable<BlockPos> candidates = BlockPos.betweenClosed(
                hostPos.offset(-8, -3, -8),
                hostPos.offset(8, 3, 8)
        );

        for (BlockPos pos : candidates) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof GoldenSacrificialBowlBlockEntity) {
                this.cachedGoldenBowlPos = pos.immutable();
                break;
            }
        }

        if (this.cachedGoldenBowlPos != null) {
            for (int dy = 1; dy <= 3; dy++) {
                BlockPos above = this.cachedGoldenBowlPos.above(dy);
                BlockEntity be = level.getBlockEntity(above);
                if (be instanceof SacrificialBowlBlockEntity sbe
                        && !(sbe instanceof GoldenSacrificialBowlBlockEntity)
                        && sbe.getBlockState().hasProperty(BlockStateProperties.FACING)
                        && sbe.getBlockState().getValue(BlockStateProperties.FACING) == Direction.DOWN) {
                    this.cachedOutputBowlPos = above.immutable();
                    break;
                }
            }

            Iterable<BlockPos> bowlCandidates = BlockPos.betweenClosed(
                    this.cachedGoldenBowlPos.offset(-8, -2, -8),
                    this.cachedGoldenBowlPos.offset(8, 2, 8)
            );

            for (BlockPos pos : bowlCandidates) {
                if (pos.equals(this.cachedGoldenBowlPos) || pos.equals(this.cachedOutputBowlPos)) {
                    continue;
                }
                BlockEntity be = level.getBlockEntity(pos);
                if (be instanceof SacrificialBowlBlockEntity && !(be instanceof GoldenSacrificialBowlBlockEntity)) {
                    this.cachedSecondaryBowlPositions.add(pos.immutable());
                }
            }
        }
    }

    @Override
    public boolean isBusy() {
        if (this.waitingForOutput) {
            return true;
        }

        Level level = host.getBlockEntity().getLevel();
        if (level == null) {
            return true;
        }

        if (this.cachedGoldenBowlPos == null || level.getGameTime() - this.lastScanTime > 40L) {
            scanBowls();
        }

        if (this.cachedGoldenBowlPos == null || this.cachedOutputBowlPos == null) {
            return true;
        }

        BlockEntity be = level.getBlockEntity(this.cachedGoldenBowlPos);
        if (be instanceof GoldenSacrificialBowlBlockEntity gbe) {
            if (gbe.getCurrentRitualRecipe() != null || gbe.ritualActive) {
                return true;
            }
        } else {
            return true;
        }

        return super.isBusy();
    }

    @Override
    public boolean pushPattern(IPatternDetails patternDetails, KeyCounter[] inputHolder) {
        if (this.waitingForOutput || !this.mainNode.isActive()) {
            return false;
        }

        Level level = host.getBlockEntity().getLevel();
        if (level == null) {
            return false;
        }

        if (this.cachedGoldenBowlPos == null || this.cachedOutputBowlPos == null) {
            scanBowls();
        }

        if (this.cachedGoldenBowlPos == null || this.cachedOutputBowlPos == null) {
            return false;
        }

        BlockEntity gbe = level.getBlockEntity(this.cachedGoldenBowlPos);
        if (!(gbe instanceof GoldenSacrificialBowlBlockEntity goldenBowl)) {
            return false;
        }

        if (goldenBowl.getCurrentRitualRecipe() != null || goldenBowl.ritualActive
                || !goldenBowl.itemStackHandler.getStackInSlot(0).isEmpty()) {
            return false;
        }

        BlockEntity outBe = level.getBlockEntity(this.cachedOutputBowlPos);
        if (!(outBe instanceof SacrificialBowlBlockEntity outBowl)
                || !outBowl.itemStackHandler.getStackInSlot(0).isEmpty()) {
            return false;
        }

        List<SacrificialBowlBlockEntity> emptySecondaryBowls = new ArrayList<>();
        for (BlockPos pos : this.cachedSecondaryBowlPositions) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof SacrificialBowlBlockEntity sbe) {
                if (!sbe.itemStackHandler.getStackInSlot(0).isEmpty()) {
                    return false;
                }
                emptySecondaryBowls.add(sbe);
            }
        }

        List<ItemStack> patternInputs = new ArrayList<>();
        for (KeyCounter counter : inputHolder) {
            for (var entry : counter) {
                if (entry.getKey() instanceof AEItemKey itemKey) {
                    int count = (int) entry.getLongValue();
                    for (int i = 0; i < count; i++) {
                        patternInputs.add(itemKey.toStack(1));
                    }
                }
            }
        }

        var recipes = level.getRecipeManager().getAllRecipesFor(OccultismRecipes.RITUAL_TYPE.get());
        RecipeHolder<RitualRecipe> matchedRecipe = null;
        ItemStack matchedActivationItem = ItemStack.EMPTY;
        List<ItemStack> matchedSecondaryItems = new ArrayList<>();

        for (var holder : recipes) {
            RitualRecipe r = holder.value();
            if (r.requiresSacrifice() || r.requiresItemUse()) {
                continue;
            }

            for (int i = 0; i < patternInputs.size(); i++) {
                ItemStack candidate = patternInputs.get(i);
                if (r.getActivationItem().test(candidate)) {
                    List<ItemStack> remaining = new ArrayList<>(patternInputs);
                    remaining.remove(i);

                    List<Ingredient> neededIngredients = new ArrayList<>(r.getIngredients());
                    List<ItemStack> matchedForRecipe = new ArrayList<>();
                    boolean allFound = true;

                    for (Ingredient needed : neededIngredients) {
                        int foundIndex = -1;
                        for (int j = 0; j < remaining.size(); j++) {
                            if (needed.test(remaining.get(j))) {
                                foundIndex = j;
                                break;
                            }
                        }
                        if (foundIndex != -1) {
                            matchedForRecipe.add(remaining.remove(foundIndex));
                        } else {
                            allFound = false;
                            break;
                        }
                    }

                    if (allFound && remaining.isEmpty()) {
                        matchedRecipe = holder;
                        matchedActivationItem = candidate;
                        matchedSecondaryItems = matchedForRecipe;
                        break;
                    }
                }
            }
            if (matchedRecipe != null) {
                break;
            }
        }

        if (matchedRecipe == null) {
            return false;
        }

        if (matchedSecondaryItems.size() > emptySecondaryBowls.size()) {
            return false;
        }

        for (int i = 0; i < matchedSecondaryItems.size(); i++) {
            SacrificialBowlBlockEntity bowl = emptySecondaryBowls.get(i);
            ItemStack item = matchedSecondaryItems.get(i);
            var cap = level.getCapability(Capabilities.ItemHandler.BLOCK, bowl.getBlockPos(), Direction.UP);
            if (cap != null) {
                cap.insertItem(0, item, false);
            } else {
                bowl.itemStackHandler.setStackInSlot(0, item);
            }
        }

        var goldenCap = level.getCapability(Capabilities.ItemHandler.BLOCK, goldenBowl.getBlockPos(), Direction.UP);
        if (goldenCap != null) {
            goldenCap.insertItem(0, matchedActivationItem, false);
        } else {
            goldenBowl.itemStackHandler.insertItem(0, matchedActivationItem, false);
        }

        if (!goldenBowl.ritualActive) {
            goldenBowl.startRitual(null, matchedActivationItem, matchedRecipe);
        }

        this.waitingForOutput = true;
        this.waitingTicks = 0;
        this.host.saveChanges();
        return true;
    }

    @Override
    public void writeToNBT(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeToNBT(tag, registries);
        tag.putBoolean("waitingForOutput", this.waitingForOutput);
        tag.putInt("waitingTicks", this.waitingTicks);
        if (this.cachedGoldenBowlPos != null) {
            tag.putLong("goldenBowlPos", this.cachedGoldenBowlPos.asLong());
        }
        if (this.cachedOutputBowlPos != null) {
            tag.putLong("outputBowlPos", this.cachedOutputBowlPos.asLong());
        }
    }

    @Override
    public void readFromNBT(CompoundTag tag, HolderLookup.Provider registries) {
        super.readFromNBT(tag, registries);
        this.waitingForOutput = tag.getBoolean("waitingForOutput");
        this.waitingTicks = tag.getInt("waitingTicks");
        if (tag.contains("goldenBowlPos")) {
            this.cachedGoldenBowlPos = BlockPos.of(tag.getLong("goldenBowlPos"));
        }
        if (tag.contains("outputBowlPos")) {
            this.cachedOutputBowlPos = BlockPos.of(tag.getLong("outputBowlPos"));
        }
    }
}
