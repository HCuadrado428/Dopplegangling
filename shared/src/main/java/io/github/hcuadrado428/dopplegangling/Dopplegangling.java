package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Dopplegangling implements ModInitializer {
    public static final String ID = "dopplegangling";
    public static final Logger LOG = LoggerFactory.getLogger("Dopplegangling");

    public static final Item HAIR = new HairItem(new Item.Properties());
    public static final Item POTION = new DoppelPotionItem(new Item.Properties().stacksTo(1));
    public static final Item MASK = new MaskItem(new Item.Properties().stacksTo(1));

    @Override
    public void onInitialize() {
        Config.load();
        Registry.register(BuiltInRegistries.ITEM, Compat.id("player_hair"), HAIR);
        Registry.register(BuiltInRegistries.ITEM, Compat.id("doppel_potion"), POTION);
        Registry.register(BuiltInRegistries.ITEM, Compat.id("mask"), MASK);
        Registry.register(BuiltInRegistries.ENTITY_TYPE, Compat.id("shed_skin"), ShedSkin.TYPE);
        Compat.init();
        Shearing.init();
        Disguises.init();
    }
}
