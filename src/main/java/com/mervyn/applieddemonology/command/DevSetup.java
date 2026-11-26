package com.mervyn.applieddemonology.command;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.klikli_dev.modonomicon.api.multiblock.Multiblock;
import com.klikli_dev.modonomicon.data.MultiblockDataManager;
import com.klikli_dev.occultism.common.blockentity.GoldenSacrificialBowlBlockEntity;
import com.klikli_dev.occultism.common.item.spirit.BookOfBindingBoundItem;
import com.klikli_dev.occultism.crafting.recipe.RitualRecipe;
import com.klikli_dev.occultism.registry.OccultismBlocks;
import com.klikli_dev.occultism.registry.OccultismDataComponents;
import com.klikli_dev.occultism.util.TextUtil;
import com.mervyn.applieddemonology.blockentity.ContainmentCraftingBlockEntity;
import com.mervyn.applieddemonology.blockentity.RitualPatternProviderBlockEntity;
import com.mervyn.applieddemonology.crafting.SpiritTier;
import com.mervyn.applieddemonology.registry.ModBlocks;

import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.StorageCell;
import appeng.api.util.AEColor;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class DevSetup {
    private static final List<String> CRAFTING_RECIPES = List.of(
            "minecraft:iron_block",
            "minecraft:iron_ingot_from_iron_block",
            "minecraft:stick",
            "minecraft:crafting_table",
            "minecraft:furnace",
            "minecraft:chest",
            "minecraft:iron_pickaxe"
    );

    private static final List<String> RITUAL_RECIPES = List.of(
            "occultism:ritual/craft_infused_lenses",
            "occultism:ritual/craft_gray_paste",
            "occultism:ritual/craft_witherite_dust",
            "occultism:ritual/craft_stabilizer_tier4"
    );

    private static final List<String> PENTACLES = List.of(
            "craft_foliot",
            "craft_djinni",
            "craft_afrit",
            "craft_marid"
    );

    private static final int[][] SECONDARY_BOWL_OFFSETS = {
            {-2, 0}, {-1, 0}, {1, 0}, {2, 0},
            {0, 1}, {0, 2},
            {-3, -3}, {3, -3}, {-3, 3}, {3, 3}
    };

    public static int run(CommandSourceStack source, @Nullable BlockPos explicitOrigin) {
        ServerLevel level = source.getLevel();
        ServerPlayer player = source.getPlayer();
        BlockPos hub;
        if (explicitOrigin != null) {
            hub = explicitOrigin;
        } else if (player != null) {
            hub = player.blockPosition().offset(0, 0, 4);
        } else {
            source.sendFailure(Component.literal("Specify [pos] when not run by a player"));
            return 0;
        }

        BlockPos pentacleCenter = hub.offset(0, 0, 14);
        BlockState floor = OccultismBlocks.OTHERSTONE.get().defaultBlockState();

        clearAndFloor(level, hub.offset(-7, 0, -2), hub.offset(5, 4, 2), floor);
        clearAndFloor(level, pentacleCenter.offset(-11, 0, -11), pentacleCenter.offset(11, 5, 11), floor);

        Multiblock maridPentacle = MultiblockDataManager.get()
                .getMultiblock(ResourceLocation.fromNamespaceAndPath("occultism", "craft_marid"));
        if (maridPentacle != null) {
            maridPentacle.place(level, pentacleCenter, Rotation.NONE);
        }

        if (!(level.getBlockEntity(pentacleCenter) instanceof GoldenSacrificialBowlBlockEntity)) {
            level.setBlock(pentacleCenter, OccultismBlocks.GOLDEN_SACRIFICIAL_BOWL.get().defaultBlockState(), 3);
        }

        level.setBlock(pentacleCenter.above(3), floor, 3);
        BlockState downBowl = OccultismBlocks.SACRIFICIAL_BOWL.get().defaultBlockState();
        if (downBowl.hasProperty(BlockStateProperties.FACING)) {
            downBowl = downBowl.setValue(BlockStateProperties.FACING, Direction.DOWN);
        }
        level.setBlock(pentacleCenter.above(2), downBowl, 3);

        BlockState upBowl = OccultismBlocks.SACRIFICIAL_BOWL.get().defaultBlockState();
        if (upBowl.hasProperty(BlockStateProperties.FACING)) {
            upBowl = upBowl.setValue(BlockStateProperties.FACING, Direction.UP);
        }
        for (int[] off : SECONDARY_BOWL_OFFSETS) {
            level.setBlock(pentacleCenter.offset(off[0], 0, off[1]), upBowl, 3);
        }

        level.setBlock(hub, AEBlocks.CONTROLLER.block().defaultBlockState(), 3);
        level.setBlock(hub.offset(-1, 0, 0), AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(), 3);
        level.setBlock(hub.offset(1, 0, 0), AEBlocks.DRIVE.block().defaultBlockState(), 3);

        for (int dx = -6; dx <= 1; dx++) {
            placeSmartCable(level, hub.offset(dx, 0, -1), player);
        }
        PartHelper.setPart(level, hub.offset(-1, 0, -1), Direction.NORTH, player, AEParts.PATTERN_ACCESS_TERMINAL.asItem());
        PartHelper.setPart(level, hub.offset(0, 0, -1), Direction.NORTH, player, AEParts.CRAFTING_TERMINAL.asItem());
        PartHelper.setPart(level, hub.offset(1, 0, -1), Direction.NORTH, player, AEParts.PATTERN_ENCODING_TERMINAL.asItem());

        placeCpu(level, hub.offset(-3, 0, 0), AEBlocks.CRAFTING_STORAGE_64K.block().defaultBlockState(),
                SpiritTier.FOLIOT, SpiritTier.DJINNI);
        placeCpu(level, hub.offset(-6, 0, 0), AEBlocks.CRAFTING_STORAGE_256K.block().defaultBlockState(),
                SpiritTier.AFRIT, SpiritTier.MARID);

        placeSmartCable(level, hub.offset(2, 0, 0), player);
        BlockPos craftingProviderPos = hub.offset(3, 0, 0);
        level.setBlock(craftingProviderPos, AEBlocks.PATTERN_PROVIDER.block().defaultBlockState(), 3);
        BlockState assembler = AEBlocks.MOLECULAR_ASSEMBLER.block().defaultBlockState();
        level.setBlock(craftingProviderPos.above(), assembler, 3);
        level.setBlock(craftingProviderPos.east(), assembler, 3);
        level.setBlock(craftingProviderPos.north(), assembler, 3);
        level.setBlock(craftingProviderPos.south(), assembler, 3);

        BlockPos ritualProviderPos = pentacleCenter.offset(0, 0, -2);
        level.setBlock(ritualProviderPos, ModBlocks.RITUAL_PATTERN_PROVIDER.get().defaultBlockState(), 3);

        placeSmartCable(level, hub.below(1), player);
        for (int dz = 0; dz <= 12; dz++) {
            placeSmartCable(level, hub.offset(0, -2, dz), player);
        }
        placeSmartCable(level, ritualProviderPos.below(1), player);

        Map<Item, Long> stock = new LinkedHashMap<>();
        stock.put(Items.IRON_INGOT, 4096L);
        stock.put(Items.OAK_PLANKS, 4096L);
        stock.put(Items.COBBLESTONE, 4096L);
        stock.put(Items.GOLD_INGOT, 2048L);
        stock.put(Items.REDSTONE, 2048L);
        stock.put(Items.DIAMOND, 1024L);

        int craftingPatterns = loadCraftingPatterns(level, craftingProviderPos);
        int ritualPatterns = loadRitualPatterns(level, ritualProviderPos, stock);
        loadDriveCells(level, hub.offset(1, 0, 0), stock);

        int validPentacles = 0;
        for (String id : PENTACLES) {
            Multiblock mb = MultiblockDataManager.get()
                    .getMultiblock(ResourceLocation.fromNamespaceAndPath("occultism", id));
            if (mb != null && mb.validate(level, pentacleCenter) != null) {
                validPentacles++;
            }
        }

        int finalValid = validPentacles;
        source.sendSuccess(() -> Component.literal(String.format(
                "Test rig ready @ %s | 2 CPUs (Foliot+Djinni, Afrit+Marid) | %d craft + %d ritual patterns | pentacles valid: %d/%d",
                hub.toShortString(), craftingPatterns, ritualPatterns, finalValid, PENTACLES.size())), false);
        return 1;
    }

    private static void clearAndFloor(ServerLevel level, BlockPos min, BlockPos max, BlockState floor) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int z = min.getZ(); z <= max.getZ(); z++) {
                level.setBlock(new BlockPos(x, min.getY() - 1, z), floor, 3);
                for (int y = min.getY(); y <= max.getY(); y++) {
                    level.setBlock(new BlockPos(x, y, z), air, 3);
                }
            }
        }
    }

    private static void placeSmartCable(ServerLevel level, BlockPos pos, @Nullable ServerPlayer player) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        PartHelper.setPart(level, pos, null, player, AEParts.SMART_CABLE.item(AEColor.TRANSPARENT));
    }

    private static void placeCpu(ServerLevel level, BlockPos basePos, BlockState storageState,
            SpiritTier leftTier, SpiritTier rightTier) {
        level.setBlock(basePos, storageState, 3);
        level.setBlock(basePos.east(), AEBlocks.CRAFTING_MONITOR.block().defaultBlockState(), 3);
        BlockPos leftSccu = basePos.above();
        BlockPos rightSccu = basePos.east().above();
        BlockState sccuState = ModBlocks.CONTAINMENT_CRAFTING_UNIT.get().defaultBlockState();
        level.setBlock(leftSccu, sccuState, 3);
        level.setBlock(rightSccu, sccuState, 3);

        bindUnit(level, leftSccu, leftTier);
        bindUnit(level, rightSccu, rightTier);
    }

    private static void bindUnit(ServerLevel level, BlockPos pos, SpiritTier tier) {
        if (level.getBlockEntity(pos) instanceof ContainmentCraftingBlockEntity be) {
            EntityType<?> type = tier.getEntityType();
            if (type == null) {
                return;
            }
            Entity entity = type.create(level);
            if (entity == null) {
                return;
            }
            entity.setCustomName(Component.literal(TextUtil.generateName()));
            CompoundTag tag = new CompoundTag();
            entity.save(tag);
            be.bindSpirit(tag, tier);
        }
    }

    private static int loadCraftingPatterns(ServerLevel level, BlockPos providerPos) {
        if (!(level.getBlockEntity(providerPos) instanceof PatternProviderBlockEntity provider)) {
            return 0;
        }
        var inv = provider.getLogic().getPatternInv();
        int slot = 0;
        for (String id : CRAFTING_RECIPES) {
            var opt = level.getRecipeManager().byKey(ResourceLocation.parse(id));
            if (opt.isEmpty() || !(opt.get().value() instanceof CraftingRecipe craftingRecipe)) {
                continue;
            }
            @SuppressWarnings("unchecked")
            RecipeHolder<CraftingRecipe> holder = (RecipeHolder<CraftingRecipe>) opt.get();
            ItemStack[] matrix = new ItemStack[9];
            for (int i = 0; i < 9; i++) {
                matrix[i] = ItemStack.EMPTY;
            }
            NonNullList<Ingredient> ings = craftingRecipe.getIngredients();
            if (craftingRecipe instanceof ShapedRecipe shaped) {
                int w = shaped.getWidth();
                int h = shaped.getHeight();
                for (int r = 0; r < h; r++) {
                    for (int c = 0; c < w; c++) {
                        int idx = r * w + c;
                        if (idx < ings.size()) {
                            matrix[r * 3 + c] = firstItem(ings.get(idx));
                        }
                    }
                }
            } else {
                for (int i = 0; i < Math.min(9, ings.size()); i++) {
                    matrix[i] = firstItem(ings.get(i));
                }
            }
            ItemStack out = craftingRecipe.getResultItem(level.registryAccess()).copy();
            if (out.isEmpty()) {
                continue;
            }
            ItemStack pattern = PatternDetailsHelper.encodeCraftingPattern(holder, matrix, out, false, false);
            inv.setItemDirect(slot++, pattern);
        }
        provider.getLogic().updatePatterns();
        return slot;
    }

    private static int loadRitualPatterns(ServerLevel level, BlockPos providerPos, Map<Item, Long> stock) {
        if (!(level.getBlockEntity(providerPos) instanceof RitualPatternProviderBlockEntity provider)) {
            return 0;
        }
        var inv = provider.getLogic().getPatternInv();
        int slot = 0;
        for (String id : RITUAL_RECIPES) {
            var opt = level.getRecipeManager().byKey(ResourceLocation.parse(id));
            if (opt.isEmpty() || !(opt.get().value() instanceof RitualRecipe ritual)) {
                continue;
            }
            ItemStack activation = firstItem(ritual.getActivationItem());
            ItemStack result = ritual.getResultItem(level.registryAccess()).copy();
            if (activation.isEmpty() || result.isEmpty()) {
                continue;
            }

            Map<AEItemKey, Long> merged = new LinkedHashMap<>();
            merged.merge(AEItemKey.of(activation), 1L, Long::sum);
            stock.merge(activation.getItem(), 256L, Long::max);

            boolean missingIngredient = false;
            for (Ingredient ing : ritual.getIngredients()) {
                ItemStack stack = firstItem(ing);
                if (stack.isEmpty()) {
                    missingIngredient = true;
                    break;
                }
                merged.merge(AEItemKey.of(stack), 1L, Long::sum);
                stock.merge(stack.getItem(), 512L, Long::max);
            }
            if (missingIngredient) {
                continue;
            }

            List<GenericStack> inputs = new ArrayList<>();
            for (var entry : merged.entrySet()) {
                inputs.add(new GenericStack(entry.getKey(), entry.getValue()));
            }
            GenericStack output = GenericStack.fromItemStack(result);
            if (output == null) {
                continue;
            }
            ItemStack pattern = PatternDetailsHelper.encodeProcessingPattern(inputs, List.of(output));
            inv.setItemDirect(slot++, pattern);
        }
        provider.getLogic().updatePatterns();
        provider.getLogic().scanBowls();
        return slot;
    }

    private static void loadDriveCells(ServerLevel level, BlockPos drivePos, Map<Item, Long> stock) {
        if (!(level.getBlockEntity(drivePos) instanceof DriveBlockEntity drive)) {
            return;
        }
        ItemStack stockedCell = AEItems.ITEM_CELL_256K.stack();
        StorageCell cellInv = StorageCells.getCellInventory(stockedCell, null);
        if (cellInv != null) {
            for (var entry : stock.entrySet()) {
                Item item = entry.getKey();
                if (item instanceof BookOfBindingBoundItem) {
                    ItemStack named = new ItemStack(item);
                    named.set(OccultismDataComponents.SPIRIT_NAME.get(), TextUtil.generateName());
                    cellInv.insert(AEItemKey.of(named), entry.getValue(), Actionable.MODULATE, IActionSource.empty());
                } else {
                    cellInv.insert(AEItemKey.of(item), entry.getValue(), Actionable.MODULATE, IActionSource.empty());
                }
            }
        }
        drive.getInternalInventory().setItemDirect(0, stockedCell);
        drive.getInternalInventory().setItemDirect(1, AEItems.ITEM_CELL_256K.stack());
        drive.getInternalInventory().setItemDirect(2, AEItems.ITEM_CELL_256K.stack());
        drive.saveChanges();
    }

    private static ItemStack firstItem(Ingredient ingredient) {
        ItemStack[] items = ingredient.getItems();
        if (items.length == 0) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = items[0].copy();
        copy.setCount(1);
        return copy;
    }
}
