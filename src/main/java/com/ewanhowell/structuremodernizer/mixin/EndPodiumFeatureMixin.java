package com.ewanhowell.structuremodernizer.mixin;

import com.ewanhowell.structuremodernizer.world.AnchoredTemplateFeature;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=26.3 {
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
//?} else {
/*import com.ewanhowell.structuremodernizer.StructureModernizer;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
*///?}

@Mixin(EndPodiumFeature.class)
public abstract class EndPodiumFeatureMixin {
  //? if >=26.3 {
  @Inject(method = "place", at = @At("HEAD"), cancellable = true)
  private void structureModernizer$placeFromData(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin, CallbackInfoReturnable<Boolean> cir) {
    Identifier id = Identifier.withDefaultNamespace(((EndPodiumFeature) (Object) this).active() ? "end_podium_active" : "end_podium_inactive");
    if (AnchoredTemplateFeature.placeConfigured(level, id, random, origin)) cir.setReturnValue(true);
  }
  //?} else {
  /*@Shadow @Final private boolean active;

  @Inject(method = "place", at = @At("HEAD"), cancellable = true)
  private void structureModernizer$placeFromData(FeaturePlaceContext<NoneFeatureConfiguration> context, CallbackInfoReturnable<Boolean> cir) {
    if (AnchoredTemplateFeature.placeConfigured(context.level(), StructureModernizer.id(active ? "end_podium_active" : "end_podium_inactive"), context.random(), context.origin())) cir.setReturnValue(true);
  }
  *///?}
}
