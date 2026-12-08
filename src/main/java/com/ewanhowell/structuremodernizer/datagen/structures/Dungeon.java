package com.ewanhowell.structuremodernizer.datagen.structures;

import com.ewanhowell.structuremodernizer.datagen.CannedRandom;
import com.ewanhowell.structuremodernizer.datagen.Capture;
import com.ewanhowell.structuremodernizer.datagen.Gen;
import com.ewanhowell.structuremodernizer.datagen.MonsterRooms;
import com.ewanhowell.structuremodernizer.datagen.Pieces;
import com.ewanhowell.structuremodernizer.datagen.Processors;
import com.ewanhowell.structuremodernizer.datagen.Template;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.MonsterRoomFeature;
//? if <26.3 {
/*import java.util.Optional;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
*///?}

public final class Dungeon {
  private static final BlockState COBBLESTONE = Blocks.COBBLESTONE.defaultBlockState();
  private static final BlockState CAVE_AIR = Blocks.CAVE_AIR.defaultBlockState();
  private static final BlockState CHEST = Blocks.CHEST.defaultBlockState();
  private static final int MOSSY = 1;
  private static final int ZOMBIE = 1;
  private static final int CHEST_TRIES = 3;

  private Dungeon() {}

  public static void generate(Gen gen) {
    MonsterRooms.onlyZombies();
    List<String> elements = new ArrayList<>();
    for (int xr = 2; xr <= 3; xr++) {
      for (int zr = 2; zr <= 3; zr++) {
        String size = (xr * 2 + 1) + "x" + (zr * 2 + 1);
        BlockPos origin = new BlockPos(xr + 1, 1, zr + 1);
        Template room = Template.fromCapture(run(xr, zr, origin, xr, zr), gen.registries);
        room.size = new BlockPos(xr * 2 + 3, 6, zr * 2 + 3);
        room.originY = 1;
        for (int y = 1; y <= 4; y++) room.blocks.put(new BlockPos(0, y, 0), COBBLESTONE);
        if (room.blocks.containsValue(CHEST)) throw new IllegalStateException("chest in the base dungeon room");
        if (!room.blocks.get(origin).is(Blocks.SPAWNER) || !room.blockNbt.get(origin).toString().contains("minecraft:zombie")) throw new IllegalStateException("no zombie spawner in the dungeon room");

        Template spawner = new Template();
        spawner.size = room.size;
        spawner.originY = room.originY;
        spawner.blocks.put(origin, room.blocks.get(origin));
        spawner.blockNbt.put(origin, room.blockNbt.remove(origin));

        BlockPos wallChest = origin.offset(-xr, 0, 0);
        Capture chestRun = run(xr, zr, origin, 0, zr);
        if (!chestRun.placed.get(wallChest).is(Blocks.CHEST)) throw new IllegalStateException("no chest against the dungeon wall");
        for (int x = -xr; x <= xr; x++) {
          for (int z = -zr; z <= zr; z++) {
            BlockPos pos = origin.offset(x, 0, z);
            room.blocks.put(pos, CHEST);
            room.blockNbt.put(pos, chestRun.blockEntityTag(wallChest, gen.registries));
          }
        }

        gen.template("structure_modernizer:dungeon/room_" + size, room);
        gen.template("structure_modernizer:dungeon/spawner_" + size, spawner);
        elements.add(Pieces.list(Pieces.single("structure_modernizer:dungeon/room_" + size, "structure_modernizer:dungeon/room"), Pieces.single("structure_modernizer:dungeon/spawner_" + size, "structure_modernizer:dungeon/spawner")));
      }
    }

    gen.json("worldgen/template_pool", "structure_modernizer:dungeon", Pieces.pool(elements.toArray(String[]::new)));

    gen.json("worldgen/processor_list", "structure_modernizer:dungeon/room", """
      {
        "processors": [
          {
            "processor_type": "structure_modernizer:require",
            "blocks": ["minecraft:cobblestone", "minecraft:mossy_cobblestone"],
            "test": { "type": "block", "side": "below", "predicate": "solid" },
            "otherwise": %1$s
          },
          {
            "processor_type": "structure_modernizer:require",
            "blocks": ["minecraft:cobblestone", "minecraft:mossy_cobblestone"],
            "test": { "type": "block", "side": "self", "predicate": "solid" }
          },
          {
            "processor_type": "structure_modernizer:seeded_rule",
            "rules": [%2$s]
          },
          {
            "processor_type": "minecraft:protected_blocks",
            "value": "#minecraft:features_cannot_replace"
          },
          {
            "processor_type": "structure_modernizer:random_attempts",
            "blocks": "minecraft:chest",
            "count": 2,
            "tries": %3$d,
            "solid_neighbors": 1,
            "face_away": true,
            "otherwise": %1$s
          }
        ]
      }
      """.formatted(Pieces.stateJson(CAVE_AIR), Processors.rule(Processors.randomBlockMatch(Blocks.MOSSY_COBBLESTONE, 0.25), COBBLESTONE), CHEST_TRIES));

    gen.json("worldgen/processor_list", "structure_modernizer:dungeon/spawner", """
      {
        "processors": [
          {
            "processor_type": "structure_modernizer:seeded_rule",
            "rules": [%s, %s]
          },
          {
            "processor_type": "minecraft:protected_blocks",
            "value": "#minecraft:features_cannot_replace"
          }
        ]
      }
      """.formatted(spawnerRule("minecraft:skeleton", 0.25), spawnerRule("minecraft:spider", 1 / 3d)));

    //? if >=26.3 {
    gen.json("worldgen/feature", "minecraft:monster_room", """
      {
        "type": "structure_modernizer:enclosed_room",
        "rooms": "structure_modernizer:dungeon",
        "min_openings": 1,
        "max_openings": 5
      }
      """);
    //?} else {
    /*gen.json("worldgen/configured_feature", "minecraft:monster_room", """
      {
        "type": "structure_modernizer:enclosed_room",
        "config": {
          "rooms": "structure_modernizer:dungeon",
          "min_openings": 1,
          "max_openings": 5
        }
      }
      """);
    *///?}
  }

  private static Capture run(int xr, int zr, BlockPos origin, int chestX, int chestZ) {
    CannedRandom random = new CannedRandom(0.5f, false).script(xr - 2, zr - 2);
    for (int i = 0; i < (xr * 2 + 3) * (zr * 2 + 3); i++) random.script(MOSSY);
    for (int i = 0; i < CHEST_TRIES; i++) random.script(chestX, chestZ);
    random.intVal = ZOMBIE;
    Capture capture = new Capture(random);
    capture.groundY = 1000;
    capture.world.put(new BlockPos(0, 1, 0), Blocks.AIR.defaultBlockState());
    capture.world.put(new BlockPos(0, 2, 0), Blocks.AIR.defaultBlockState());
    //? if >=26.3 {
    if (!new MonsterRoomFeature().place(capture.level(), null, random, origin)) throw new IllegalStateException("dungeon room was not placed");
    //?} else
    /*if (!new MonsterRoomFeature(NoneFeatureConfiguration.CODEC).place(new FeaturePlaceContext<>(Optional.empty(), capture.level(), null, random, origin, NoneFeatureConfiguration.INSTANCE))) throw new IllegalStateException("dungeon room was not placed");*/
    return capture;
  }

  private static String spawnerRule(String mob, double probability) {
    return Processors.rule(Processors.randomBlockMatch(Blocks.SPAWNER, probability), Blocks.SPAWNER.defaultBlockState(), "{ \"type\": \"minecraft:append_static\", \"data\": { \"SpawnData\": { \"entity\": { \"id\": \"" + mob + "\" } } } }");
  }
}
