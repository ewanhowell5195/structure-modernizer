package com.ewanhowell.structuremodernizer.datagen;

import com.ewanhowell.structuremodernizer.datagen.structures.BuriedTreasure;
import com.ewanhowell.structuremodernizer.datagen.structures.DesertPyramid;
import com.ewanhowell.structuremodernizer.datagen.structures.Dungeon;
import com.ewanhowell.structuremodernizer.datagen.structures.End;
import com.ewanhowell.structuremodernizer.datagen.structures.EndCity;
import com.ewanhowell.structuremodernizer.datagen.structures.Igloo;
import com.ewanhowell.structuremodernizer.datagen.structures.JungleTemple;
import com.ewanhowell.structuremodernizer.datagen.structures.Mineshaft;
import com.ewanhowell.structuremodernizer.datagen.structures.NetherFortress;
import com.ewanhowell.structuremodernizer.datagen.structures.NetherFossil;
import com.ewanhowell.structuremodernizer.datagen.structures.OceanMonument;
import com.ewanhowell.structuremodernizer.datagen.structures.OceanRuin;
import com.ewanhowell.structuremodernizer.datagen.structures.RuinedPortal;
import com.ewanhowell.structuremodernizer.datagen.structures.Shipwreck;
import com.ewanhowell.structuremodernizer.datagen.structures.Stronghold;
import com.ewanhowell.structuremodernizer.datagen.structures.SwampHut;
import com.ewanhowell.structuremodernizer.datagen.structures.WoodlandMansion;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
//? if <26.3 {
/*import com.ewanhowell.structuremodernizer.datagen.structures.DesertWell;
*///?}

public record StructureProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) implements DataProvider {
  @Override
  public CompletableFuture<?> run(CachedOutput cache) {
    return registries.thenCompose(lookup -> {
      Gen gen = new Gen(lookup, cache, output.getOutputFolder(PackOutput.Target.DATA_PACK));
      Tags.generate(gen);
      Processors.generate(gen);
      SwampHut.generate(gen);
      DesertPyramid.generate(gen);
      JungleTemple.generate(gen);
      BuriedTreasure.generate(gen);
      Igloo.generate(gen);
      RuinedPortal.generate(gen);
      Dungeon.generate(gen);
      NetherFortress.generate(gen);
      WoodlandMansion.generate(gen);
      NetherFossil.generate(gen);
      Shipwreck.generate(gen);
      OceanRuin.generate(gen);
      OceanMonument.generate(gen);
      Stronghold.generate(gen);
      EndCity.generate(gen);
      Mineshaft.generate(gen);
      End.generate(gen);
      //? if <26.3 {
      /*DesertWell.generate(gen);
      *///?}
      return CompletableFuture.allOf(gen.writes.toArray(CompletableFuture[]::new));
    });
  }

  @Override
  public String getName() {
    return "Structure templates";
  }
}
