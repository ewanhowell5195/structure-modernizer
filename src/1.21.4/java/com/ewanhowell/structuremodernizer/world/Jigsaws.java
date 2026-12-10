package com.ewanhowell.structuremodernizer.world;

import java.util.List;
import net.minecraft.core.BlockPos;
//? if <1.21.5
/*import net.minecraft.core.registries.Registries;*/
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
    //? if >=1.21.5 {
    return jigsaw.pool();
    //?} else
    /*return ResourceKey.create(Registries.TEMPLATE_POOL, jigsaw.pool());*/
  }

  public static int selectionPriority(StructureTemplate.JigsawBlockInfo jigsaw) {
    return jigsaw.selectionPriority();
  }

  public static BlockPos pos(StructureTemplate.JigsawBlockInfo jigsaw) {
    //? if >=26.3 {
    return jigsaw.pos();
    //?} else
    /*return jigsaw.info().pos();*/
  }

  public static BlockState state(StructureTemplate.JigsawBlockInfo jigsaw) {
    //? if >=26.3 {
    return jigsaw.state();
    //?} else
    /*return jigsaw.info().state();*/
  }

  public static StructureTemplate.JigsawBlockInfo withInfo(StructureTemplate.JigsawBlockInfo jigsaw, BlockPos pos, BlockState state) {
    //? if >=26.3 {
    return jigsaw.withInfo(pos, state);
    //?} else
    /*return jigsaw.withInfo(new StructureTemplate.StructureBlockInfo(pos, state, jigsaw.info().nbt()));*/
  }

  public static int count(StructureTemplate.Palette palette) {
    return palette.jigsaws().size();
  }

  public static List<StructureTemplate.JigsawBlockInfo> of(StructureTemplate template, BlockPos position, Rotation rotation) {
    return template.getJigsaws(position, rotation);
  }
}
