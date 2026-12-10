package com.ewanhowell.structuremodernizer.registries;

import net.minecraft.core.Registry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;

public final class BuiltInRegistries {
  public static final Registry<Block> BLOCK = Registry.BLOCK;
  public static final Registry<BlockEntityType<?>> BLOCK_ENTITY_TYPE = Registry.BLOCK_ENTITY_TYPE;
  public static final Registry<EntityType<?>> ENTITY_TYPE = Registry.ENTITY_TYPE;
  public static final Registry<Feature<?>> FEATURE = Registry.FEATURE;
  public static final Registry<PlacementModifierType<?>> PLACEMENT_MODIFIER_TYPE = Registry.PLACEMENT_MODIFIERS;
  public static final Registry<StructureType<?>> STRUCTURE_TYPE = Registry.STRUCTURE_TYPES;
  public static final Registry<StructurePieceType> STRUCTURE_PIECE = Registry.STRUCTURE_PIECE;
  public static final Registry<StructurePoolElementType<?>> STRUCTURE_POOL_ELEMENT = Registry.STRUCTURE_POOL_ELEMENT;
  public static final Registry<StructureProcessorType<?>> STRUCTURE_PROCESSOR = Registry.STRUCTURE_PROCESSOR;

  private BuiltInRegistries() {}
}
