package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Dopplegangling implements ModInitializer {
    public static final String ID = "dopplegangling";
    public static final Logger LOG = LoggerFactory.getLogger("Dopplegangling");

    public static final Item HAIR = new HairItem(new Item.Properties());
    public static final Item POTION = new DoppelPotionItem(new Item.Properties().stacksTo(1));
    public static final Item MASK = new MaskItem(new Item.Properties().stacksTo(1));
    public static final Item CLOWN_MASK = hidingMask();
    public static final Item PIG_MASK = hidingMask();
    public static final Item JESTER_MASK = hidingMask();
    public static final Item COMEDY_MASK = hidingMask();
    public static final Item TRAGEDY_MASK = hidingMask();

    private static Item hidingMask() {
        return new HidingMaskItem(new Item.Properties().stacksTo(1));
    }

    @Override
    public void onInitialize() {
        Config.load();
        Registry.register(BuiltInRegistries.ITEM, Compat.id("player_hair"), HAIR);
        Registry.register(BuiltInRegistries.ITEM, Compat.id("doppel_potion"), POTION);
        Registry.register(BuiltInRegistries.ITEM, Compat.id("mask"), MASK);
        Registry.register(BuiltInRegistries.ITEM, Compat.id("clown_mask"), CLOWN_MASK);
        Registry.register(BuiltInRegistries.ITEM, Compat.id("pig_mask"), PIG_MASK);
        Registry.register(BuiltInRegistries.ITEM, Compat.id("jester_mask"), JESTER_MASK);
        Registry.register(BuiltInRegistries.ITEM, Compat.id("comedy_mask"), COMEDY_MASK);
        Registry.register(BuiltInRegistries.ITEM, Compat.id("tragedy_mask"), TRAGEDY_MASK);
        Registry.register(BuiltInRegistries.ENTITY_TYPE, Compat.id("shed_skin"), ShedSkin.TYPE);
        ItemGroupEvents.modifyEntriesEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.tryParse("tools_and_utilities"))).register(tab -> {
            tab.accept(CLOWN_MASK);
            tab.accept(PIG_MASK);
            tab.accept(JESTER_MASK);
            tab.accept(COMEDY_MASK);
            tab.accept(TRAGEDY_MASK);
        });
        Compat.init();
        Shearing.init();
        Unmasking.init();
        Disguises.init();
    }
}
