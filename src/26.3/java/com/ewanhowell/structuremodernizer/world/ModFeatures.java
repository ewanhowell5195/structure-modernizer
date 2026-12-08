package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Registrar;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ModFeatures {
  private ModFeatures() {}

  public static void init() {
    Registrar.register(BuiltInRegistries.FEATURE_TYPE, "anchored_template", () -> AnchoredTemplateFeature.CODEC);
    Registrar.register(BuiltInRegistries.FEATURE_TYPE, "enclosed_room", () -> EnclosedRoomFeature.CODEC);
    Registrar.register(BuiltInRegistries.FEATURE_TYPE, "end_spikes", () -> EndSpikesFeature.CODEC);
  }
}
