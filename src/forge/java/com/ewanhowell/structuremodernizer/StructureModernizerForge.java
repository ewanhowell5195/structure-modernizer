package com.ewanhowell.structuremodernizer;

import com.ewanhowell.structuremodernizer.datagen.StructureProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(StructureModernizer.MOD_ID)
public class StructureModernizerForge {
  public StructureModernizerForge() {
    IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
    StructureModernizer.init();
    Registrar.register(modBus);
    modBus.addListener((GatherDataEvent event) -> {
      for (Block block : BuiltInRegistries.BLOCK) block.getStateDefinition().getPossibleStates().forEach(BlockState::initCache);
      //? if >=1.19.3 {
      event.getGenerator().addProvider(event.includeServer(), new StructureProvider(event.getGenerator().getPackOutput(), event.getLookupProvider()));
      //?} else
      /*event.getGenerator().addProvider(event.includeServer(), new StructureProvider(event.getGenerator()));*/
    });
  }
}
