package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.Compat;
import io.github.hcuadrado428.dopplegangling.compat.VersionedItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/** La poción que convierte a quien la bebe en el dueño del pelo. */
public final class DoppelPotionItem extends VersionedItem {
    public DoppelPotionItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(Owner owner, boolean extended) {
        ItemStack stack = new ItemStack(Dopplegangling.POTION);
        Compat.setOwner(stack, owner, extended);
        return stack;
    }

    private static int seconds(ItemStack stack) {
        Config config = Config.get();
        return Compat.isExtended(stack) ? config.longPotionSeconds : config.potionSeconds;
    }

    @Override
    public Component getName(ItemStack stack) {
        Owner owner = Compat.getOwner(stack);
        return owner == null ? super.getName(stack) : Component.translatable("item.dopplegangling.doppel_potion.of", owner.name());
    }

    @Override
    protected void addTooltip(ItemStack stack, List<Component> lines) {
        int seconds = seconds(stack);
        lines.add(Component.translatable("item.dopplegangling.doppel_potion.duration", String.format("%d:%02d", seconds / 60, seconds % 60))
                .withStyle(ChatFormatting.BLUE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    protected int useTicks() {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity drinker) {
        if (drinker instanceof ServerPlayer player) {
            Owner owner = Compat.getOwner(stack);
            if (owner != null) {
                Disguises.start(player, owner, seconds(stack) * 20);
                Awards.grant(player, "identity_crisis");
            }
        }
        if (drinker instanceof Player player && !player.getAbilities().instabuild) {
            return ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE));
        }
        return stack;
    }
}
