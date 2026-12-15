package io.github.hcuadrado428.dopplegangling.compat;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Métodos de Item cuya firma cambia entre versiones. */
public abstract class DrinkItem extends Item {
    protected DrinkItem(Properties properties) {
        super(properties);
    }

    protected abstract void addTooltip(ItemStack stack, List<Component> lines);

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        addTooltip(stack, lines);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }
}
