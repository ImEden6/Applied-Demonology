package com.mervyn.applieddemonology.blockentity;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.klikli_dev.occultism.crafting.recipe.CrushingRecipe;
import com.klikli_dev.occultism.crafting.recipe.CrystallizeRecipe;
import com.klikli_dev.occultism.crafting.recipe.SpiritFireRecipe;
import com.klikli_dev.occultism.crafting.recipe.TieredSingleRecipeInput;
import com.klikli_dev.occultism.registry.OccultismRecipes;
import com.mervyn.applieddemonology.AppliedDemonologyConfig;
import com.mervyn.applieddemonology.block.SpiritProcessingChamberBlock;
import com.mervyn.applieddemonology.crafting.BoundSpiritState;
import com.mervyn.applieddemonology.crafting.IBoundSpiritMachine;
import com.mervyn.applieddemonology.crafting.SpiritTier;
import com.mervyn.applieddemonology.registry.ModBlockEntities;
import com.mervyn.applieddemonology.registry.ModBlocks;
import com.mervyn.applieddemonology.registry.ModDataComponents;

import appeng.api.AECapabilities;
import appeng.api.behaviors.GenericInternalInventory;
import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.crafting.IPatternDetails;
import appeng.api.implementations.blockentities.ICraftingMachine;
import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.api.networking.IGrid;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.blockentity.grid.AENetworkedBlockEntity;
import appeng.me.helpers.MachineSource;
import appeng.util.SettingsFrom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class SpiritProcessingChamberBlockEntity extends AENetworkedBlockEntity implements ICraftingMachine, IBoundSpiritMachine {
    private final IActionSource actionSource = new MachineSource(this);
    private final BoundSpiritState spirit = new BoundSpiritState();

    private ItemStack activeInput = ItemStack.EMPTY;
    private ItemStack activeOutput = ItemStack.EMPTY;
    private int activeProcessTicks = 0;
    private int activeTotalTicks = 0;
    private String activeRecipeKind = "";
    @Nullable
    private Direction returnDirection;
    private final List<ItemStack> pendingOutputs = new ArrayList<>();

    public SpiritProcessingChamberBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.SPIRIT_PROCESSING_CHAMBER.get(), pos, blockState);
        getMainNode().setIdlePowerUsage(2.0);
    }

    @Override
    public boolean hasBoundSpirit() {
        return this.spirit.hasBoundSpirit();
    }

    @Override
    public boolean isBreached() {
        return this.spirit.isBreached();
    }

    @Override
    public SpiritTier getBoundTier() {
        return this.spirit.getBoundTier();
    }

    @Override
    public String getBoundSpiritName() {
        return this.spirit.getBoundSpiritName();
    }

    @Override
    @Nullable
    public CompoundTag getBoundSpiritTag() {
        return this.spirit.getBoundSpiritTag();
    }

    @Override
    public float getBindingStrain() {
        return this.spirit.getBindingStrain();
    }

    @Override
    public float getStrainFraction() {
        return this.spirit.getStrainFraction();
    }

    @Override
    public void setStrainFraction(float fraction) {
        this.spirit.setStrainFraction(fraction);
        setChanged();
        markForUpdate();
    }

    @Override
    public boolean hasRecalledSpiritCandidate() {
        return this.spirit.hasRecalledSpiritCandidate();
    }

    public boolean isProcessing() {
        return !this.activeOutput.isEmpty() && this.activeTotalTicks > 0;
    }

    public boolean hasPendingOutputs() {
        return !this.pendingOutputs.isEmpty();
    }

    public float getProgress() {
        if (!isProcessing()) {
            return 0.0f;
        }
        return Math.min(1.0f, (float) this.activeProcessTicks / this.activeTotalTicks);
    }

    public ItemStack getActiveInput() {
        return this.activeInput;
    }

    public ItemStack getActiveOutput() {
        return this.activeOutput;
    }

    public String getActiveRecipeKind() {
        return this.activeRecipeKind;
    }

    @Override
    public void bindSpirit(CompoundTag tag, SpiritTier tier) {
        this.spirit.bind(tag, tier, this.level != null ? this.level.registryAccess() : null);
        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();
    }

    @Override
    public void unbindSpirit() {
        this.spirit.unbind();
        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();
    }

    @Override
    public void ventStrain(float amount) {
        if (this.spirit.ventStrain(amount)) {
            setChanged();
            markForUpdate();
        }
    }

    @Override
    public void ventStrainFraction(float fraction) {
        if (this.spirit.ventStrainFraction(fraction)) {
            setChanged();
            markForUpdate();
        }
    }

    @Override
    public void triggerBreach(Level level, BlockPos pos) {
        this.spirit.triggerBreach(level, pos);
        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();
    }

    @Override
    public boolean repairBreach(Level level, BlockPos pos) {
        if (!this.spirit.isBreached()) {
            return false;
        }
        boolean recalled = this.spirit.repairBreach(level, pos);
        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();
        return recalled;
    }

    @Override
    public PatternContainerGroup getCraftingMachineInfo() {
        return new PatternContainerGroup(
                AEItemKey.of(ModBlocks.SPIRIT_PROCESSING_CHAMBER.get()),
                Component.translatable("block.applied_demonology.spirit_processing_chamber"),
                List.of()
        );
    }

    @Override
    public boolean acceptsPlans() {
        return hasBoundSpirit() && !this.spirit.isBreached() && !isProcessing() && this.pendingOutputs.isEmpty();
    }

    @Override
    public boolean pushPattern(IPatternDetails patternDetails, KeyCounter[] inputs, Direction ejectionDirection) {
        if (!acceptsPlans() || this.level == null || !getMainNode().isActive()) {
            return false;
        }

        ItemStack inputStack = ItemStack.EMPTY;
        int inputCount = 0;
        for (KeyCounter counter : inputs) {
            if (counter == null) {
                continue;
            }
            for (var entry : counter) {
                if (!(entry.getKey() instanceof AEItemKey itemKey)) {
                    return false;
                }
                if (!inputStack.isEmpty()) {
                    return false;
                }
                inputCount = (int) entry.getLongValue();
                inputStack = itemKey.toStack(1);
            }
        }
        if (inputStack.isEmpty() || inputCount <= 0) {
            return false;
        }

        if (!(patternDetails.getPrimaryOutput().what() instanceof AEItemKey desiredOutput)) {
            return false;
        }

        MatchedRecipe matched = findMatchingRecipe(this.level, inputStack, desiredOutput);
        if (matched == null) {
            return false;
        }

        int totalCount = matched.baseOutput.getCount() * inputCount;
        SpiritTier tier = this.spirit.getBoundTier();
        if (matched.allowMultiplier) {
            int bonusPerUnit = 0;
            for (int i = 0; i < inputCount; i++) {
                bonusPerUnit += tier.calculateBonusOutputs(this.level.random);
            }
            totalCount += bonusPerUnit * matched.baseOutput.getCount();
        }

        ItemStack finalOutput = matched.baseOutput.copy();
        finalOutput.setCount(totalCount);

        double timeMult = tier.getTimeMultiplier();
        int scaledTicks = Math.max(4, (int) Math.round(matched.baseTicks * timeMult) * inputCount);

        this.activeInput = inputStack.copy();
        this.activeOutput = finalOutput;
        this.activeProcessTicks = 0;
        this.activeTotalTicks = scaledTicks;
        this.activeRecipeKind = matched.kind;
        this.returnDirection = ejectionDirection;

        setChanged();
        updateBlockState();
        markForUpdate();
        return true;
    }

    private record MatchedRecipe(ItemStack baseOutput, int baseTicks, boolean allowMultiplier, String kind) {
    }

    @Nullable
    private MatchedRecipe findMatchingRecipe(Level level, ItemStack inputStack, AEItemKey desiredOutput) {
        int tierIndex = this.spirit.getBoundTier().getTierIndex();
        TieredSingleRecipeInput tieredInput = new TieredSingleRecipeInput(inputStack, tierIndex);

        for (var holder : level.getRecipeManager().getAllRecipesFor(OccultismRecipes.CRUSHING_TYPE.get())) {
            CrushingRecipe r = holder.value();
            if (!r.matches(tieredInput, level)) {
                continue;
            }
            ItemStack out = r.getResultItem(level.registryAccess());
            if (!out.isEmpty() && desiredOutput.matches(out)) {
                return new MatchedRecipe(out.copy(), Math.max(20, r.getCrushingTime()), !r.getIgnoreCrushingMultiplier(), "crushing");
            }
        }

        for (var holder : level.getRecipeManager().getAllRecipesFor(OccultismRecipes.CRYSTALLIZE_TYPE.get())) {
            CrystallizeRecipe r = holder.value();
            if (!r.matches(tieredInput, level)) {
                continue;
            }
            ItemStack out = r.getResultItem(level.registryAccess());
            if (!out.isEmpty() && desiredOutput.matches(out)) {
                return new MatchedRecipe(out.copy(), Math.max(20, r.getCrystallizeTime()), !r.getIgnoreCrystallizeMultiplier(), "crystallizing");
            }
        }

        SingleRecipeInput singleInput = new SingleRecipeInput(inputStack);

        for (var holder : level.getRecipeManager().getAllRecipesFor(RecipeType.SMELTING)) {
            SmeltingRecipe r = holder.value();
            if (!r.matches(singleInput, level)) {
                continue;
            }
            ItemStack out = r.getResultItem(level.registryAccess());
            if (!out.isEmpty() && desiredOutput.matches(out)) {
                return new MatchedRecipe(out.copy(), Math.max(20, r.getCookingTime()), false, "smelting");
            }
        }

        for (var holder : level.getRecipeManager().getAllRecipesFor(OccultismRecipes.SPIRIT_FIRE_TYPE.get())) {
            SpiritFireRecipe r = holder.value();
            if (!r.matches(singleInput, level)) {
                continue;
            }
            ItemStack out = r.getResultItem(level.registryAccess());
            if (!out.isEmpty() && desiredOutput.matches(out)) {
                return new MatchedRecipe(out.copy(), 40, false, "spirit_fire");
            }
        }

        return null;
    }

    public void serverTick(Level level, BlockPos pos, BlockState state) {
        if (!this.pendingOutputs.isEmpty()) {
            flushPendingOutputs(level, pos);
        }

        if (this.spirit.isBreached() || !hasBoundSpirit()) {
            updateBlockState();
            return;
        }

        boolean running = isProcessing() && this.pendingOutputs.isEmpty();
        if (running) {
            IGrid grid = getMainNode().getGrid();
            if (grid != null && getMainNode().isActive()) {
                IEnergyService energy = grid.getEnergyService();
                double aeCost = AppliedDemonologyConfig.SERVER.processingChamberAePerTick.get();
                if (aeCost <= 0.0 || energy.extractAEPower(aeCost, Actionable.SIMULATE, PowerMultiplier.CONFIG) >= aeCost * 0.99) {
                    if (aeCost > 0.0) {
                        energy.extractAEPower(aeCost, Actionable.MODULATE, PowerMultiplier.CONFIG);
                    }
                    this.activeProcessTicks++;

                    if (AppliedDemonologyConfig.SERVER.enableStrain.get()) {
                        double strainRate = AppliedDemonologyConfig.SERVER.strainPerTick.get()
                                * this.spirit.getBoundTier().getStrainMultiplier()
                                * AppliedDemonologyConfig.SERVER.processingChamberStrainMultiplier.get();
                        this.spirit.addStrain((float) strainRate);
                        float maxStrain = (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get();
                        if (this.spirit.getBindingStrain() >= maxStrain) {
                            if (AppliedDemonologyConfig.SERVER.enableBreach.get()) {
                                triggerBreach(level, pos);
                                return;
                            } else {
                                this.spirit.clampStrain(maxStrain);
                            }
                        }
                    }

                    if (this.activeProcessTicks >= this.activeTotalTicks) {
                        splitStacks(this.activeOutput, this.pendingOutputs);
                        this.activeInput = ItemStack.EMPTY;
                        this.activeOutput = ItemStack.EMPTY;
                        this.activeProcessTicks = 0;
                        this.activeTotalTicks = 0;
                        this.activeRecipeKind = "";
                        flushPendingOutputs(level, pos);
                        if (level instanceof ServerLevel serverLevel) {
                            serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.45f, 1.35f);
                            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
                                    6, 0.2, 0.2, 0.2, 0.02);
                        }
                        setChanged();
                        updateBlockState();
                        markForUpdate();
                    }
                }
            }
        } else if (this.spirit.getBindingStrain() > 0.0f) {
            if (!AppliedDemonologyConfig.SERVER.enableStrain.get()) {
                this.spirit.clearStrain();
            } else {
                this.spirit.decayStrain((float) (double) AppliedDemonologyConfig.SERVER.strainDecayPerTick.get());
            }
        }

        if (this.spirit.syncStrainFraction()) {
            setChanged();
            markForUpdate();
        }
        updateBlockState();
    }

    private static void splitStacks(ItemStack stack, List<ItemStack> into) {
        int remaining = stack.getCount();
        int maxStack = Math.max(1, stack.getMaxStackSize());
        while (remaining > 0) {
            int batch = Math.min(remaining, maxStack);
            ItemStack split = stack.copy();
            split.setCount(batch);
            into.add(split);
            remaining -= batch;
        }
    }

    private void flushPendingOutputs(Level level, BlockPos pos) {
        if (this.pendingOutputs.isEmpty()) {
            return;
        }

        GenericInternalInventory returnInv = null;
        if (this.returnDirection != null) {
            returnInv = level.getCapability(
                    AECapabilities.GENERIC_INTERNAL_INV,
                    pos.relative(this.returnDirection),
                    this.returnDirection.getOpposite()
            );
        }

        IGrid grid = getMainNode().getGrid();
        var it = this.pendingOutputs.iterator();
        boolean changed = false;

        while (it.hasNext()) {
            ItemStack stack = it.next();
            if (stack.isEmpty()) {
                it.remove();
                continue;
            }
            AEItemKey key = AEItemKey.of(stack);
            long inserted = 0;

            if (returnInv != null) {
                long remaining = stack.getCount();
                for (int slot = 0; slot < returnInv.size() && remaining > 0; slot++) {
                    long put = returnInv.insert(slot, key, remaining, Actionable.MODULATE);
                    inserted += put;
                    remaining -= put;
                }
            } else if (grid != null && getMainNode().isActive()) {
                inserted = grid.getStorageService().getInventory().insert(key, stack.getCount(), Actionable.MODULATE, this.actionSource);
            }

            if (inserted > 0) {
                changed = true;
                if (inserted >= stack.getCount()) {
                    it.remove();
                } else {
                    stack.shrink((int) inserted);
                }
            }
        }

        if (changed) {
            setChanged();
            markForUpdate();
        }
    }

    private void updateBlockState() {
        if (this.level != null && !this.level.isClientSide) {
            BlockState current = this.level.getBlockState(this.worldPosition);
            if (current.getBlock() instanceof SpiritProcessingChamberBlock) {
                boolean breached = this.spirit.isBreached();
                boolean active = isProcessing() && !breached && hasBoundSpirit();
                BlockState next = current
                        .setValue(SpiritProcessingChamberBlock.ACTIVE, active)
                        .setValue(SpiritProcessingChamberBlock.BREACHED, breached);
                if (!next.equals(current)) {
                    this.level.setBlock(this.worldPosition, next, 3);
                }
            }
        }
    }

    @Override
    public boolean canExtractSpirit() {
        return !isProcessing() && this.pendingOutputs.isEmpty();
    }

    @Override
    public void addAdditionalDrops(Level level, BlockPos pos, List<ItemStack> drops) {
        super.addAdditionalDrops(level, pos, drops);
        splitStacks(this.activeOutput, drops);
        drops.addAll(this.pendingOutputs);
    }

    @Override
    public void clearContent() {
        super.clearContent();
        this.activeInput = ItemStack.EMPTY;
        this.activeOutput = ItemStack.EMPTY;
        this.activeProcessTicks = 0;
        this.activeTotalTicks = 0;
        this.activeRecipeKind = "";
        this.pendingOutputs.clear();
    }

    @Override
    public void exportSettings(SettingsFrom mode, DataComponentMap.Builder builder, @Nullable Player player) {
        super.exportSettings(mode, builder, player);
        this.spirit.exportSettings(mode, builder);
    }

    @Override
    public void importSettings(SettingsFrom mode, DataComponentMap input, @Nullable Player player) {
        super.importSettings(mode, input, player);
        if (this.spirit.importSettings(mode, input)) {
            setChanged();
            updateBlockState();
            markForUpdate();
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        this.spirit.collectImplicitComponents(components);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput componentInput) {
        super.applyImplicitComponents(componentInput);
        if (this.spirit.applyData(componentInput.get(ModDataComponents.BOUND_SPIRIT.get()))) {
            setChanged();
            updateBlockState();
            markForUpdate();
        }
    }

    @Override
    protected void writeToStream(RegistryFriendlyByteBuf data) {
        super.writeToStream(data);
        this.spirit.writeToStream(data);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(data, this.activeInput);
    }

    @Override
    protected boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean changed = super.readFromStream(data);
        this.spirit.readFromStream(data);
        this.activeInput = ItemStack.OPTIONAL_STREAM_CODEC.decode(data);
        return changed;
    }

    @Override
    public void saveAdditional(CompoundTag data, HolderLookup.Provider registries) {
        super.saveAdditional(data, registries);
        this.spirit.saveAdditional(data);
        if (!this.activeInput.isEmpty()) {
            data.put("activeInput", this.activeInput.save(registries));
        }
        if (!this.activeOutput.isEmpty()) {
            data.put("activeOutput", this.activeOutput.copyWithCount(1).save(registries));
            data.putInt("activeOutputCount", this.activeOutput.getCount());
        }
        data.putInt("activeProcessTicks", this.activeProcessTicks);
        data.putInt("activeTotalTicks", this.activeTotalTicks);
        data.putString("activeRecipeKind", this.activeRecipeKind);
        if (this.returnDirection != null) {
            data.putInt("returnDirection", this.returnDirection.get3DDataValue());
        }
        ListTag pendingTag = new ListTag();
        for (ItemStack s : this.pendingOutputs) {
            if (!s.isEmpty()) {
                pendingTag.add(s.save(registries));
            }
        }
        data.put("pendingOutputs", pendingTag);
    }

    @Override
    public void loadTag(CompoundTag data, HolderLookup.Provider registries) {
        super.loadTag(data, registries);
        this.spirit.loadTag(data, registries);
        this.activeInput = ItemStack.parseOptional(registries, data.getCompound("activeInput"));
        this.activeOutput = ItemStack.parseOptional(registries, data.getCompound("activeOutput"));
        if (!this.activeOutput.isEmpty() && data.contains("activeOutputCount")) {
            this.activeOutput.setCount(data.getInt("activeOutputCount"));
        }
        this.activeProcessTicks = data.getInt("activeProcessTicks");
        this.activeTotalTicks = data.getInt("activeTotalTicks");
        this.activeRecipeKind = data.getString("activeRecipeKind");
        this.returnDirection = data.contains("returnDirection") ? Direction.from3DDataValue(data.getInt("returnDirection")) : null;
        this.pendingOutputs.clear();
        ListTag pendingTag = data.getList("pendingOutputs", Tag.TAG_COMPOUND);
        for (int i = 0; i < pendingTag.size(); i++) {
            ItemStack parsed = ItemStack.parseOptional(registries, pendingTag.getCompound(i));
            if (!parsed.isEmpty()) {
                this.pendingOutputs.add(parsed);
            }
        }
    }
}
