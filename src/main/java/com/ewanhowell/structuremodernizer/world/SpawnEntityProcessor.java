package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
//? if >=1.21.11 {
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
//?}

public class SpawnEntityProcessor extends ModProcessor {
  public static final MapCodec<SpawnEntityProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("blocks").forGetter(p -> p.blocks),
    CompoundTag.CODEC.fieldOf("entity").forGetter(p -> p.entity),
    BlockState.CODEC.optionalFieldOf("state").forGetter(p -> p.state)
  ).apply(i, SpawnEntityProcessor::new));

  private final HolderSet<Block> blocks;
  private final CompoundTag entity;
  private final Optional<BlockState> state;
  private final EntityType<?> type;

  public SpawnEntityProcessor(HolderSet<Block> blocks, CompoundTag entity, Optional<BlockState> state) {
    super(CODEC);
    this.blocks = blocks;
    this.entity = entity;
    this.state = state;
    String id = Compat.string(entity, "id");
    this.type = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.tryParse(id)).orElseThrow(() -> new IllegalStateException("no entity type " + id));
  }

  @Override
  public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    BoundingBox chunkBB = settings.getBoundingBox();
    return replaceMatching(processedBlockInfoList, blocks, (info, out) -> {
      BlockPos pos = info.pos();
      out.add(new StructureTemplate.StructureBlockInfo(pos, state.orElseGet(() -> pos.getY() > level.getSeaLevel() ? Blocks.AIR.defaultBlockState() : Blocks.WATER.defaultBlockState()), null));
      if (chunkBB != null && !chunkBB.isInside(pos)) return;
      //? if >=1.21.3 {
      Entity spawned = type.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
      //?} else {
      /*Entity spawned = type.create(level.getLevel());
      *///?}
      if (spawned == null) throw new IllegalStateException("could not create " + BuiltInRegistries.ENTITY_TYPE.getKey(type) + " at " + pos);
      //? if >=1.21.5 {
      spawned.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
      //?} else {
      /*spawned.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
      *///?}
      if (spawned instanceof Mob mob) {
        applyData(level, spawned);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.STRUCTURE, null);
      }
      applyData(level, spawned);
      level.addFreshEntityWithPassengers(spawned);
    });
  }

  private void applyData(ServerLevelAccessor level, Entity spawned) {
    //? if >=1.21.11 {
    TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
    spawned.saveWithoutId(saved);
    spawned.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult().merge(entity)));
    //?} else {
    /*spawned.load(spawned.saveWithoutId(new CompoundTag()).merge(entity));
    *///?}
  }
}
