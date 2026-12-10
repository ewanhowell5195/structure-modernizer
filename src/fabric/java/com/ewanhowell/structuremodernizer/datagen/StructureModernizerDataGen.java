package com.ewanhowell.structuremodernizer.datagen;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

public class StructureModernizerDataGen implements DataGeneratorEntrypoint {
  @Override
  public void onInitializeDataGenerator(FabricDataGenerator generator) {
    //? if >=1.19.3 {
    generator.createPack().addProvider(StructureProvider::new);
    //?} else
    /*generator.addProvider(StructureProvider::new);*/
  }
}
