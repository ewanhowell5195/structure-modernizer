package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Registrar;
import net.minecraft.core.registries.BuiltInRegistries;
//? if <26.3 {
/*import com.ewanhowell.structuremodernizer.StructureModernizer;
import java.util.function.Supplier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
*///?}

public final class ModFeatures {
  //? if <26.3 {
  /*public static final Supplier<PlacementModifierType<OffsetPlacement>> OFFSET = Registrar.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, "offset", () -> () -> OffsetPlacement.CODEC);
  public static final Supplier<PlacementModifierType<RandomlySelectedPlacement>> RANDOMLY_SELECTED = Registrar.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, "randomly_selected", () -> () -> RandomlySelectedPlacement.CODEC);

  *///?}
  private ModFeatures() {}

  public static void init() {
    //? if >=26.3 {
    Registrar.register(BuiltInRegistries.FEATURE_TYPE, "anchored_template", () -> AnchoredTemplateFeature.CODEC);
    Registrar.register(BuiltInRegistries.FEATURE_TYPE, "enclosed_room", () -> EnclosedRoomFeature.CODEC);
    Registrar.register(BuiltInRegistries.FEATURE_TYPE, "end_spikes", () -> EndSpikesFeature.CODEC);
    //?} else {
    /*Registrar.register(BuiltInRegistries.FEATURE, "anchored_template", () -> new AnchoredTemplateFeature(AnchoredTemplateFeature.Config.CODEC.codec()));
    Registrar.register(BuiltInRegistries.FEATURE, "enclosed_room", () -> new EnclosedRoomFeature(EnclosedRoomFeature.Config.CODEC));
    Registrar.register(BuiltInRegistries.FEATURE, "end_spikes", () -> new EndSpikesFeature(EndSpikesFeature.Config.CODEC.codec()));
    Registrar.register(BuiltInRegistries.FEATURE, "overlay", () -> new OverlayFeature(OverlayFeature.Config.CODEC));
    Registrar.register(BuiltInRegistries.FEATURE, "template", () -> new TemplateFeature(TemplateFeature.Config.CODEC));
    StructureModernizer.processor("attach_entities", AttachEntitiesProcessor.CODEC);
    *///?}
  }
}
