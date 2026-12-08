package com.ewanhowell.structuremodernizer.mixin;

import com.ewanhowell.structuremodernizer.world.AnchoredTemplateFeature;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.feature.EndGatewayFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=26.3 {
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
//?} else {
/*import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.EndGatewayConfiguration;
*///?}

@Mixin(EndGatewayFeature.class)
public abstract class EndGatewayFeatureMixin {
  @Unique private static final Identifier structureModernizer$GATEWAY = Identifier.withDefaultNamespace("end_gateway_delayed");

  //? if >=26.3 {
  @Inject(method = "place", at = @At("HEAD"), cancellable = true)
  private void structureModernizer$placeFromData(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin, CallbackInfoReturnable<Boolean> cir) {
    EndGatewayFeature feature = (EndGatewayFeature) (Object) this;
    if (AnchoredTemplateFeature.placeConfigured(level, structureModernizer$GATEWAY, random, origin, feature.exit(), feature.exact())) cir.setReturnValue(true);
  }
  //?} else {
  /*@Inject(method = "place", at = @At("HEAD"), cancellable = true)
  private void structureModernizer$placeFromData(FeaturePlaceContext<EndGatewayConfiguration> context, CallbackInfoReturnable<Boolean> cir) {
    EndGatewayConfiguration config = context.config();
    if (AnchoredTemplateFeature.placeConfigured(context.level(), structureModernizer$GATEWAY, context.random(), context.origin(), config.getExit(), config.isExitExact())) cir.setReturnValue(true);
  }
  *///?}
}
