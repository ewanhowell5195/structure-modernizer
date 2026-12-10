package com.ewanhowell.structuremodernizer.datagen;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.common.DungeonHooks;

public final class MonsterRooms {
  private MonsterRooms() {}

  public static void onlyZombies() {
    try {
      Field mobs = DungeonHooks.class.getDeclaredField("dungeonMobs");
      mobs.setAccessible(true);
      mobs.set(null, new ArrayList<>(List.of(new DungeonHooks.DungeonMob(1, EntityType.ZOMBIE))));
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException("cannot set the monster room mobs", e);
    }
  }
}
