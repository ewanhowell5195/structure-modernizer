package com.ewanhowell.structuremodernizer.mixin;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
//? if >=1.21
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
//? if >=1.20.3
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasBinding;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
//? if >=1.21
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(JigsawStructure.class)
public interface JigsawStructureAccessor {
  //? if >=1.21 {
  @Accessor("liquidSettings")
  LiquidSettings getLiquidSettings();
  //?}

  @Accessor("startJigsawName")
  Optional<Identifier> getStartJigsawName();

  @Accessor("startHeight")
  HeightProvider getStartHeight();

  //? if >=1.21 {
  @Accessor("dimensionPadding")
  DimensionPadding getDimensionPadding();
  //?}

  @Accessor("maxDepth")
  int getMaxDepth();

  @Accessor("useExpansionHack")
  boolean getUseExpansionHack();

  @Accessor("maxDistanceFromCenter")
  //? if >=1.21.9 {
  JigsawStructure.MaxDistance getMaxDistanceFromCenter();
  //?} else
  /*int getMaxDistanceFromCenter();*/

  @Accessor("startPool")
  Holder<StructureTemplatePool> getStartPool();

  //? if >=1.20.3 {
  @Accessor("poolAliases")
  List<PoolAliasBinding> getPoolAliases();
  //?} else {
  /*@Accessor("projectStartToHeightmap")
  Optional<net.minecraft.world.level.levelgen.Heightmap.Types> getProjectStartToHeightmap();
  *///?}
}
