package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.ewanhowell.structuremodernizer.mixin.JigsawPlacementInvoker;
import com.ewanhowell.structuremodernizer.mixin.JigsawStructureAccessor;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class JigsawPieces {
  private JigsawPieces() {}

  public static Structure.StructureSettings settings(JigsawStructure jigsaw) {
    return new Structure.StructureSettings(jigsaw.biomes(), jigsaw.spawnOverrides(), jigsaw.step(), jigsaw.terrainAdaptation());
  }

  public static AABB reach(LevelHeightAccessor heightAccessor, int centerX, int centerY, int centerZ, int horizontal, int vertical) {
    return new AABB(centerX - horizontal, Math.max(centerY - vertical, Compat.minY(heightAccessor)), centerZ - horizontal, centerX + horizontal + 1, Math.min(centerY + vertical + 1, Compat.maxY(heightAccessor) + 1), centerZ + horizontal + 1);
  }

  public static void addPieces(Structure.GenerationContext context, int maxDepth, boolean expansionHack, PoolElementStructurePiece start, List<PoolElementStructurePiece> pieces, AABB reach, PoolAliasLookup aliases, LiquidSettings liquidSettings) {
    VoxelShape free = Shapes.join(Shapes.create(reach), Shapes.create(AABB.of(start.getBoundingBox())), BooleanOp.ONLY_FIRST);
    //? if >=1.21 {
    JigsawPlacementInvoker.invokeAddPieces(context.randomState(), maxDepth, expansionHack, context.chunkGenerator(), context.structureTemplateManager(), context.heightAccessor(), context.random(), context.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL), start, pieces, free, aliases, liquidSettings);
    //?} else if >=1.20.3 {
    /*JigsawPlacementInvoker.invokeAddPieces(context.randomState(), maxDepth, expansionHack, context.chunkGenerator(), context.structureTemplateManager(), context.heightAccessor(), context.random(), context.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL), start, pieces, free, aliases);
    *///?} else {
    /*JigsawPlacementInvoker.invokeAddPieces(context.randomState(), maxDepth, expansionHack, context.chunkGenerator(), context.structureTemplateManager(), context.heightAccessor(), context.random(), context.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL), start, pieces, free);
    *///?}
  }

  public static LiquidSettings liquidSettings(JigsawStructureAccessor jigsaw) {
    //? if >=1.21 {
    return jigsaw.getLiquidSettings();
    //?} else
    /*return LiquidSettings.APPLY_WATERLOGGING;*/
  }

  public static PoolElementStructurePiece piece(StructureTemplateManager templates, StructurePoolElement element, BlockPos position, Rotation rotation, LiquidSettings liquidSettings) {
    //? if >=1.21 {
    return new PoolElementStructurePiece(templates, element, position, element.getGroundLevelDelta(), rotation, element.getBoundingBox(templates, position, rotation), liquidSettings);
    //?} else
    /*return new PoolElementStructurePiece(templates, element, position, element.getGroundLevelDelta(), rotation, element.getBoundingBox(templates, position, rotation));*/
  }

  public static BoundingBox rotatedBox(BoundingBox local, BlockPos origin, Rotation rotation) {
    BlockPos min = StructureTemplate.transform(new BlockPos(local.minX(), local.minY(), local.minZ()), Mirror.NONE, rotation, BlockPos.ZERO);
    BlockPos max = StructureTemplate.transform(new BlockPos(local.maxX(), local.maxY(), local.maxZ()), Mirror.NONE, rotation, BlockPos.ZERO);
    return BoundingBox.fromCorners(origin.offset(min), origin.offset(max));
  }

  public static BlockPos anchor(StructureTemplateManager templates, StructurePoolElement element, BlockPos position, Rotation rotation, RandomSource random, Identifier name) {
    return element.getShuffledJigsawBlocks(templates, position, rotation, random).stream().filter(jigsaw -> name.equals(Jigsaws.name(jigsaw))).findFirst().map(Jigsaws::pos).orElseThrow(() -> new IllegalStateException("no start jigsaw " + name + " in " + element));
  }

  public static List<StructureTemplate.JigsawBlockInfo> mirrored(StructureTemplate template, BlockPos position, Rotation rotation, Mirror mirror, RandomSource random) {
    List<StructureTemplate.JigsawBlockInfo> jigsaws = new ArrayList<>();
    for (StructureTemplate.JigsawBlockInfo jigsaw : Jigsaws.of(template, BlockPos.ZERO, Rotation.NONE)) jigsaws.add(Jigsaws.withInfo(jigsaw, StructureTemplate.transform(Jigsaws.pos(jigsaw), mirror, rotation, BlockPos.ZERO).offset(position), Jigsaws.state(jigsaw).mirror(mirror).rotate(rotation)));
    Util.shuffle(jigsaws, random);
    jigsaws.sort(Comparator.comparingInt(Jigsaws::selectionPriority).reversed());
    return jigsaws;
  }
}
