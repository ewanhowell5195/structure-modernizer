package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

public class OverlayFeature extends Feature<OverlayFeature.Config> {
  public record Config(HolderSet<PlacedFeature> features) implements FeatureConfiguration {
    public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
      ExtraCodecs.nonEmptyHolderSet(PlacedFeature.LIST_CODEC).fieldOf("features").forGetter(Config::features)
    ).apply(i, Config::new));

    //? if >=26.1 {
    @Override
    public Stream<Holder<ConfiguredFeature<?, ?>>> getSubFeatures() {
      return features.stream().flatMap(feature -> feature.value().getFeatures());
    }
    //?} else {
    /*@Override
    public Stream<ConfiguredFeature<?, ?>> getFeatures() {
      return features.stream().flatMap(feature -> feature.value().getFeatures());
    }
    *///?}
  }

  public OverlayFeature(Codec<Config> codec) {
    super(codec);
  }

  @Override
  public boolean place(FeaturePlaceContext<Config> context) {
    boolean placedAny = false;
    for (Holder<PlacedFeature> feature : context.config().features()) placedAny |= feature.value().place(context.level(), context.chunkGenerator(), context.random(), context.origin());
    return placedAny;
  }
}
