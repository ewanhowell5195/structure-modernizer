package com.ewanhowell.structuremodernizer.datagen;

import java.lang.reflect.Field;
import net.neoforged.neoforge.common.MonsterRoomHooks;
//? if >=1.21.5 {
import net.minecraft.util.random.WeightedList;
//?} else {
/*import java.util.List;
import net.minecraft.util.random.Weight;
*///?}
//? if >=26.2 {
import net.minecraft.world.entity.EntityTypes;
//?} else
/*import net.minecraft.world.entity.EntityType;*/

public final class MonsterRooms {
  private MonsterRooms() {}

  public static void onlyZombies() {
    try {
      Field mobs = MonsterRoomHooks.class.getDeclaredField("monsterRoomMobs");
      mobs.setAccessible(true);
      //? if >=1.21.5 {
      mobs.set(null, WeightedList.of(EntityTypes.ZOMBIE));
      //?} else if >=1.20.5 {
      /*mobs.set(null, List.of(new MonsterRoomHooks.MobEntry(EntityType.ZOMBIE, Weight.of(1))));
      *///?} else {
      /*mobs.set(null, new java.util.ArrayList<>(List.of(new DungeonHooks.DungeonMob(1, EntityType.ZOMBIE))));
      *///?}
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException("cannot set the monster room mobs", e);
    }
  }
}
