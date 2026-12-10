package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
//? if >=26.3 {
import com.mojang.serialization.MapCodec;
//?} else {
/*import com.mojang.serialization.Codec;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
*///?}

//? if >=26.3 {
public record EnclosedRoomFeature(Holder<StructureTemplatePool> rooms, int minOpenings, int maxOpenings) implements Feature {
  public static final MapCodec<EnclosedRoomFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    StructureTemplatePool.CODEC.fieldOf("rooms").forGetter(EnclosedRoomFeature::rooms),
    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("min_openings").forGetter(EnclosedRoomFeature::minOpenings),
    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("max_openings").forGetter(EnclosedRoomFeature::maxOpenings)
  ).apply(i, EnclosedRoomFeature::new));

  @Override
  public MapCodec<EnclosedRoomFeature> codec() {
    return CODEC;
  }

  @Override
  public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
    return place(level, chunkGenerator, random, origin, rooms, minOpenings, maxOpenings);
  }
//?} else {
/*public class EnclosedRoomFeature extends Feature<EnclosedRoomFeature.Config> {
  public record Config(Holder<StructureTemplatePool> rooms, int minOpenings, int maxOpenings) implements FeatureConfiguration {
    public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
      StructureTemplatePool.CODEC.fieldOf("rooms").forGetter(Config::rooms),
      ExtraCodecs.NON_NEGATIVE_INT.fieldOf("min_openings").forGetter(Config::minOpenings),
      ExtraCodecs.NON_NEGATIVE_INT.fieldOf("max_openings").forGetter(Config::maxOpenings)
    ).apply(i, Config::new));
  }

  public EnclosedRoomFeature(Codec<Config> codec) {
    super(codec);
  }

  @Override
  public boolean place(FeaturePlaceContext<Config> context) {
    Config config = context.config();
    return place(context.level(), context.chunkGenerator(), context.random(), context.origin(), config.rooms(), config.minOpenings(), config.maxOpenings());
  }
*///?}

  private static boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin, Holder<StructureTemplatePool> rooms, int minOpenings, int maxOpenings) {
    StructureTemplateManager templates = level.getLevel().getServer().getStructureTemplateManager();
    StructurePoolElement room = rooms.value().getRandomTemplate(random);
    Vec3i size = room.getSize(templates, Rotation.NONE);
    BlockPos corner = origin.offset(-size.getX() / 2, -1, -size.getZ() / 2);
    BoundingBox box = room.getBoundingBox(templates, corner, Rotation.NONE);
    int openings = 0;
    for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
      if ((pos.getY() == box.minY() || pos.getY() == box.maxY()) && !level.getBlockState(pos).isSolid()) return false;
      boolean wall = pos.getX() == box.minX() || pos.getX() == box.maxX() || pos.getZ() == box.minZ() || pos.getZ() == box.maxZ();
      if (wall && pos.getY() == box.minY() + 1 && level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above())) openings++;
    }
    if (openings < minOpenings || openings > maxOpenings) return false;
    //? if >=1.21 {
    return room.place(templates, level, level.getLevel().structureManager(), chunkGenerator, corner, corner, Rotation.NONE, box, random, LiquidSettings.IGNORE_WATERLOGGING, false);
    //?} else {
    /*if (!(room instanceof net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement single)) return room.place(templates, level, level.getLevel().structureManager(), chunkGenerator, corner, corner, Rotation.NONE, box, random, false);
    var accessor = TemplatePiece.accessor(single);
    return accessor.invokeGetTemplate(templates).placeInWorld(level, corner, corner, accessor.invokeGetSettings(Rotation.NONE, box, false).setKeepLiquids(false), random, 18);
    *///?}
  }
}
