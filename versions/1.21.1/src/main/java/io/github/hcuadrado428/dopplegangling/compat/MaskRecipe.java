package io.github.hcuadrado428.dopplegangling.compat;

import io.github.hcuadrado428.dopplegangling.MaskItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;

/** Receta especial, porque la máscara hereda el dueño del pelo. */
public final class MaskRecipe extends CustomRecipe {
    public static final RecipeSerializer<MaskRecipe> SERIALIZER = new SimpleCraftingRecipeSerializer<>(MaskRecipe::new);

    public MaskRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput grid, Level level) {
        return !MaskItem.craft(grid.items()).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput grid, HolderLookup.Provider registries) {
        return MaskItem.craft(grid.items());
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 6;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
