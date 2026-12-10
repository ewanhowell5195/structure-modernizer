package com.ewanhowell.structuremodernizer.mixin;

import com.ewanhowell.structuremodernizer.world.EndSpikesFeature;
import java.util.List;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.EndSpikeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=26.3 {
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
//?} else {
/*import java.util.Optional;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.EndSpikeConfiguration;
*///?}

@Mixin(EndSpikeFeature.class)
public abstract class EndSpikeFeatureMixin {
  //? if >=26.3 {
  @Inject(method = "place", at = @At("HEAD"), cancellable = true)
  private void structureModernizer$placeFromData(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin, CallbackInfoReturnable<Boolean> cir) {
    EndSpikeFeature feature = (EndSpikeFeature) (Object) this;
    List<EndSpikeFeature.EndSpike> spikes = feature.spikes().isEmpty() ? EndSpikeFeature.getSpikesForLevel(level) : feature.spikes();
    EndSpikesFeature.Config config = EndSpikesFeature.configured(level).orElse(null);
    if (config != null && EndSpikesFeature.fits(spikes)) cir.setReturnValue(EndSpikesFeature.placeAll(level, random, origin, spikes, new EndSpikesFeature.Config(config.pillars(), feature.crystalInvulnerable(), feature.crystalBeamTarget())));
  }
  //?} else {
  /*@Inject(method = "place", at = @At("HEAD"), cancellable = true)
  private void structureModernizer$placeFromData(FeaturePlaceContext<EndSpikeConfiguration> context, CallbackInfoReturnable<Boolean> cir) {
    WorldGenLevel level = context.level();
    EndSpikeConfiguration feature = context.config();
    List<EndSpikeFeature.EndSpike> spikes = feature.getSpikes().isEmpty() ? EndSpikeFeature.getSpikesForLevel(level) : feature.getSpikes();
    EndSpikesFeature.Config config = EndSpikesFeature.configured(level).orElse(null);
    if (config != null && EndSpikesFeature.fits(spikes)) cir.setReturnValue(EndSpikesFeature.placeAll(level, context.random(), context.origin(), spikes, new EndSpikesFeature.Config(config.pillars(), feature.isCrystalInvulnerable(), Optional.ofNullable(feature.getCrystalBeamTarget()))));
  }
  *///?}
}
