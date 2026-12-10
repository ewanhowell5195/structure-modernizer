package com.ewanhowell.structuremodernizer.world;

import java.util.List;
import net.minecraft.core.BlockPos;
//? if <1.19.3
/*import net.minecraft.core.registries.Registries;*/
import net.minecraft.data.worldgen.Pools;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public final class Jigsaws {
  private Jigsaws() {}

  private static CompoundTag nbt(StructureTemplate.StructureBlockInfo jigsaw) {
    if (jigsaw.nbt() == null) throw new IllegalStateException("jigsaw at " + jigsaw.pos() + " has no nbt");
    return jigsaw.nbt();
  }

  public static Identifier name(StructureTemplate.StructureBlockInfo jigsaw) {
    return Identifier.parse(nbt(jigsaw).getString("name"));
  }

  public static ResourceKey<StructureTemplatePool> pool(StructureTemplate.StructureBlockInfo jigsaw) {
    //? if >=1.21 {
    return Pools.parseKey(nbt(jigsaw).getString("pool"));
    //?} else if >=1.19.3 {
    /*return Pools.createKey(nbt(jigsaw).getString("pool"));
    *///?} else
    /*return ResourceKey.create(Registries.TEMPLATE_POOL, Identifier.parse(nbt(jigsaw).getString("pool")));*/
  }

  public static int selectionPriority(StructureTemplate.StructureBlockInfo jigsaw) {
    return nbt(jigsaw).getInt("selection_priority");
  }

  public static BlockPos pos(StructureTemplate.StructureBlockInfo jigsaw) {
    return jigsaw.pos();
  }

  public static BlockState state(StructureTemplate.StructureBlockInfo jigsaw) {
    return jigsaw.state();
  }

  public static StructureTemplate.StructureBlockInfo withInfo(StructureTemplate.StructureBlockInfo jigsaw, BlockPos pos, BlockState state) {
    return new StructureTemplate.StructureBlockInfo(pos, state, jigsaw.nbt());
  }

  public static int count(StructureTemplate.Palette palette) {
    return palette.blocks(Blocks.JIGSAW).size();
  }

  public static List<StructureTemplate.StructureBlockInfo> of(StructureTemplate template, BlockPos position, Rotation rotation) {
    return template.filterBlocks(position, new StructurePlaceSettings().setRotation(rotation), Blocks.JIGSAW, true);
  }
}
