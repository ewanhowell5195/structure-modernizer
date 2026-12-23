package com.ewanhowell.structuremodernizer;

import com.ewanhowell.structuremodernizer.datagen.StructureProvider;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.data.event.GatherDataEvent;

@Mod(StructureModernizer.MOD_ID)
public class StructureModernizerNeoForge {
  public StructureModernizerNeoForge(IEventBus modBus) {
    StructureModernizer.init();
    Registrar.register(modBus);
    //? if >=26.4.1 {
    modBus.addListener(GatherDataEvent.Server.class, event -> event.addProvider(output -> new StructureProvider(output, event.registries())));
    //?} else if >=1.21.4 {
    /*modBus.addListener(GatherDataEvent.Server.class, event -> event.createProvider(StructureProvider::new));
    *///?} else {
    /*modBus.addListener(GatherDataEvent.class, event -> event.getGenerator().addProvider(event.includeServer(), new StructureProvider(event.getGenerator().getPackOutput(), event.getLookupProvider())));
    *///?}
  }
}
