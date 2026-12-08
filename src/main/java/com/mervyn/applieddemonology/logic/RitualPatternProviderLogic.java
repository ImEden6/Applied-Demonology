package com.mervyn.applieddemonology.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import com.klikli_dev.modonomicon.api.multiblock.Multiblock;
import com.klikli_dev.modonomicon.data.MultiblockDataManager;
import com.klikli_dev.occultism.common.blockentity.GoldenSacrificialBowlBlockEntity;
import com.klikli_dev.occultism.common.blockentity.SacrificialBowlBlockEntity;
import com.klikli_dev.occultism.common.entity.job.SpiritJob;
import com.klikli_dev.occultism.common.entity.job.SpiritJobFactory;
import com.klikli_dev.occultism.common.entity.spirit.SpiritEntity;
import com.klikli_dev.occultism.common.ritual.CraftWithSpiritNameRitual;
import com.klikli_dev.occultism.common.ritual.Ritual;
import com.klikli_dev.occultism.crafting.recipe.RitualRecipe;
import com.klikli_dev.occultism.registry.OccultismDataComponents;
import com.klikli_dev.occultism.registry.OccultismItems;
import com.klikli_dev.occultism.registry.OccultismRecipes;
import com.klikli_dev.occultism.registry.OccultismSpiritJobs;
import com.klikli_dev.occultism.util.ItemNBTUtil;
import com.mervyn.applieddemonology.block.RitualPatternProviderBlock;
import com.mervyn.applieddemonology.crafting.RitualProviderTier;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public class RitualPatternProviderLogic extends PatternProviderLogic {
    private static final String PAUSED = "ritual_paused";

    private final IManagedGridNode mainNode;
    private final PatternProviderLogicHost host;

    private boolean casting = false;
    private ItemStack castingItem = ItemStack.EMPTY;
    private ItemStack pendingOutput = ItemStack.EMPTY;
    @Nullable
    private ResourceLocation activeRecipeId;
    private int ritualElapsedTicks = 0;
    private int ritualDurationTicks = 0;
    private int ingredientIntervalTicks = 20;
    private int nextIngredientTick = 20;

    @Nullable
    private ResourceLocation detectedPentacleId;
    private String lastRejectReason = "";
    private String expectedPentacleId = "";

    private final List<BlockPos> cachedSecondaryBowlPositions = new ArrayList<>();
    private final List<BlockPos> activeBowlPositions = new ArrayList<>();
    private final List<IPatternDetails> wrappedPatterns = new ArrayList<>();
    private boolean patternsDirty = true;
    private long lastScanTime = -100L;

    public RitualPatternProviderLogic(IManagedGridNode mainNode, PatternProviderLogicHost host) {
        super(mainNode, host);
        this.mainNode = mainNode;
        this.host = host;
    }

    @Override
    public void updatePatterns() {
        this.patternsDirty = true;
        super.updatePatterns();
        rebuildWrappedPatterns();
        ICraftingProvider.requestUpdate(this.mainNode);
    }

    @Override
    public List<IPatternDetails> getAvailablePatterns() {
        if (this.patternsDirty) {
            rebuildWrappedPatterns();
        }
        return this.wrappedPatterns;
    }

    private void rebuildWrappedPatterns() {
        this.wrappedPatterns.clear();
        for (IPatternDetails pattern : super.getAvailablePatterns()) {
            this.wrappedPatterns.add(RitualPatternDetails.wrapIfNeeded(pattern));
        }
        this.patternsDirty = false;
    }

    public ItemStack getCastingItem() {
        return castingItem;
    }

    public void setCastingItem(ItemStack stack) {
        this.castingItem = stack;
    }

    public boolean isCasting() {
        return casting;
    }

    public boolean isPaused() {
        return casting && PAUSED.equals(lastRejectReason);
    }

    public boolean hasPendingOutput() {
        return !pendingOutput.isEmpty();
    }

    public float getProgress() {
        if (!casting || ritualDurationTicks <= 0) {
            return 0.0f;
        }
        return Math.min(1.0f, (float) ritualElapsedTicks / ritualDurationTicks);
    }

    @Nullable
    public ResourceLocation getDetectedPentacleId() {
        return detectedPentacleId;
    }

    public void setDetectedPentacleId(@Nullable ResourceLocation id) {
        this.detectedPentacleId = id;
    }

    public String getLastRejectReason() {
        return lastRejectReason;
    }

    public String getExpectedPentacleId() {
        return expectedPentacleId;
    }

    public List<BlockPos> getCachedSecondaryBowlPositions() {
        return Collections.unmodifiableList(cachedSecondaryBowlPositions);
    }

    public void setCachedSecondaryBowlPositions(List<BlockPos> positions) {
        this.cachedSecondaryBowlPositions.clear();
        this.cachedSecondaryBowlPositions.addAll(positions);
    }

    public List<BlockPos> getActiveBowlPositions() {
        return Collections.unmodifiableList(activeBowlPositions);
    }

    public void setActiveBowlPositions(List<BlockPos> positions) {
        this.activeBowlPositions.clear();
        this.activeBowlPositions.addAll(positions);
    }

    @Override
    public void addDrops(List<ItemStack> drops) {
        super.addDrops(drops);
        if (!this.castingItem.isEmpty()) {
            drops.add(this.castingItem);
        }
        if (!this.pendingOutput.isEmpty()) {
            drops.add(this.pendingOutput);
        }
    }

    @Override
    public void clearContent() {
        super.clearContent();
        this.casting = false;
        this.activeRecipeId = null;
        this.castingItem = ItemStack.EMPTY;
        this.pendingOutput = ItemStack.EMPTY;
        this.activeBowlPositions.clear();
    }

    public void scanEnvironment() {
        BlockEntity hostBe = host.getBlockEntity();
        Level level = hostBe.getLevel();
        if (level == null) {
            return;
        }

        this.lastScanTime = level.getGameTime();
        BlockPos hostPos = hostBe.getBlockPos();

        this.cachedSecondaryBowlPositions.clear();
        int range = Ritual.SACRIFICIAL_BOWL_RANGE;
        for (BlockPos pos : BlockPos.betweenClosed(hostPos.offset(-range, -2, -range), hostPos.offset(range, 2, range))) {
            if (pos.equals(hostPos)) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof SacrificialBowlBlockEntity && !(be instanceof GoldenSacrificialBowlBlockEntity)) {
                this.cachedSecondaryBowlPositions.add(pos.immutable());
            }
        }

        ResourceLocation foundPentacle = null;
        Set<ResourceLocation> checked = new HashSet<>();
        for (var holder : level.getRecipeManager().getAllRecipesFor(OccultismRecipes.RITUAL_TYPE.get())) {
            ResourceLocation pentacleId = holder.value().getPentacleId();
            if (pentacleId == null || !checked.add(pentacleId)) {
                continue;
            }
            Multiblock multiblock = MultiblockDataManager.get().getMultiblock(pentacleId);
            if (multiblock != null && multiblock.validate(level, hostPos) != null) {
                foundPentacle = pentacleId;
                break;
            }
        }
        this.detectedPentacleId = foundPentacle;
    }

    @Override
    public boolean isBusy() {
        if (this.casting || !this.pendingOutput.isEmpty()) {
            return true;
        }
        Level level = host.getBlockEntity().getLevel();
        if (level == null) {
            return true;
        }
        if (level.getGameTime() - this.lastScanTime > 40L) {
            scanEnvironment();
        }
        return super.isBusy();
    }

    private record MatchedInputs(ItemStack activation, List<ItemStack> secondaries) {
    }

    private record RitualMatch(RecipeHolder<RitualRecipe> recipe, ItemStack activation, List<ItemStack> secondaries) {
    }

    @Override
    public boolean pushPattern(IPatternDetails patternDetails, KeyCounter[] inputHolder) {
        if (this.casting || !this.pendingOutput.isEmpty() || !this.mainNode.isActive()) {
            return false;
        }

        BlockEntity hostBe = host.getBlockEntity();
        Level level = hostBe.getLevel();
        if (level == null) {
            return false;
        }
        BlockPos hostPos = hostBe.getBlockPos();

        scanEnvironment();

        List<ItemStack> patternInputs = flattenInputs(inputHolder);
        AEItemKey desiredOutput = patternDetails.getPrimaryOutput().what() instanceof AEItemKey outKey ? outKey : null;
        RitualMatch match = findMatchingRitual(level, hostPos, patternInputs, desiredOutput);
        if (match == null) {
            return false;
        }

        if (!fillSecondaryBowls(level, hostPos, match.secondaries())) {
            return false;
        }

        startCasting(level, hostPos, hostBe, match);
        return true;
    }

    private List<ItemStack> flattenInputs(KeyCounter[] inputHolder) {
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
        return patternInputs;
    }

    @Nullable
    private MatchedInputs matchRecipeInputs(RitualRecipe recipe, List<ItemStack> patternInputs) {
        for (int i = 0; i < patternInputs.size(); i++) {
            ItemStack candidate = patternInputs.get(i);
            if (!recipe.getActivationItem().test(candidate)) {
                continue;
            }
            List<ItemStack> remaining = new ArrayList<>(patternInputs);
            remaining.remove(i);

            List<ItemStack> matchedForRecipe = new ArrayList<>();
            boolean allFound = true;

            for (Ingredient needed : recipe.getIngredients()) {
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
                return new MatchedInputs(candidate, matchedForRecipe);
            }
        }
        return null;
    }

    private boolean matchesDesiredOutput(RitualRecipe recipe, @Nullable AEItemKey desiredOutput, Level level) {
        if (desiredOutput == null) {
            return true;
        }
        ItemStack recipeOut = recipe.getResultItem(level.registryAccess());
        if (desiredOutput.getItem() == OccultismItems.FLAME_AUTOMATION.get()) {
            if (!isNonItemRitual(recipe, recipeOut)) {
                return false;
            }
            ItemStack expectedFlame = createAutomationFlame(recipe);
            String desiredName = ItemNBTUtil.getBoundSpiritName(desiredOutput.toStack());
            String expectedName = ItemNBTUtil.getBoundSpiritName(expectedFlame);
            return desiredName.isEmpty() || desiredName.equals(expectedName);
        }
        return recipeOut.isEmpty() || desiredOutput.matches(recipeOut);
    }

    @Nullable
    private RitualMatch findMatchingRitual(Level level, BlockPos hostPos, List<ItemStack> patternInputs,
            @Nullable AEItemKey desiredOutput) {
        var recipes = level.getRecipeManager().getAllRecipesFor(OccultismRecipes.RITUAL_TYPE.get());
        String rejection = "";
        String expectedPentacle = "";

        for (var holder : recipes) {
            RitualRecipe r = holder.value();
            MatchedInputs inputs = matchRecipeInputs(r, patternInputs);
            if (inputs == null || !matchesDesiredOutput(r, desiredOutput, level)) {
                continue;
            }
            if (r.requiresSacrifice()) {
                rejection = "requires_sacrifice";
                continue;
            }
            if (r.requiresItemUse()) {
                rejection = "requires_item_use";
                continue;
            }
            Multiblock pentacle = r.getPentacle();
            if (pentacle == null || pentacle.validate(level, hostPos) == null) {
                rejection = this.detectedPentacleId == null ? "no_pentacle" : "wrong_pentacle";
                expectedPentacle = r.getPentacleId() != null ? r.getPentacleId().toString() : "";
                continue;
            }
            return new RitualMatch(holder, inputs.activation(), inputs.secondaries());
        }

        if (!rejection.isEmpty()) {
            this.lastRejectReason = rejection;
            this.expectedPentacleId = expectedPentacle;
            playRejectEffects(level, hostPos);
            this.host.saveChanges();
        }
        return null;
    }

    private boolean fillSecondaryBowls(Level level, BlockPos hostPos, List<ItemStack> secondaryItems) {
        List<SacrificialBowlBlockEntity> emptySecondaryBowls = new ArrayList<>();
        for (BlockPos pos : this.cachedSecondaryBowlPositions) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof SacrificialBowlBlockEntity sbe && sbe.itemStackHandler.getStackInSlot(0).isEmpty()) {
                emptySecondaryBowls.add(sbe);
            }
        }

        if (secondaryItems.size() > emptySecondaryBowls.size()) {
            this.lastRejectReason = "not_enough_bowls";
            this.expectedPentacleId = "";
            playRejectEffects(level, hostPos);
            this.host.saveChanges();
            return false;
        }

        List<SacrificialBowlBlockEntity> filledBowls = new ArrayList<>();
        this.activeBowlPositions.clear();
        for (int i = 0; i < secondaryItems.size(); i++) {
            SacrificialBowlBlockEntity bowl = emptySecondaryBowls.get(i);
            if (!bowl.itemStackHandler.insertItem(0, secondaryItems.get(i), false).isEmpty()) {
                clearBowls(filledBowls);
                this.activeBowlPositions.clear();
                return false;
            }
            filledBowls.add(bowl);
            this.activeBowlPositions.add(bowl.getBlockPos().immutable());
        }
        return true;
    }

    private void startCasting(Level level, BlockPos hostPos, BlockEntity hostBe, RitualMatch match) {
        RitualRecipe recipe = match.recipe().value();
        RitualProviderTier tier = hostBe.getBlockState().getBlock() instanceof RitualPatternProviderBlock rpp
                ? rpp.getTier()
                : RitualProviderTier.BASE;
        double speedMult = Math.max(0.1, tier.getSpeedMultiplier());
        this.casting = true;
        this.activeRecipeId = match.recipe().id();
        this.castingItem = match.activation().copy();
        this.ritualElapsedTicks = 0;
        this.ritualDurationTicks = Math.max(20, (int) Math.round((recipe.getDuration() * 20.0) / speedMult));
        int ingredientCount = Math.max(1, this.activeBowlPositions.size());
        this.ingredientIntervalTicks = Math.max(10, this.ritualDurationTicks / (ingredientCount + 1));
        this.nextIngredientTick = this.ingredientIntervalTicks;
        this.lastRejectReason = "";
        this.expectedPentacleId = "";
        this.detectedPentacleId = recipe.getPentacleId();

        playStartEffects(level, hostPos);
        this.host.saveChanges();
    }

    public boolean serverTick(Level level, BlockPos pos, IActionSource actionSource) {
        boolean stateChanged = false;

        if (!this.pendingOutput.isEmpty()) {
            if (tryReturnItem(this.pendingOutput, actionSource)) {
                this.pendingOutput = ItemStack.EMPTY;
                this.lastRejectReason = "";
                this.host.saveChanges();
                stateChanged = true;
            } else {
                this.lastRejectReason = "output_full";
            }
            return stateChanged;
        }

        if (!this.casting) {
            if (level.getGameTime() - this.lastScanTime >= 40L) {
                ResourceLocation prev = this.detectedPentacleId;
                int prevBowls = this.cachedSecondaryBowlPositions.size();
                scanEnvironment();
                if ((prev == null) != (this.detectedPentacleId == null)
                        || (prev != null && !prev.equals(this.detectedPentacleId))
                        || prevBowls != this.cachedSecondaryBowlPositions.size()) {
                    stateChanged = true;
                }
            }
            return stateChanged;
        }

        RecipeHolder<RitualRecipe> holder = resolveActiveRecipe(level);
        if (holder == null) {
            rollbackRitual(level, pos, actionSource, "pentacle_broken");
            return true;
        }

        RitualRecipe recipe = holder.value();
        boolean paused = isPaused();
        if (paused ? level.getGameTime() % 20 == 0 : this.ritualElapsedTicks % 20 == 0) {
            Multiblock pentacle = recipe.getPentacle();
            boolean intact = pentacle != null && pentacle.validate(level, pos) != null;
            if (intact == paused) {
                this.lastRejectReason = intact ? "" : PAUSED;
                if (!intact) {
                    playRejectEffects(level, pos);
                }
                this.host.saveChanges();
                return true;
            }
        }
        if (paused) {
            return false;
        }

        this.ritualElapsedTicks++;

        if (!this.activeBowlPositions.isEmpty() && this.ritualElapsedTicks >= this.nextIngredientTick) {
            BlockPos bowlPos = this.activeBowlPositions.remove(0);
            BlockEntity be = level.getBlockEntity(bowlPos);
            if (be instanceof SacrificialBowlBlockEntity sbe) {
                ItemStack bowlStack = sbe.itemStackHandler.getStackInSlot(0);
                if (!bowlStack.isEmpty()) {
                    sbe.itemStackHandler.setStackInSlot(0, ItemStack.EMPTY);
                    if (level instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.WITCH,
                                bowlPos.getX() + 0.5, bowlPos.getY() + 0.6, bowlPos.getZ() + 0.5,
                                8, 0.15, 0.2, 0.15, 0.04);
                        serverLevel.playSound(null, bowlPos, SoundEvents.AMETHYST_BLOCK_CHIME,
                                SoundSource.BLOCKS, 0.5f, 1.3f);
                    }
                }
            }
            this.nextIngredientTick += this.ingredientIntervalTicks;
            stateChanged = true;
        }

        if (this.ritualElapsedTicks >= this.ritualDurationTicks) {
            completeRitual(level, pos, recipe, actionSource);
            return true;
        }

        return stateChanged;
    }

    private void completeRitual(Level level, BlockPos pos, RitualRecipe recipe, IActionSource actionSource) {
        for (BlockPos bowlPos : this.activeBowlPositions) {
            BlockEntity be = level.getBlockEntity(bowlPos);
            if (be instanceof SacrificialBowlBlockEntity sbe) {
                sbe.itemStackHandler.setStackInSlot(0, ItemStack.EMPTY);
            }
        }
        this.activeBowlPositions.clear();

        ItemStack result = recipe.assemble(new SingleRecipeInput(this.castingItem), level.registryAccess());
        if (result.isEmpty()) {
            result = recipe.getResultItem(level.registryAccess()).copy();
        }
        if (isNonItemRitual(recipe, result)) {
            executeNonItemRitual(level, pos, recipe);
            result = createAutomationFlame(recipe);
        } else if (!result.isEmpty() && recipe.getRitual() instanceof CraftWithSpiritNameRitual
                && this.castingItem.has(OccultismDataComponents.SPIRIT_NAME.get())) {
            String spiritName = this.castingItem.get(OccultismDataComponents.SPIRIT_NAME.get());
            if (spiritName != null && !spiritName.isEmpty() && !result.has(OccultismDataComponents.SPIRIT_NAME.get())) {
                result.set(OccultismDataComponents.SPIRIT_NAME.get(), spiritName);
            }
        }

        this.casting = false;
        this.activeRecipeId = null;
        this.castingItem = ItemStack.EMPTY;
        this.ritualElapsedTicks = 0;
        this.ritualDurationTicks = 0;

        if (!result.isEmpty() && !tryReturnItem(result, actionSource)) {
            this.pendingOutput = result;
            this.lastRejectReason = "output_full";
        } else {
            this.lastRejectReason = "";
        }

        playCompleteEffects(level, pos);
        this.host.saveChanges();
    }

    private static boolean isNonItemRitual(RitualRecipe recipe, ItemStack recipeOut) {
        return recipeOut.isEmpty()
                || recipeOut.is(OccultismItems.JEI_DUMMY_NONE.get())
                || recipe.getEntityToSummon() != null;
    }

    public static ItemStack createAutomationFlame(RitualRecipe recipe) {
        ItemStack flame = OccultismItems.FLAME_AUTOMATION.toStack();
        String dummyStr = recipe.getRitualDummy().toString();
        String ritualName = dummyStr.length() > 2
                ? dummyStr.substring(2).replace("occultism:ritual_dummy/", "")
                : dummyStr;
        ItemNBTUtil.setBoundSpiritName(flame, ritualName);
        return flame;
    }

    private void executeNonItemRitual(Level level, BlockPos pos, RitualRecipe recipe) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        EntityType<?> entityType = recipe.getEntityToSummon();
        if (entityType != null) {
            int count = Math.max(1, recipe.getSummonNumber());
            CompoundTag extraNbt = recipe.getEntityNbt();
            for (int i = 0; i < count; i++) {
                Entity entity = entityType.create(serverLevel);
                if (entity == null) {
                    continue;
                }
                if (extraNbt != null && !extraNbt.isEmpty()) {
                    CompoundTag merged = new CompoundTag();
                    entity.saveWithoutId(merged);
                    merged.merge(extraNbt);
                    entity.load(merged);
                }
                if (entity instanceof SpiritEntity spirit) {
                    if (recipe.getSpiritMaxAge() >= 0) {
                        spirit.setSpiritMaxAge(recipe.getSpiritMaxAge());
                    }
                    if (recipe.getSpiritJobType() != null) {
                        SpiritJobFactory jobFactory = OccultismSpiritJobs.REGISTRY.get(recipe.getSpiritJobType());
                        if (jobFactory != null) {
                            SpiritJob job = jobFactory.create(spirit);
                            job.init();
                            spirit.setJob(job);
                        }
                    }
                    if (this.castingItem.has(OccultismDataComponents.SPIRIT_NAME.get())) {
                        String name = this.castingItem.get(OccultismDataComponents.SPIRIT_NAME.get());
                        if (name != null && !name.isEmpty()) {
                            spirit.setCustomName(net.minecraft.network.chat.Component.literal(name));
                        }
                    }
                }
                double ox = (serverLevel.random.nextDouble() - 0.5) * 0.4;
                double oz = (serverLevel.random.nextDouble() - 0.5) * 0.4;
                entity.moveTo(pos.getX() + 0.5 + ox, pos.getY() + 1.0, pos.getZ() + 0.5 + oz,
                        serverLevel.random.nextFloat() * 360.0f, 0.0f);
                serverLevel.addFreshEntity(entity);
            }
        }
        String cmd = recipe.getCommand();
        if (cmd != null && !cmd.isEmpty() && serverLevel.getServer() != null) {
            var cmdSource = serverLevel.getServer().createCommandSourceStack()
                    .withLevel(serverLevel)
                    .withPosition(pos.getCenter())
                    .withSuppressedOutput();
            serverLevel.getServer().getCommands().performPrefixedCommand(cmdSource, cmd);
        }
    }

    private void rollbackRitual(Level level, BlockPos pos, IActionSource actionSource, String reason) {
        for (BlockPos bowlPos : this.activeBowlPositions) {
            BlockEntity be = level.getBlockEntity(bowlPos);
            if (be instanceof SacrificialBowlBlockEntity sbe) {
                ItemStack stack = sbe.itemStackHandler.getStackInSlot(0);
                if (!stack.isEmpty()) {
                    if (tryReturnItem(stack, actionSource)) {
                        sbe.itemStackHandler.setStackInSlot(0, ItemStack.EMPTY);
                    }
                }
            }
        }
        this.activeBowlPositions.clear();

        if (!this.castingItem.isEmpty() && !tryReturnItem(this.castingItem, actionSource)) {
            this.pendingOutput = this.castingItem;
        }

        this.casting = false;
        this.activeRecipeId = null;
        this.castingItem = ItemStack.EMPTY;
        this.ritualElapsedTicks = 0;
        this.ritualDurationTicks = 0;
        this.lastRejectReason = reason;

        playRejectEffects(level, pos);
        this.host.saveChanges();
    }

    private boolean tryReturnItem(ItemStack stack, IActionSource actionSource) {
        if (stack.isEmpty()) {
            return true;
        }
        AEItemKey key = AEItemKey.of(stack);
        long inserted = getReturnInv().insert(key, stack.getCount(), Actionable.MODULATE, actionSource);
        if (inserted >= stack.getCount()) {
            return true;
        }
        if (inserted > 0) {
            stack.shrink((int) inserted);
        }
        return false;
    }

    @Nullable
    private RecipeHolder<RitualRecipe> resolveActiveRecipe(Level level) {
        if (this.activeRecipeId == null) {
            return null;
        }
        Optional<RecipeHolder<?>> opt = level.getRecipeManager().byKey(this.activeRecipeId);
        if (opt.isPresent() && opt.get().value() instanceof RitualRecipe) {
            @SuppressWarnings("unchecked")
            RecipeHolder<RitualRecipe> cast = (RecipeHolder<RitualRecipe>) opt.get();
            return cast;
        }
        return null;
    }

    private void clearBowls(List<SacrificialBowlBlockEntity> bowls) {
        for (SacrificialBowlBlockEntity bowl : bowls) {
            bowl.itemStackHandler.setStackInSlot(0, ItemStack.EMPTY);
        }
    }

    private void playStartEffects(Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.7f, 1.25f);
            serverLevel.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    18, 0.4, 0.3, 0.4, 0.15);
        }
    }

    private void playCompleteEffects(Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6f, 1.35f);
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    20, 0.35, 0.35, 0.35, 0.05);
        }
    }

    private void playRejectEffects(Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.7f, 0.75f);
            serverLevel.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5,
                    12, 0.3, 0.2, 0.3, 0.02);
        }
    }

    @Override
    public void writeToNBT(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeToNBT(tag, registries);
        tag.putBoolean("casting", this.casting);
        tag.putInt("ritualElapsedTicks", this.ritualElapsedTicks);
        tag.putInt("ritualDurationTicks", this.ritualDurationTicks);
        tag.putInt("ingredientIntervalTicks", this.ingredientIntervalTicks);
        tag.putInt("nextIngredientTick", this.nextIngredientTick);
        tag.putString("lastRejectReason", this.lastRejectReason);
        tag.putString("expectedPentacleId", this.expectedPentacleId);
        if (!this.castingItem.isEmpty()) {
            tag.put("castingItem", this.castingItem.save(registries));
        }
        if (!this.pendingOutput.isEmpty()) {
            tag.put("pendingOutput", this.pendingOutput.save(registries));
        }
        if (this.activeRecipeId != null) {
            tag.putString("activeRecipeId", this.activeRecipeId.toString());
        }
        if (this.detectedPentacleId != null) {
            tag.putString("detectedPentacleId", this.detectedPentacleId.toString());
        }
        ListTag bowlsTag = new ListTag();
        for (BlockPos p : this.activeBowlPositions) {
            bowlsTag.add(LongTag.valueOf(p.asLong()));
        }
        tag.put("activeBowls", bowlsTag);
    }

    @Override
    public void readFromNBT(CompoundTag tag, HolderLookup.Provider registries) {
        super.readFromNBT(tag, registries);
        this.casting = tag.getBoolean("casting");
        this.ritualElapsedTicks = tag.getInt("ritualElapsedTicks");
        this.ritualDurationTicks = tag.getInt("ritualDurationTicks");
        this.ingredientIntervalTicks = tag.getInt("ingredientIntervalTicks");
        this.nextIngredientTick = tag.getInt("nextIngredientTick");
        this.lastRejectReason = tag.getString("lastRejectReason");
        this.expectedPentacleId = tag.getString("expectedPentacleId");
        this.castingItem = ItemStack.parseOptional(registries, tag.getCompound("castingItem"));
        this.pendingOutput = ItemStack.parseOptional(registries, tag.getCompound("pendingOutput"));
        this.activeRecipeId = tag.contains("activeRecipeId") ? ResourceLocation.tryParse(tag.getString("activeRecipeId")) : null;
        this.detectedPentacleId = tag.contains("detectedPentacleId") ? ResourceLocation.tryParse(tag.getString("detectedPentacleId")) : null;
        this.activeBowlPositions.clear();
        ListTag bowlsTag = tag.getList("activeBowls", Tag.TAG_LONG);
        for (int i = 0; i < bowlsTag.size(); i++) {
            this.activeBowlPositions.add(BlockPos.of(((LongTag) bowlsTag.get(i)).getAsLong()));
        }
    }
}
