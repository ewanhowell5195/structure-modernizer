package com.ewanhowell.structuremodernizer.world;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public final class Jigsaws {
  private Jigsaws() {}

  public static Identifier name(StructureTemplate.JigsawBlockInfo jigsaw) {
    return jigsaw.name();
  }

  public static ResourceKey<StructureTemplatePool> pool(StructureTemplate.JigsawBlockInfo jigsaw) {
    return jigsaw.pool();
  }

  public static int selectionPriority(StructureTemplate.JigsawBlockInfo jigsaw) {
    return jigsaw.selectionPriority();
  }

  public static StructureTemplate.JigsawBlockInfo withInfo(StructureTemplate.JigsawBlockInfo jigsaw, BlockPos pos, BlockState state) {
    return jigsaw.withInfo(pos, state);
  }

  public static int count(StructureTemplate.Palette palette) {
    return palette.jigsaws().size();
  }

  public static List<StructureTemplate.JigsawBlockInfo> of(StructureTemplate template, BlockPos position, Rotation rotation) {
    return template.getJigsaws(position, rotation);
  }
}
