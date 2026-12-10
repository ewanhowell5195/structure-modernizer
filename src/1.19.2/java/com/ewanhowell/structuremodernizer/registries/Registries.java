package com.ewanhowell.structuremodernizer.registries;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.material.Fluid;

public final class Registries {
  public static final ResourceKey<Registry<Block>> BLOCK = Registry.BLOCK_REGISTRY;
  public static final ResourceKey<Registry<Fluid>> FLUID = Registry.FLUID_REGISTRY;
  public static final ResourceKey<Registry<Biome>> BIOME = Registry.BIOME_REGISTRY;
  public static final ResourceKey<Registry<Feature<?>>> FEATURE = Registry.FEATURE_REGISTRY;
  public static final ResourceKey<Registry<ConfiguredFeature<?, ?>>> CONFIGURED_FEATURE = Registry.CONFIGURED_FEATURE_REGISTRY;
  public static final ResourceKey<Registry<Structure>> STRUCTURE = Registry.STRUCTURE_REGISTRY;
  public static final ResourceKey<Registry<StructureTemplatePool>> TEMPLATE_POOL = Registry.TEMPLATE_POOL_REGISTRY;
  public static final ResourceKey<Registry<StructureProcessorList>> PROCESSOR_LIST = Registry.PROCESSOR_LIST_REGISTRY;

  private Registries() {}
}
