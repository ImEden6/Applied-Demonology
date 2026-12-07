package com.mervyn.applieddemonology.blockentity;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.klikli_dev.occultism.crafting.recipe.CrushingRecipe;
import com.klikli_dev.occultism.crafting.recipe.CrystallizeRecipe;
import com.klikli_dev.occultism.crafting.recipe.SpiritFireRecipe;
import com.klikli_dev.occultism.crafting.recipe.TieredSingleRecipeInput;
import com.klikli_dev.occultism.registry.OccultismRecipes;
import com.mervyn.applieddemonology.AppliedDemonologyConfig;
import com.mervyn.applieddemonology.block.SpiritProcessingChamberBlock;
import com.mervyn.applieddemonology.crafting.BoundSpiritData;
import com.mervyn.applieddemonology.crafting.IBoundSpiritMachine;
import com.mervyn.applieddemonology.crafting.SpiritBreachHelper;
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

    @Nullable
    private CompoundTag boundSpiritTag;
    private SpiritTier boundTier = SpiritTier.NONE;
    private String boundSpiritName = "";
    private float bindingStrain = 0.0f;
    private float strainFraction = 0.0f;
    private boolean breached = false;

    @Nullable
    private UUID escapedSpiritUuid;
    @Nullable
    private CompoundTag escapedSpiritTag;
    private SpiritTier escapedTier = SpiritTier.NONE;
    private String escapedSpiritName = "";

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
        return this.boundSpiritTag != null && this.boundTier != SpiritTier.NONE;
    }

    @Override
    public boolean isBreached() {
        return this.breached;
    }

    @Override
    public SpiritTier getBoundTier() {
        return this.boundTier;
    }

    @Override
    public String getBoundSpiritName() {
        return this.boundSpiritName;
    }

    @Override
    @Nullable
    public CompoundTag getBoundSpiritTag() {
        return this.boundSpiritTag;
    }

    @Override
    public float getBindingStrain() {
        return this.bindingStrain;
    }

    @Override
    public float getStrainFraction() {
        return this.strainFraction;
    }

    @Override
    public void setStrainFraction(float fraction) {
        float clamped = Math.max(0.0f, Math.min(1.0f, fraction));
        float max = (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get();
        this.bindingStrain = clamped * max;
        this.strainFraction = clamped;
        setChanged();
        markForUpdate();
    }

    @Override
    public boolean hasRecalledSpiritCandidate() {
        return this.breached && this.escapedSpiritUuid != null && this.escapedSpiritTag != null && this.escapedTier != SpiritTier.NONE;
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
        this.boundSpiritTag = tag;
        this.boundTier = tier;
        this.boundSpiritName = SpiritBreachHelper.extractSpiritName(tag, this.level != null ? this.level.registryAccess() : null);
        this.breached = false;
        this.bindingStrain = 0.0f;
        this.strainFraction = 0.0f;
        clearEscapedData();
        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();
    }

    @Override
    public void unbindSpirit() {
        this.boundSpiritTag = null;
        this.boundTier = SpiritTier.NONE;
        this.boundSpiritName = "";
        this.breached = false;
        this.bindingStrain = 0.0f;
        this.strainFraction = 0.0f;
        clearEscapedData();
        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();
    }

    private void clearEscapedData() {
        this.escapedSpiritUuid = null;
        this.escapedSpiritTag = null;
        this.escapedTier = SpiritTier.NONE;
        this.escapedSpiritName = "";
    }

    @Override
    public void ventStrain(float amount) {
        if (this.breached || !hasBoundSpirit() || amount <= 0.0f || this.bindingStrain <= 0.0f) {
            return;
        }
        this.bindingStrain = Math.max(0.0f, this.bindingStrain - amount);
        syncStrainFraction();
    }

    @Override
    public void ventStrainFraction(float fraction) {
        if (this.breached || !hasBoundSpirit() || fraction <= 0.0f) {
            return;
        }
        float max = (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get();
        this.bindingStrain = Math.max(0.0f, this.bindingStrain - max * fraction);
        this.strainFraction = this.bindingStrain / max;
        setChanged();
        markForUpdate();
    }

    @Override
    public void triggerBreach(Level level, BlockPos pos) {
        SpiritTier previousTier = this.boundTier;
        String previousName = this.boundSpiritName;
        CompoundTag previousTag = this.boundSpiritTag != null ? this.boundSpiritTag.copy() : null;

        this.boundSpiritTag = null;
        this.boundTier = SpiritTier.NONE;
        this.boundSpiritName = "";
        this.bindingStrain = 0.0f;
        this.strainFraction = 0.0f;
        this.breached = true;

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.0f, 0.8f);
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    20, 0.35, 0.35, 0.35, 0.02);
            serverLevel.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    15, 0.4, 0.4, 0.4, 0.1);
            UUID spawned = SpiritBreachHelper.spawnHostileSpirit(serverLevel, pos, previousTier, previousName);
            if (spawned != null && previousTag != null) {
                this.escapedSpiritUuid = spawned;
                this.escapedSpiritTag = previousTag;
                this.escapedTier = previousTier;
                this.escapedSpiritName = previousName;
            } else {
                clearEscapedData();
            }
        }

        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();
    }

    @Override
    public boolean repairBreach(Level level, BlockPos pos) {
        if (!this.breached) {
            return false;
        }
        boolean recalled = false;
        if (level instanceof ServerLevel serverLevel && this.escapedSpiritUuid != null && this.escapedSpiritTag != null && this.escapedTier != SpiritTier.NONE) {
            double radius = AppliedDemonologyConfig.SERVER.pactSealRecallRadius.get();
            if (SpiritBreachHelper.tryRecallEscapedEntity(serverLevel, pos, this.escapedSpiritUuid, radius)) {
                this.boundSpiritTag = this.escapedSpiritTag.copy();
                this.boundTier = this.escapedTier;
                this.boundSpiritName = this.escapedSpiritName;
                recalled = true;
            }
        }
        this.breached = false;
        this.bindingStrain = 0.0f;
        this.strainFraction = 0.0f;
        clearEscapedData();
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
        return hasBoundSpirit() && !this.breached && !isProcessing() && this.pendingOutputs.isEmpty();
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
        if (matched.allowMultiplier) {
            int bonusPerUnit = 0;
            for (int i = 0; i < inputCount; i++) {
                bonusPerUnit += this.boundTier.calculateBonusOutputs(this.level.random);
            }
            totalCount += bonusPerUnit * matched.baseOutput.getCount();
        }

        ItemStack finalOutput = matched.baseOutput.copy();
        finalOutput.setCount(totalCount);

        double timeMult = this.boundTier.getTimeMultiplier();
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
        int tierIndex = this.boundTier.getTierIndex();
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

        if (this.breached || !hasBoundSpirit()) {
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
                                * this.boundTier.getStrainMultiplier()
                                * AppliedDemonologyConfig.SERVER.processingChamberStrainMultiplier.get();
                        this.bindingStrain += (float) strainRate;
                        float maxStrain = (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get();
                        if (this.bindingStrain >= maxStrain) {
                            if (AppliedDemonologyConfig.SERVER.enableBreach.get()) {
                                triggerBreach(level, pos);
                                return;
                            } else {
                                this.bindingStrain = maxStrain;
                            }
                        }
                    }

                    if (this.activeProcessTicks >= this.activeTotalTicks) {
                        enqueueOutputs(this.activeOutput);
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
        } else if (this.bindingStrain > 0.0f) {
            if (!AppliedDemonologyConfig.SERVER.enableStrain.get()) {
                this.bindingStrain = 0.0f;
            } else {
                this.bindingStrain = Math.max(0.0f, this.bindingStrain - (float) (double) AppliedDemonologyConfig.SERVER.strainDecayPerTick.get());
            }
        }

        syncStrainFraction();
        updateBlockState();
    }

    private void enqueueOutputs(ItemStack stack) {
        int remaining = stack.getCount();
        int maxStack = Math.max(1, stack.getMaxStackSize());
        while (remaining > 0) {
            int batch = Math.min(remaining, maxStack);
            ItemStack split = stack.copy();
            split.setCount(batch);
            this.pendingOutputs.add(split);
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

    private void syncStrainFraction() {
        float maxStrain = (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get();
        float fraction = maxStrain > 0.0f ? Math.min(1.0f, this.bindingStrain / maxStrain) : 0.0f;
        if (!this.breached && (Math.round(fraction * 100) != Math.round(this.strainFraction * 100)
                || (fraction == 0.0f && this.strainFraction != 0.0f))) {
            this.strainFraction = fraction;
            markForUpdate();
        }
    }

    private void updateBlockState() {
        if (this.level != null && !this.level.isClientSide) {
            BlockState current = this.level.getBlockState(this.worldPosition);
            if (current.getBlock() instanceof SpiritProcessingChamberBlock) {
                boolean active = isProcessing() && !this.breached && hasBoundSpirit();
                BlockState next = current
                        .setValue(SpiritProcessingChamberBlock.ACTIVE, active)
                        .setValue(SpiritProcessingChamberBlock.BREACHED, this.breached);
                if (!next.equals(current)) {
                    this.level.setBlock(this.worldPosition, next, 3);
                }
            }
        }
    }

    private BoundSpiritData toBoundSpiritData() {
        if (!this.breached && !hasBoundSpirit()) {
            return BoundSpiritData.EMPTY;
        }
        return new BoundSpiritData(
                this.boundTier,
                this.boundSpiritName,
                Optional.ofNullable(this.boundSpiritTag).map(CompoundTag::copy),
                this.breached
        );
    }

    private void applyBoundSpiritData(@Nullable BoundSpiritData data) {
        if (data == null || data.isEmpty()) {
            return;
        }
        this.breached = data.breached();
        if (!this.breached && data.tier() != SpiritTier.NONE && data.spiritTag().isPresent()) {
            this.boundTier = data.tier();
            this.boundSpiritTag = data.spiritTag().get().copy();
            this.boundSpiritName = data.spiritName();
        } else {
            this.boundTier = SpiritTier.NONE;
            this.boundSpiritTag = null;
            this.boundSpiritName = "";
        }
        this.bindingStrain = 0.0f;
        this.strainFraction = 0.0f;
        clearEscapedData();
        setChanged();
        updateBlockState();
        markForUpdate();
    }

    @Override
    public void exportSettings(SettingsFrom mode, DataComponentMap.Builder builder, @Nullable Player player) {
        super.exportSettings(mode, builder, player);
        if (mode == SettingsFrom.DISMANTLE_ITEM) {
            BoundSpiritData data = toBoundSpiritData();
            if (!data.isEmpty()) {
                builder.set(ModDataComponents.BOUND_SPIRIT.get(), data);
            }
        }
    }

    @Override
    public void importSettings(SettingsFrom mode, DataComponentMap input, @Nullable Player player) {
        super.importSettings(mode, input, player);
        if (mode == SettingsFrom.DISMANTLE_ITEM) {
            applyBoundSpiritData(input.get(ModDataComponents.BOUND_SPIRIT.get()));
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        BoundSpiritData data = toBoundSpiritData();
        if (!data.isEmpty()) {
            components.set(ModDataComponents.BOUND_SPIRIT.get(), data);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput componentInput) {
        super.applyImplicitComponents(componentInput);
        applyBoundSpiritData(componentInput.get(ModDataComponents.BOUND_SPIRIT.get()));
    }

    @Override
    protected void writeToStream(RegistryFriendlyByteBuf data) {
        super.writeToStream(data);
        data.writeEnum(this.boundTier);
        data.writeUtf(this.boundSpiritName);
        data.writeBoolean(this.breached);
        data.writeFloat(this.breached ? 0.0f : this.strainFraction);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(data, this.activeInput);
    }

    @Override
    protected boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean changed = super.readFromStream(data);
        this.boundTier = data.readEnum(SpiritTier.class);
        this.boundSpiritName = data.readUtf();
        this.breached = data.readBoolean();
        this.strainFraction = data.readFloat();
        this.activeInput = ItemStack.OPTIONAL_STREAM_CODEC.decode(data);
        return changed;
    }

    @Override
    public void saveAdditional(CompoundTag data, HolderLookup.Provider registries) {
        super.saveAdditional(data, registries);
        data.putBoolean("breached", this.breached);
        data.putFloat("bindingStrain", this.bindingStrain);
        data.putString("boundTier", this.boundTier.name());
        data.putString("boundSpiritName", this.boundSpiritName);
        if (this.boundSpiritTag != null) {
            data.put("boundSpirit", this.boundSpiritTag);
        }
        if (this.escapedSpiritUuid != null) {
            data.putUUID("escapedSpiritUuid", this.escapedSpiritUuid);
        }
        if (this.escapedSpiritTag != null) {
            data.put("escapedSpiritTag", this.escapedSpiritTag);
        }
        if (this.escapedTier != SpiritTier.NONE) {
            data.putString("escapedTier", this.escapedTier.name());
            data.putString("escapedSpiritName", this.escapedSpiritName);
        }
        if (!this.activeInput.isEmpty()) {
            data.put("activeInput", this.activeInput.save(registries));
        }
        if (!this.activeOutput.isEmpty()) {
            data.put("activeOutput", this.activeOutput.save(registries));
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
        this.breached = data.getBoolean("breached");
        this.bindingStrain = data.getFloat("bindingStrain");
        if (data.contains("boundTier")) {
            try {
                this.boundTier = SpiritTier.valueOf(data.getString("boundTier"));
            } catch (IllegalArgumentException e) {
                this.boundTier = SpiritTier.NONE;
            }
        }
        this.boundSpiritTag = data.contains("boundSpirit") ? data.getCompound("boundSpirit") : null;
        this.boundSpiritName = data.getString("boundSpiritName");
        if (this.boundSpiritName.isEmpty() && this.boundSpiritTag != null) {
            this.boundSpiritName = SpiritBreachHelper.extractSpiritName(this.boundSpiritTag, registries);
        }
        this.escapedSpiritUuid = data.hasUUID("escapedSpiritUuid") ? data.getUUID("escapedSpiritUuid") : null;
        this.escapedSpiritTag = data.contains("escapedSpiritTag") ? data.getCompound("escapedSpiritTag") : null;
        if (data.contains("escapedTier")) {
            try {
                this.escapedTier = SpiritTier.valueOf(data.getString("escapedTier"));
            } catch (IllegalArgumentException e) {
                this.escapedTier = SpiritTier.NONE;
            }
        } else {
            this.escapedTier = SpiritTier.NONE;
        }
        this.escapedSpiritName = data.getString("escapedSpiritName");
        this.activeInput = ItemStack.parseOptional(registries, data.getCompound("activeInput"));
        this.activeOutput = ItemStack.parseOptional(registries, data.getCompound("activeOutput"));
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
        float maxStrain = AppliedDemonologyConfig.SERVER_SPEC.isLoaded()
                ? (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get()
                : 1200.0f;
        this.strainFraction = maxStrain > 0.0f ? Math.min(1.0f, this.bindingStrain / maxStrain) : 0.0f;
    }
}
