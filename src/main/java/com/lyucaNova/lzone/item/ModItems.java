/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.item;

import com.lyucaNova.lzone.lzone;
import com.lyucaNova.lzone.block.ModBlocks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, lzone.MOD_ID);

    public static final RegistryObject<Item> TABLET = ITEMS.register("admin_tablet",
            () -> new TabletItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> FLAG_BASE = ITEMS.register("flag_base",
            () -> new ZoneFlagItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> FLAG_POLE = ITEMS.register("flag_pole",
            () -> new BlockItem(ModBlocks.FLAG_POLE.get(), new Item.Properties()));
    public static final RegistryObject<Item> FLAG_TOP = ITEMS.register("flag_top",
            () -> new BlockItem(ModBlocks.FLAG_TOP.get(), new Item.Properties()));

    public static final RegistryObject<Item> ZONE_MARKER = ITEMS.register("zone_marker",
            () -> new BlockItem(ModBlocks.ZONE_MARKER.get(), new Item.Properties()));
    public static final RegistryObject<Item> WAND = ITEMS.register("zone_wand",
            () -> new WandItem(new Item.Properties().stacksTo(1)));

    private ModItems() {}
}
