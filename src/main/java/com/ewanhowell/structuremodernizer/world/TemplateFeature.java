package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
//? if >=1.21.5 {
import net.minecraft.util.random.WeightedList;
//?} else
/*import net.minecraft.util.random.SimpleWeightedRandomList;*/
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class TemplateFeature extends Feature<TemplateFeature.Config> {
  //? if >=1.21.5 {
  public record Config(WeightedList<Identifier> templates, Optional<Holder<StructureProcessorList>> processors, LiquidSettings liquidSettings, boolean updateShapes) implements FeatureConfiguration {
    public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
      WeightedList.codec(Identifier.CODEC.fieldOf("id").codec()).fieldOf("templates").forGetter(Config::templates),
  //?} else {
  /*public record Config(SimpleWeightedRandomList<Identifier> templates, Optional<Holder<StructureProcessorList>> processors, LiquidSettings liquidSettings, boolean updateShapes) implements FeatureConfiguration {
    public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
      SimpleWeightedRandomList.wrappedCodec(Identifier.CODEC.fieldOf("id").codec()).fieldOf("templates").forGetter(Config::templates),
  *///?}
      StructureProcessorType.LIST_CODEC.optionalFieldOf("processors").forGetter(Config::processors),
      LiquidSettings.CODEC.optionalFieldOf("liquid_settings", LiquidSettings.APPLY_WATERLOGGING).forGetter(Config::liquidSettings),
      Codec.BOOL.optionalFieldOf("update_shapes", true).forGetter(Config::updateShapes)
    ).apply(i, Config::new));
  }

  public TemplateFeature(Codec<Config> codec) {
    super(codec);
  }

  @Override
  public boolean place(FeaturePlaceContext<Config> context) {
    WorldGenLevel level = context.level();
    RandomSource random = context.random();
    Config config = context.config();
    //? if >=1.21.5 {
    Identifier id = config.templates().getRandom(random).orElseThrow();
    //?} else
    /*Identifier id = config.templates().getRandomValue(random).orElseThrow();*/
    Rotation rotation = Rotation.getRandom(random);
    StructureTemplate template = level.getLevel().getServer().getStructureTemplateManager().getOrCreate(id);
    BlockPos pos = context.origin().offset(rotatedOffset(rotation, Direction.Axis.X, template)).offset(rotatedOffset(rotation, Direction.Axis.Z, template));
    StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation).setRandom(random).setLiquidSettings(config.liquidSettings()).setKnownShape(!config.updateShapes());
    config.processors().ifPresent(list -> list.value().list().forEach(settings::addProcessor));
    return template.placeInWorld(level, pos, pos, settings, random, 3);
  }

  private static Vec3i rotatedOffset(Rotation rotation, Direction.Axis axis, StructureTemplate template) {
    return rotation.rotate(Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE)).getUnitVec3i().multiply(template.getSize().get(axis) / 2);
  }
}
