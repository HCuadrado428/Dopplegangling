package io.github.hcuadrado428.dopplegangling.compat;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import io.github.hcuadrado428.dopplegangling.Dopplegangling;
import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.SyncMessage;
import io.github.hcuadrado428.dopplegangling.VisionMessage;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.WrittenBookContent;

import java.util.List;

/** Todo lo que cambia entre versiones de Minecraft, en su forma de la 1.21.1. */
public final class Compat {
    private static Holder<MobEffect> effect;

    private Compat() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Dopplegangling.ID, path);
    }

    public static void init() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("mask"), MaskRecipe.SERIALIZER);
        effect = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id("disguise"), new MobEffect(MobEffectCategory.NEUTRAL, 0x2D1F45) {
        });
        PayloadTypeRegistry.playS2C().register(SyncPayload.TYPE, SyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(VisionPayload.TYPE, VisionPayload.CODEC);
    }

    public static void send(ServerPlayer player, SyncMessage message) {
        if (ServerPlayNetworking.canSend(player, SyncPayload.TYPE)) {
            ServerPlayNetworking.send(player, new SyncPayload(message));
        }
    }

    public static void send(ServerPlayer player, VisionMessage message) {
        if (ServerPlayNetworking.canSend(player, VisionPayload.TYPE)) {
            ServerPlayNetworking.send(player, new VisionPayload(message));
        }
    }

    public static void setEffect(ServerPlayer player, int ticks) {
        player.removeEffect(effect);
        player.addEffect(new MobEffectInstance(effect, ticks, 0, false, false, true));
    }

    public static boolean hasEffect(Player player) {
        return player.hasEffect(effect);
    }

    /** @return los ticks que le quedan a la poción, 0 si no hace efecto o -1 si no se acaba nunca */
    public static int effectTicks(Player player) {
        MobEffectInstance active = player.getEffect(effect);
        return active == null ? 0 : active.getDuration();
    }

    public static void removeEffect(ServerPlayer player) {
        player.removeEffect(effect);
    }

    private static CompoundTag tag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public static void setOwner(ItemStack stack, Owner owner, boolean extended) {
        CompoundTag tag = tag(stack);
        tag.put("Owner", owner.save());
        tag.putBoolean("Extended", extended);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static Owner getOwner(ItemStack stack) {
        CompoundTag tag = tag(stack);
        return tag.contains("Owner") ? Owner.load(tag.getCompound("Owner")) : null;
    }

    public static void clearOwner(ItemStack stack) {
        CompoundTag tag = tag(stack);
        tag.remove("Owner");
        tag.remove("Extended");
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
    }

    public static boolean isExtended(ItemStack stack) {
        return tag(stack).getBoolean("Extended");
    }

    /** El día en que se cortó un pelo. */
    public static void setDay(ItemStack stack, int day) {
        CompoundTag tag = tag(stack);
        tag.putInt("Day", day);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    /** @return el día en que se cortó, o -1 si no se sabe */
    public static int getDay(ItemStack stack) {
        CompoundTag tag = tag(stack);
        return tag.contains("Day") ? tag.getInt("Day") : -1;
    }

    public static boolean hasCustomName(ItemStack stack) {
        return stack.has(DataComponents.CUSTOM_NAME);
    }

    /** Guarda los puntos de una máscara y qué textura le toca. */
    public static void setPoints(ItemStack stack, int points, int max, int look) {
        CompoundTag tag = tag(stack);
        tag.putInt("Points", points);
        tag.putInt("Max", max);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(look));
    }

    public static int getPoints(ItemStack stack) {
        return tag(stack).getInt("Points");
    }

    public static int getMaxPoints(ItemStack stack) {
        return tag(stack).getInt("Max");
    }

    /** Marca una careta de teatro cuya pareja ha muerto, y cambia su aspecto en el inventario. */
    public static void setMourning(ItemStack stack, boolean mourning) {
        CompoundTag tag = tag(stack);
        tag.putBoolean("Mourning", mourning);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(mourning ? 1 : 0));
    }

    public static boolean isMourning(ItemStack stack) {
        return tag(stack).getBoolean("Mourning");
    }

    public static void award(ServerPlayer player, String name, String criterion) {
        AdvancementHolder advancement = player.server.getAdvancements().get(id(name));
        if (advancement != null) {
            player.getAdvancements().award(advancement, criterion);
        }
    }

    public static boolean isAwkwardPotion(ItemStack stack) {
        return stack.is(Items.POTION) && stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.AWKWARD);
    }

    public static void damage(ItemStack stack, ServerPlayer player, InteractionHand hand) {
        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
    }

    public static Owner ownerOf(GameProfile profile) {
        for (Property property : profile.getProperties().get("textures")) {
            String signature = property.signature();
            return new Owner(profile.getId(), profile.getName(), property.value(), signature == null ? "" : signature);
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
        return Component.Serializer.toJson(text, server.registryAccess());
    }

    /** @return el texto, o {@code null} si no se puede leer */
    public static Component textFromJson(MinecraftServer server, String json) {
        try {
            return Component.Serializer.fromJson(json, server.registryAccess());
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** @param name el nombre que se ve en lugar del título, que no se puede traducir */
    public static ItemStack book(String title, String author, Component name, List<Component> pages) {
        ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
        stack.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(title), author, 0, pages.stream().map(Filterable::passThrough).toList(), true));
        stack.set(DataComponents.CUSTOM_NAME, name);
        return stack;
    }

    /** La cabeza de un jugador, como objeto. */
    public static ItemStack headOf(Owner owner) {
        ItemStack head = new ItemStack(Items.PLAYER_HEAD);
        head.set(DataComponents.PROFILE, new ResolvableProfile(profile(owner)));
        return head;
    }
}
