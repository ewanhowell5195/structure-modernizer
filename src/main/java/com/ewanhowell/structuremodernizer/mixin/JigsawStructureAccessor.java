package com.ewanhowell.structuremodernizer.mixin;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasBinding;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(JigsawStructure.class)
public interface JigsawStructureAccessor {
  @Accessor("liquidSettings")
  LiquidSettings getLiquidSettings();

  @Accessor("startJigsawName")
  Optional<Identifier> getStartJigsawName();

  @Accessor("startHeight")
  HeightProvider getStartHeight();

  @Accessor("dimensionPadding")
  DimensionPadding getDimensionPadding();

  @Accessor("maxDepth")
  int getMaxDepth();

  @Accessor("useExpansionHack")
  boolean getUseExpansionHack();

  @Accessor("maxDistanceFromCenter")
  //? if >=1.21.11 {
  JigsawStructure.MaxDistance getMaxDistanceFromCenter();
  //?} else
  /*int getMaxDistanceFromCenter();*/

  @Accessor("startPool")
  Holder<StructureTemplatePool> getStartPool();

  @Accessor("poolAliases")
  List<PoolAliasBinding> getPoolAliases();
}
