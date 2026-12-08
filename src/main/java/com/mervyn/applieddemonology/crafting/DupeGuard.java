package com.mervyn.applieddemonology.crafting;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import com.mervyn.applieddemonology.AppliedDemonology;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.blockentity.crafting.IMolecularAssemblerSupportedPattern;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public final class DupeGuard {
    public static final TagKey<Item> NO_SPIRIT_BONUS =
            ItemTags.create(ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "no_spirit_bonus"));

    private static final Map<IPatternDetails, Boolean> reversible = new WeakHashMap<>();
    private static RecipeManager cachedFor;

    private DupeGuard() {
    }

    public static boolean allowsBonus(IPatternDetails details, Level level) {
        return details instanceof IMolecularAssemblerSupportedPattern && allowsRefunds(details, level);
    }

    public static boolean allowsRefunds(IPatternDetails details, Level level) {
        if (touchesTag(details)) {
            return false;
        }
        if (!(details instanceof IMolecularAssemblerSupportedPattern) || level == null) {
            return true;
        }
        RecipeManager recipes = level.getRecipeManager();
        if (recipes != cachedFor) {
            reversible.clear();
            cachedFor = recipes;
        }
        return !reversible.computeIfAbsent(details, d -> craftsBack(d, level));
    }

    private static boolean touchesTag(IPatternDetails details) {
        for (GenericStack output : details.getOutputs()) {
            if (output.what() instanceof AEItemKey key && key.toStack().is(NO_SPIRIT_BONUS)) {
                return true;
            }
        }
        for (Item item : inputItems(details)) {
            if (item.builtInRegistryHolder().is(NO_SPIRIT_BONUS)) {
                return true;
            }
        }
        return false;
    }

    private static Set<Item> inputItems(IPatternDetails details) {
        Set<Item> items = new HashSet<>();
        for (IPatternDetails.IInput input : details.getInputs()) {
            for (GenericStack possible : input.getPossibleInputs()) {
                if (possible.what() instanceof AEItemKey key) {
                    items.add(key.getItem());
                }
            }
        }
        return items;
    }

    private static boolean craftsBack(IPatternDetails details, Level level) {
        if (!(details.getPrimaryOutput().what() instanceof AEItemKey outKey)) {
            return false;
        }
        ItemStack output = outKey.toStack();
        Set<Item> inputs = inputItems(details);
        RecipeManager recipes = level.getRecipeManager();
        for (var holder : recipes.getAllRecipesFor(RecipeType.CRAFTING)) {
            if (undoes(holder.value(), output, inputs, level)) {
                return true;
            }
        }
        for (var holder : recipes.getAllRecipesFor(RecipeType.STONECUTTING)) {
            if (undoes(holder.value(), output, inputs, level)) {
                return true;
            }
        }
        return false;
    }

    private static boolean undoes(Recipe<?> recipe, ItemStack output, Set<Item> inputs, Level level) {
        if (!inputs.contains(recipe.getResultItem(level.registryAccess()).getItem())) {
            return false;
        }
        boolean any = false;
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty()) {
                continue;
            }
            if (!ingredient.test(output)) {
                return false;
            }
            any = true;
        }
        return any;
    }
}
