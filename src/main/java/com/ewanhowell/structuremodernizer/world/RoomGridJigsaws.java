package com.ewanhowell.structuremodernizer.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.AABB;

public record RoomGridJigsaws(Structure.GenerationContext context, RoomGridSettings.Jigsaws settings, LiquidSettings liquidSettings) {
  public List<PoolElementStructurePiece> expand(StructurePoolElement element, BlockPos position, Rotation rotation, Mirror mirror) {
    List<PoolElementStructurePiece> children = new ArrayList<>();
    if (settings.size() == 0 || !(element instanceof SinglePoolElement single)) return children;
    StructureTemplateManager templates = context.structureTemplateManager();
    StructureTemplate template = TemplatePiece.accessor(single).invokeGetTemplate(templates);
    if (Jigsaws.of(template, BlockPos.ZERO, Rotation.NONE).isEmpty()) return children;
    Mirrored source = new Mirrored(template, mirror);
    BoundingBox box = source.getBoundingBox(templates, position, rotation);
    //? if >=1.21 {
    PoolElementStructurePiece center = new PoolElementStructurePiece(templates, source, position, 0, rotation, box, liquidSettings);
    //?} else
    /*PoolElementStructurePiece center = new PoolElementStructurePiece(templates, source, position, 0, rotation, box);*/
    JigsawPieces.addPieces(context, settings.size(), false, center, children, AABB.of(box.inflatedBy(settings.maxDistance())), PoolAliasLookup.EMPTY, liquidSettings);
    return children;
  }

  private static class Mirrored extends StructurePoolElement {
    private final StructureTemplate template;
    private final Mirror mirror;

    private Mirrored(StructureTemplate template, Mirror mirror) {
      //? if >=26.4 {
      super(StructureTemplatePool.Projection.RIGID, Optional.empty());
      //?} else
      /*super(StructureTemplatePool.Projection.RIGID);*/
      this.template = template;
      this.mirror = mirror;
    }

    @Override
    public Vec3i getSize(StructureTemplateManager templates, Rotation rotation) {
      return template.getSize(rotation);
    }

    @Override
    public List<StructureTemplate.JigsawBlockInfo> getShuffledJigsawBlocks(StructureTemplateManager templates, BlockPos position, Rotation rotation, RandomSource random) {
      return JigsawPieces.mirrored(template, position, rotation, mirror, random);
    }

    @Override
    public BoundingBox getBoundingBox(StructureTemplateManager templates, BlockPos position, Rotation rotation) {
      return template.getBoundingBox(new StructurePlaceSettings().setMirror(mirror).setRotation(rotation), position);
    }

    @Override
    //? if >=1.21 {
    public boolean place(StructureTemplateManager templates, WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, BlockPos position, BlockPos referencePos, Rotation rotation, BoundingBox chunkBB, RandomSource random, LiquidSettings liquidSettings, boolean keepJigsaws) {
    //?} else
    /*public boolean place(StructureTemplateManager templates, WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, BlockPos position, BlockPos referencePos, Rotation rotation, BoundingBox chunkBB, RandomSource random, boolean keepJigsaws) {*/
      throw new UnsupportedOperationException("only used to lay out jigsaw children");
    }

    @Override
    public StructurePoolElementType<?> getType() {
      throw new UnsupportedOperationException("only used to lay out jigsaw children");
    }
  }
}
