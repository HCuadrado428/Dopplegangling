package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** El pelo de un jugador. */
public final class HairItem extends Item {
    public HairItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(Owner owner) {
        ItemStack stack = new ItemStack(Dopplegangling.HAIR);
        Compat.setOwner(stack, owner, false);
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        Owner owner = Compat.getOwner(stack);
        return owner == null ? super.getName(stack) : Component.translatable("item.dopplegangling.player_hair.of", owner.name());
    }
}
