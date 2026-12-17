package io.github.hcuadrado428.dopplegangling.compat;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import io.github.hcuadrado428.dopplegangling.Dopplegangling;
import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.SyncMessage;
import io.github.hcuadrado428.dopplegangling.VisionMessage;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;

import java.util.List;

/** Todo lo que cambia entre versiones de Minecraft, en su forma de la 1.20.1. */
public final class Compat {
    public static final ResourceLocation CHANNEL = id("sync");
    public static final ResourceLocation VISIONS = id("vision");
    private static final MobEffect EFFECT = new MobEffect(MobEffectCategory.NEUTRAL, 0x2D1F45) {
    };

    private Compat() {
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(Dopplegangling.ID, path);
    }

    public static void init() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("mask"), MaskRecipe.SERIALIZER);
        Registry.register(BuiltInRegistries.MOB_EFFECT, id("disguise"), EFFECT);
    }

    public static void send(ServerPlayer player, SyncMessage message) {
        if (ServerPlayNetworking.canSend(player, CHANNEL)) {
            FriendlyByteBuf buf = PacketByteBufs.create();
            message.write(buf);
            ServerPlayNetworking.send(player, CHANNEL, buf);
        }
    }

    public static void send(ServerPlayer player, VisionMessage message) {
        if (ServerPlayNetworking.canSend(player, VISIONS)) {
            FriendlyByteBuf buf = PacketByteBufs.create();
            message.write(buf);
            ServerPlayNetworking.send(player, VISIONS, buf);
        }
    }

    public static void setEffect(ServerPlayer player, int ticks) {
        player.removeEffect(EFFECT);
        player.addEffect(new MobEffectInstance(EFFECT, ticks, 0, false, false, true));
    }

    public static boolean hasEffect(Player player) {
        return player.hasEffect(EFFECT);
    }

    /** @return los ticks que le quedan a la poción, 0 si no hace efecto o -1 si no se acaba nunca */
    public static int effectTicks(Player player) {
        MobEffectInstance active = player.getEffect(EFFECT);
        return active == null ? 0 : active.getDuration();
    }

    public static void removeEffect(ServerPlayer player) {
        player.removeEffect(EFFECT);
    }

    public static void setOwner(ItemStack stack, Owner owner, boolean extended) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.put("Owner", owner.save());
        tag.putBoolean("Extended", extended);
    }

    public static Owner getOwner(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains("Owner") ? null : Owner.load(tag.getCompound("Owner"));
    }

    public static void clearOwner(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            tag.remove("Owner");
            tag.remove("Extended");
            stack.setTag(tag.isEmpty() ? null : tag);
        }
    }

    public static boolean isExtended(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean("Extended");
    }

    /** El día en que se cortó un pelo. */
    public static void setDay(ItemStack stack, int day) {
        stack.getOrCreateTag().putInt("Day", day);
    }

    /** @return el día en que se cortó, o -1 si no se sabe */
    public static int getDay(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains("Day") ? tag.getInt("Day") : -1;
    }

    public static boolean hasCustomName(ItemStack stack) {
        return stack.hasCustomHoverName();
    }

    /** Guarda los puntos de una máscara y qué textura le toca. */
    public static void setPoints(ItemStack stack, int points, int max, int look) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt("Points", points);
        tag.putInt("Max", max);
        tag.putInt("CustomModelData", look);
    }

    public static int getPoints(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt("Points");
    }

    public static int getMaxPoints(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt("Max");
    }

    /** Marca una careta de teatro cuya pareja ha muerto, y cambia su aspecto en el inventario. */
    public static void setMourning(ItemStack stack, boolean mourning) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean("Mourning", mourning);
        tag.putInt("CustomModelData", mourning ? 1 : 0);
    }

    public static boolean isMourning(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean("Mourning");
    }

    public static void award(ServerPlayer player, String name, String criterion) {
        Advancement advancement = player.server.getAdvancements().getAdvancement(id(name));
        if (advancement != null) {
            player.getAdvancements().award(advancement, criterion);
        }
    }

    public static boolean isAwkwardPotion(ItemStack stack) {
        return stack.is(Items.POTION) && PotionUtils.getPotion(stack) == Potions.AWKWARD;
    }

    public static void damage(ItemStack stack, ServerPlayer player, InteractionHand hand) {
        stack.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(hand));
    }

    public static Owner ownerOf(GameProfile profile) {
        for (Property property : profile.getProperties().get("textures")) {
            String signature = property.getSignature();
            return new Owner(profile.getId(), profile.getName(), property.getValue(), signature == null ? "" : signature);
        }
        return new Owner(profile.getId(), profile.getName(), "", "");
    }

    public static GameProfile profile(Owner owner) {
        GameProfile profile = new GameProfile(owner.id(), owner.name());
        if (!owner.texture().isEmpty()) {
            profile.getProperties().put("textures", new Property("textures", owner.texture(), owner.signature().isEmpty() ? null : owner.signature()));
        }
        return profile;
    }

    public static String textToJson(MinecraftServer server, Component text) {
        return Component.Serializer.toJson(text);
    }

    /** @return el texto, o {@code null} si no se puede leer */
    public static Component textFromJson(MinecraftServer server, String json) {
        try {
            return Component.Serializer.fromJson(json);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** @param name el nombre que se ve en lugar del título, que no se puede traducir */
    public static ItemStack book(String title, String author, Component name, List<Component> pages) {
        ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString("title", title);
        tag.putString("author", author);
        tag.putBoolean("resolved", true);
        ListTag list = new ListTag();
        pages.forEach(page -> list.add(StringTag.valueOf(Component.Serializer.toJson(page))));
        tag.put("pages", list);
        stack.setHoverName(name);
        return stack;
    }

    /** La cabeza de un jugador, como objeto. */
    public static ItemStack headOf(Owner owner) {
        ItemStack head = new ItemStack(Items.PLAYER_HEAD);
        head.getOrCreateTag().put("SkullOwner", NbtUtils.writeGameProfile(new CompoundTag(), profile(owner)));
        return head;
    }
}
