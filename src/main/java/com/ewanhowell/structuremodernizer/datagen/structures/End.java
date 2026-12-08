package com.ewanhowell.structuremodernizer.datagen.structures;

import com.ewanhowell.structuremodernizer.datagen.CannedRandom;
import com.ewanhowell.structuremodernizer.datagen.Capture;
import com.ewanhowell.structuremodernizer.datagen.Gen;
import com.ewanhowell.structuremodernizer.datagen.Template;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
//? if >=26.3 {
import net.minecraft.world.level.levelgen.feature.EndGatewayFeature;
import net.minecraft.world.level.levelgen.feature.EndSpikeFeature;
//?} else {
/*import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.EndGatewayConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SpikeConfiguration;
*///?}

public final class End {
  private static final int SPIKE_SIZES = 10;
  private static final BoundingBox GATEWAY = new BoundingBox(-1, -2, -1, 1, 2, 1);
  private static final BoundingBox PODIUM = new BoundingBox(-4, -1, -4, 4, 32, 4);

  private End() {}

  public static void generate(Gen gen) {
    List<String> pillars = new ArrayList<>();
    for (int size = 0; size < SPIKE_SIZES; size++) {
      String id = "structure_modernizer:end_spike/pillar_" + size;
      gen.template(id, spike(gen, size));
      pillars.add("\"" + id + "\"");
    }
    feature(gen, "minecraft:end_spike", "end_spikes", """
      "pillars": [%s]
      """.formatted(String.join(", ", pillars)));

    Template gateway = Template.fromCapture(gateway(), gen.registries);
    gateway.blockNbt.clear();
    gen.template("structure_modernizer:end_gateway/gateway", gateway.inBox(GATEWAY));
    String gatewayLayers = """
      "anchor": %s,
      "layers": [{ "template": "structure_modernizer:end_gateway/gateway" }]
      """.formatted(anchor(GATEWAY));
    BlockPos exit = ServerLevel.END_SPAWN_POINT;
    feature(gen, "minecraft:end_gateway_return", "anchored_template", gatewayLayers + """
      , "exit": [%d, %d, %d],
      "exact": true
      """.formatted(exit.getX(), exit.getY(), exit.getZ()));
    feature(gen, "minecraft:end_gateway_delayed", "anchored_template", gatewayLayers);

    Map<Boolean, Capture> podiums = new HashMap<>();
    for (boolean active : new boolean[] {false, true}) podiums.put(active, podium(active));
    Template pillar = repeated(podiums.get(true));
    if (!pillar.sameAs(repeated(podiums.get(false)))) throw new IllegalStateException("the active and inactive end podium pillars differ");
    gen.template("structure_modernizer:end_podium/pillar", pillar);
    //? if >=26.3 {
    String namespace = "minecraft";
    //?} else
    /*String namespace = "structure_modernizer";*/
    for (boolean active : new boolean[] {false, true}) {
      String name = active ? "active" : "inactive";
      Capture capture = podiums.get(active);
      Template base = first(capture);
      TreeSet<String> dropped = new TreeSet<>();
      base.blocks.forEach((pos, state) -> {
        if (capture.destroyed.contains(pos.offset(PODIUM.minX(), PODIUM.minY(), PODIUM.minZ()))) dropped.add(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
      });
      base.blocks.forEach((pos, state) -> {
        if (dropped.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()) && !capture.destroyed.contains(pos.offset(PODIUM.minX(), PODIUM.minY(), PODIUM.minZ()))) throw new IllegalStateException("end podium " + name + " only drops some of its " + state + " at " + pos);
      });
      gen.template("structure_modernizer:end_podium/" + name, base);
      String drops = dropped.isEmpty() ? "" : ", \"drop_replaced\": [" + String.join(", ", dropped.stream().map(block -> "\"" + block + "\"").toList()) + "]";
      feature(gen, namespace + ":end_podium_" + name, "anchored_template", """
        "anchor": %s,
        "layers": [
          { "template": "structure_modernizer:end_podium/%s"%s },
          { "template": "structure_modernizer:end_podium/pillar" }
        ]
        """.formatted(anchor(PODIUM), name, drops));
    }
  }

  private static void feature(Gen gen, String id, String type, String fields) {
    //? if >=26.3 {
    gen.json("worldgen/feature", id, "{ \"type\": \"structure_modernizer:" + type + "\", " + fields + " }");
    //?} else
    /*gen.json("worldgen/configured_feature", id, "{ \"type\": \"structure_modernizer:" + type + "\", \"config\": { " + fields + " } }");*/
  }

  private static String anchor(BoundingBox box) {
    return "[%d, %d, %d]".formatted(-box.minX(), -box.minY(), -box.minZ());
  }

  private static Template spike(Gen gen, int size) {
    int radius = 2 + size / 3;
    int height = 76 + size * 3;
    boolean guarded = size == 1 || size == 2;
    Capture capture = new Capture(new CannedRandom(0.5f, false));
    capture.minY = 0;
    capture.stopAtLevel = true;
    try {
      //? if >=26.3 {
      new EndSpikeFeature(List.of(new EndSpikeFeature.EndSpike(0, 0, radius, height, guarded)), false, Optional.empty()).place(capture.level(), null, capture.random, BlockPos.ZERO);
      //?} else
      /*Feature.END_SPIKE.place(new FeaturePlaceContext<>(Optional.empty(), capture.level(), null, capture.random, BlockPos.ZERO, new SpikeConfiguration(false, List.of(new SpikeFeature.EndSpike(0, 0, radius, height, guarded)), null)));*/
      throw new IllegalStateException("end spike " + size + " never placed its crystal");
    } catch (Capture.LevelRequested e) {
      return Template.fromCapture(capture, gen.registries).inBox(new BoundingBox(-radius, 0, -radius, radius, height + 10, radius));
    }
  }

  private static Capture gateway() {
    Capture capture = new Capture(new CannedRandom(0.5f, false));
    //? if >=26.3 {
    if (!EndGatewayFeature.delayedExitSearch().place(capture.level(), null, capture.random, BlockPos.ZERO)) throw new IllegalStateException("end gateway was not placed");
    //?} else
    /*if (!Feature.END_GATEWAY.place(new FeaturePlaceContext<>(Optional.empty(), capture.level(), null, capture.random, BlockPos.ZERO, EndGatewayConfiguration.delayedExitSearch()))) throw new IllegalStateException("end gateway was not placed");*/
    return capture;
  }

  private static Capture podium(boolean active) {
    Capture capture = new Capture(new CannedRandom(0.5f, false));
    capture.groundY = PODIUM.maxY() + 1;
    //? if >=26.3 {
    if (!new EndPodiumFeature(active).place(capture.level(), null, capture.random, BlockPos.ZERO)) throw new IllegalStateException("end podium was not placed");
    //?} else
    /*if (!new EndPodiumFeature(active).place(new FeaturePlaceContext<>(Optional.empty(), capture.level(), null, capture.random, BlockPos.ZERO, NoneFeatureConfiguration.INSTANCE))) throw new IllegalStateException("end podium was not placed");*/
    return capture;
  }

  private static Template first(Capture capture) {
    Map<BlockPos, BlockState> states = new LinkedHashMap<>();
    capture.setCalls.forEach(call -> states.putIfAbsent(call.getKey(), call.getValue()));
    return inPodium(states);
  }

  private static Template repeated(Capture capture) {
    Map<BlockPos, Integer> counts = new HashMap<>();
    capture.setCalls.forEach(call -> counts.merge(call.getKey(), 1, Integer::sum));
    Map<BlockPos, BlockState> states = new LinkedHashMap<>();
    capture.setCalls.forEach(call -> {
      if (counts.get(call.getKey()) > 1) states.put(call.getKey(), call.getValue());
    });
    return inPodium(states);
  }

  private static Template inPodium(Map<BlockPos, BlockState> states) {
    Template template = new Template();
    template.blocks.putAll(states);
    return template.inBox(PODIUM);
  }
}
