package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.Compat;
import io.github.hcuadrado428.dopplegangling.compat.VersionedItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** El pelo de un jugador. */
public final class HairItem extends VersionedItem {
    public HairItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(Owner owner) {
        ItemStack stack = new ItemStack(Dopplegangling.HAIR);
        Compat.setOwner(stack, owner, false);
        return stack;
    }

    @Override
    protected void addTooltip(ItemStack stack, List<Component> lines) {
        int day = Compat.getDay(stack);
        if (day >= 0) {
            lines.add(Component.translatable("item.dopplegangling.player_hair.day", day).withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        Owner owner = Compat.getOwner(stack);
        return owner == null ? super.getName(stack) : Component.translatable("item.dopplegangling.player_hair.of", owner.name());
    }
}
