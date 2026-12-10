package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.ewanhowell.structuremodernizer.StructureModernizer;
import com.ewanhowell.structuremodernizer.mixin.SinglePoolElementAccessor;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public class LegacyTemplatePiece extends TemplatePiece {
  private final LiquidSettings liquidSettings;
  private final LegacyPlacement.Height height;
  private final IntProvider lowerBy;
  private final int originY;
  private final Optional<HolderSet<Block>> postProcess;
  private boolean heightResolved;

  public LegacyTemplatePiece(StructureTemplateManager templates, StructurePoolElement element, BlockPos position, Rotation rotation, Mirror mirror, LiquidSettings liquidSettings, LegacyPlacement placement) {
    super(StructureModernizer.LEGACY_TEMPLATE_PIECE.get(), templates, element, position, rotation, mirror, boundingBox(templates, element, position, rotation, mirror));
    this.liquidSettings = liquidSettings;
    this.height = placement.height();
    this.lowerBy = placement.lowerBy();
    this.originY = placement.originY();
    this.postProcess = placement.postProcess();
  }

  public LegacyTemplatePiece(StructurePieceSerializationContext context, CompoundTag tag) {
    super(StructureModernizer.LEGACY_TEMPLATE_PIECE.get(), context, tag);
    DynamicOps<Tag> ops = context.registryAccess().createSerializationContext(NbtOps.INSTANCE);
    this.liquidSettings = NbtCodecs.read(tag, "liquid_settings", LiquidSettings.CODEC);
    this.height = NbtCodecs.read(tag, "height", LegacyPlacement.Height.CODEC, ops);
    this.lowerBy = NbtCodecs.read(tag, "lower_by", Compat.INT_PROVIDER_CODEC, ops);
    this.originY = Compat.integer(tag, "origin_y");
    this.postProcess = NbtCodecs.readOptional(tag, "post_process", RegistryCodecs.holderSet(Registries.BLOCK), ops);
    this.heightResolved = Compat.bool(tag, "height_resolved");
  }

  @Override
  protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
    super.addAdditionalSaveData(context, tag);
    DynamicOps<Tag> ops = context.registryAccess().createSerializationContext(NbtOps.INSTANCE);
    NbtCodecs.store(tag, "liquid_settings", LiquidSettings.CODEC, liquidSettings);
    NbtCodecs.store(tag, "height", LegacyPlacement.Height.CODEC, ops, height);
    NbtCodecs.store(tag, "lower_by", Compat.INT_PROVIDER_CODEC, ops, lowerBy);
    tag.putInt("origin_y", originY);
    postProcess.ifPresent(blocks -> NbtCodecs.store(tag, "post_process", RegistryCodecs.holderSet(Registries.BLOCK), ops, blocks));
    tag.putBoolean("height_resolved", heightResolved);
  }

  @Override
  public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
    int lower = lowerBy.sample(random);
    if (!heightResolved) {
      OptionalInt ground = height.resolve(level, boundingBox, chunkBB, position.offset(StructureTemplate.transform(height.column().pos(), mirror, rotation, BlockPos.ZERO)));
      if (ground.isEmpty()) return;
      int dy = ground.getAsInt() - lower - originY - position.getY();
      position = position.above(dy);
      boundingBox.move(0, dy, 0);
      heightResolved = true;
    }
    for (SinglePoolElement single : singles(element)) {
      BlockPos position = this.position;
      if (height.perChunk()) {
        OptionalInt ground = height.resolve(level, boundingBox, chunkBB, position.offset(StructureTemplate.transform(height.column().pos(), mirror, rotation, BlockPos.ZERO)));
        if (ground.isEmpty()) continue;
        position = position.atY(ground.getAsInt() - lower - originY);
      }
      SinglePoolElementAccessor accessor = accessor(single);
      PlacedBlocks placed = new PlacedBlocks();
      //? if >=1.21 {
      StructurePlaceSettings settings = accessor.invokeGetSettings(rotation, chunkBB, liquidSettings, false).setMirror(mirror).addProcessor(placed);
      //?} else
      /*StructurePlaceSettings settings = accessor.invokeGetSettings(rotation, chunkBB, false).setKeepLiquids(liquidSettings == LiquidSettings.APPLY_WATERLOGGING).setMirror(mirror).addProcessor(placed);*/
      accessor.invokeGetTemplate(templates).placeInWorld(level, position, referencePos, settings, random, 18);
      for (StructureTemplate.StructureBlockInfo info : placed.blocks) {
        BlockPos pos = info.pos();
        if (!chunkBB.isInside(pos)) continue;
        FluidState fluidState = level.getFluidState(pos);
        if (settings.getKnownShape() && !fluidState.isEmpty()) level.scheduleTick(pos, fluidState.getType(), 0);
        if (postProcess.isPresent() && level.getBlockState(pos).is(postProcess.get())) level.getChunk(pos).markPosForPostProcessing(pos);
      }
    }
  }

  private static class PlacedBlocks extends ModProcessor {
    private List<StructureTemplate.StructureBlockInfo> blocks = List.of();

    private PlacedBlocks() {
      super(null);
    }

    @Override
    public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
      blocks = processedBlockInfoList;
      return processedBlockInfoList;
    }

    @Override
    public MapCodec<? extends StructureProcessor> codec() {
      throw new UnsupportedOperationException("internal processor");
    }
  }
}
