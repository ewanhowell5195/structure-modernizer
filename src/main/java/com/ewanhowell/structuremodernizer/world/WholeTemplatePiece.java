package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.StructureModernizer;
import com.ewanhowell.structuremodernizer.mixin.SinglePoolElementAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public class WholeTemplatePiece extends TemplatePiece {
  private final LiquidSettings liquidSettings;

  public WholeTemplatePiece(StructureTemplateManager templates, StructurePoolElement element, BlockPos position, Rotation rotation, Mirror mirror, LiquidSettings liquidSettings) {
    super(StructureModernizer.WHOLE_TEMPLATE_PIECE.get(), templates, element, position, rotation, mirror, pivotedBoundingBox(templates, element, position, rotation, mirror));
    this.liquidSettings = liquidSettings;
  }

  public WholeTemplatePiece(StructurePieceSerializationContext context, CompoundTag tag) {
    super(StructureModernizer.WHOLE_TEMPLATE_PIECE.get(), context, tag);
    this.liquidSettings = NbtCodecs.read(tag, "liquid_settings", LiquidSettings.CODEC);
  }

  private static SinglePoolElementAccessor single(StructurePoolElement element) {
    if (element instanceof SinglePoolElement single) return accessor(single);
    throw new IllegalStateException("whole template pieces need single pool elements, got " + element);
  }

  private static BlockPos pivot(StructureTemplate template) {
    Vec3i size = template.getSize();
    return new BlockPos(size.getX() / 2, 0, size.getZ() / 2);
  }

  public static BoundingBox pivotedBoundingBox(StructureTemplateManager templates, StructurePoolElement element, BlockPos position, Rotation rotation, Mirror mirror) {
    StructureTemplate template = single(element).invokeGetTemplate(templates);
    return template.getBoundingBox(position, rotation, pivot(template), mirror);
  }

  @Override
  protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
    super.addAdditionalSaveData(context, tag);
    NbtCodecs.store(tag, "liquid_settings", LiquidSettings.CODEC, liquidSettings);
  }

  @Override
  public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
    if (!chunkBB.isInside(boundingBox.getCenter())) return;
    SinglePoolElementAccessor accessor = single(element);
    StructureTemplate template = accessor.invokeGetTemplate(templates);
    //? if >=1.21 {
    StructurePlaceSettings settings = accessor.invokeGetSettings(rotation, BoundingBox.infinite(), liquidSettings, false).setMirror(mirror).setRotationPivot(pivot(template));
    //?} else
    /*StructurePlaceSettings settings = accessor.invokeGetSettings(rotation, BoundingBox.infinite(), false).setKeepLiquids(liquidSettings == LiquidSettings.APPLY_WATERLOGGING).setMirror(mirror).setRotationPivot(pivot(template));*/
    template.placeInWorld(level, position, referencePos, settings, random, 18);
  }
}
