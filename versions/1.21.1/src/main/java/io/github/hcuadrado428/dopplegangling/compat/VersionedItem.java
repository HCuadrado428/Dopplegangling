package io.github.hcuadrado428.dopplegangling.compat;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Métodos de Item cuya firma cambia entre versiones. */
public abstract class VersionedItem extends Item {
    protected VersionedItem(Properties properties) {
        super(properties);
    }

    protected abstract void addTooltip(ItemStack stack, List<Component> lines);

    /** Cuánto tarda en usarse, para los objetos que se beben. */
    protected int useTicks() {
        return 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        addTooltip(stack, lines);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return useTicks();
    }
}
