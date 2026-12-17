package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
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
    public static final Item COMET_MASK = hidingMask();

    public static final Block TROPHY_PLAQUE = frame(2, true);
    public static final Block MASK_THEATRE = frame(2.4f, false);
    public static final Block MASK_HOOK = frame(1.2f, false);

    private static Block frame(float push, boolean plate) {
        return new MaskFrameBlock(BlockBehaviour.Properties.of().strength(1).sound(SoundType.WOOD).noOcclusion().noCollission()
                .pushReaction(PushReaction.DESTROY), push, plate);
    }

    private static void registerFrame(String name, Block block) {
        Registry.register(BuiltInRegistries.BLOCK, Compat.id(name), block);
        Registry.register(BuiltInRegistries.ITEM, Compat.id(name), new BlockItem(block, new Item.Properties()));
    }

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
        Registry.register(BuiltInRegistries.ITEM, Compat.id("comet_mask"), COMET_MASK);
        registerFrame("trophy_plaque", TROPHY_PLAQUE);
        registerFrame("mask_theatre", MASK_THEATRE);
        registerFrame("mask_hook", MASK_HOOK);
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Compat.id("mask_frame"), MaskFrameEntity.TYPE);
        Registry.register(BuiltInRegistries.ENTITY_TYPE, Compat.id("shed_skin"), ShedSkin.TYPE);
        ItemGroupEvents.modifyEntriesEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.tryParse("tools_and_utilities"))).register(tab -> {
            tab.accept(CLOWN_MASK);
            tab.accept(PIG_MASK);
            tab.accept(JESTER_MASK);
            tab.accept(COMEDY_MASK);
            tab.accept(TRAGEDY_MASK);
            tab.accept(COMET_MASK);
            tab.accept(TROPHY_PLAQUE);
            tab.accept(MASK_THEATRE);
            tab.accept(MASK_HOOK);
        });
        Compat.init();
        Shearing.init();
        Unmasking.init();
        Disguises.init();
        Doubles.init();
        Haunting.init();
    }
}
