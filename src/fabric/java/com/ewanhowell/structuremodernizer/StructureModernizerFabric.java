package com.ewanhowell.structuremodernizer;

import net.fabricmc.api.ModInitializer;

public class StructureModernizerFabric implements ModInitializer {
  @Override
  public void onInitialize() {
    StructureModernizer.init();
  }
}
