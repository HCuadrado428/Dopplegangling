package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Recetas del soporte para pociones. Van aparte de las del juego porque conservan al dueño del pelo. */
public final class Brewing {
    private Brewing() {
    }

    /** @return el resultado, o {@code ItemStack.EMPTY} si no es una receta del mod */
    public static ItemStack mix(ItemStack bottle, ItemStack ingredient) {
        if (ingredient.is(Dopplegangling.HAIR) && Compat.isAwkwardPotion(bottle)) {
            Owner owner = Compat.getOwner(ingredient);
            return owner == null ? ItemStack.EMPTY : DoppelPotionItem.of(owner, false);
        }
        if (ingredient.is(Items.REDSTONE) && bottle.is(Dopplegangling.POTION) && !Compat.isExtended(bottle)) {
            Owner owner = Compat.getOwner(bottle);
            return owner == null ? ItemStack.EMPTY : DoppelPotionItem.of(owner, true);
        }
        return ItemStack.EMPTY;
    }
}
