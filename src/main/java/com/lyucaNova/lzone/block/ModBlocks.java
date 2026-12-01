/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.block;

import com.lyucaNova.lzone.lzone;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, lzone.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, lzone.MOD_ID);

    private static BlockBehaviour.Properties props() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(-1.0F, 3600000.0F)
                .noLootTable()
                .noOcclusion()
                .sound(SoundType.METAL);
    }

    public static final RegistryObject<Block> FLAG_BASE = BLOCKS.register("flag_base", () -> new FlagBaseBlock(props()));
    public static final RegistryObject<Block> FLAG_POLE = BLOCKS.register("flag_pole", () -> new PoleBlock(props()));
    public static final RegistryObject<Block> FLAG_TOP = BLOCKS.register("flag_top", () -> new PoleBlock(props()));

    public static final RegistryObject<Block> ZONE_MARKER = BLOCKS.register("zone_marker",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1.0F).sound(SoundType.WOOD)));

    public static final RegistryObject<BlockEntityType<FlagBlockEntity>> FLAG_BE = BLOCK_ENTITIES.register("flag",
            () -> BlockEntityType.Builder.of(FlagBlockEntity::new, FLAG_BASE.get()).build(null));

    private ModBlocks() {}
}
