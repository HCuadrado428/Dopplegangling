package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.Compat;
import io.github.hcuadrado428.dopplegangling.compat.VersionedItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Disfraza sin límite de tiempo mientras se lleva puesta. Sus puntos no son la durabilidad del juego:
 * así no se pueden recuperar con un yunque, una muela o Reparación.
 */
public final class MaskItem extends VersionedItem implements Equipable {
    private static final int LEATHER = 4;

    public MaskItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(Owner owner) {
        ItemStack stack = new ItemStack(Dopplegangling.MASK);
        int points = Config.get().maskEncounters;
        Compat.setOwner(stack, owner, false);
        setPoints(stack, points, points);
        return stack;
    }

    /** Receta sin forma: un pelo, cuatro de cuero y un fragmento de eco. */
    public static ItemStack craft(Iterable<ItemStack> grid) {
        Owner owner = null;
        int leather = 0, shards = 0;
        for (ItemStack stack : grid) {
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(Dopplegangling.HAIR) && owner == null && Compat.getOwner(stack) != null) {
                owner = Compat.getOwner(stack);
            } else if (stack.is(Items.LEATHER)) {
                leather++;
            } else if (stack.is(Items.ECHO_SHARD)) {
                shards++;
            } else {
                return ItemStack.EMPTY;
            }
        }
        return owner != null && leather == LEATHER && shards == 1 ? of(owner) : ItemStack.EMPTY;
    }

    /** @return a quién imita la máscara que lleva puesta, o {@code null} si no lleva ninguna que sirva */
    static Owner worn(Player player) {
        ItemStack stack = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!stack.is(Dopplegangling.MASK) || Compat.getPoints(stack) <= 0) {
            return null;
        }
        Owner owner = Compat.getOwner(stack);
        return owner == null || owner.id().equals(player.getUUID()) ? null : owner;
    }

    /** Gasta un punto de la máscara puesta y la destruye si era el último. @return los que quedan */
    static int wear(Player player) {
        ItemStack stack = player.getItemBySlot(EquipmentSlot.HEAD);
        int left = Compat.getPoints(stack) - 1;
        if (left <= 0) {
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            return 0;
        }
        setPoints(stack, left, Compat.getMaxPoints(stack));
        return left;
    }

    private static void setPoints(ItemStack stack, int points, int max) {
        float part = (float) points / max;
        Compat.setPoints(stack, points, max, part > 0.6f ? 0 : part > 0.2f ? 1 : 2);
    }

    @Override
    public Component getName(ItemStack stack) {
        Owner owner = Compat.getOwner(stack);
        return owner == null ? super.getName(stack) : Component.translatable("item.dopplegangling.mask.of", owner.name());
    }

    @Override
    protected void addTooltip(ItemStack stack, List<Component> lines) {
        lines.add(Component.translatable("item.dopplegangling.mask.points", Compat.getPoints(stack), Compat.getMaxPoints(stack)).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return Compat.getPoints(stack) < Compat.getMaxPoints(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Mth.clamp(Math.round(13f * Compat.getPoints(stack) / Math.max(1, Compat.getMaxPoints(stack))), 0, 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb(Mth.clamp((float) Compat.getPoints(stack) / Math.max(1, Compat.getMaxPoints(stack)), 0, 1) / 3, 1, 1);
    }

    @Override
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
        super.onCraftedBy(stack, level, player);
        if (player instanceof ServerPlayer crafter) {
            Awards.grant(crafter, "second_face");
        }
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this, level, player, hand);
    }
}
