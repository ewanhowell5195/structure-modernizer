package com.ewanhowell.structuremodernizer.datagen;

import java.lang.reflect.Field;
import net.neoforged.neoforge.common.MonsterRoomHooks;
//? if >=26.2 {
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.EntityTypes;
//?} else {
/*import java.util.List;
import net.minecraft.util.random.Weight;
import net.minecraft.world.entity.EntityType;
*///?}

public final class MonsterRooms {
  private MonsterRooms() {}

  public static void onlyZombies() {
    try {
      Field mobs = MonsterRoomHooks.class.getDeclaredField("monsterRoomMobs");
      mobs.setAccessible(true);
      //? if >=26.2 {
      mobs.set(null, WeightedList.of(EntityTypes.ZOMBIE));
      //?} else {
      /*mobs.set(null, List.of(new MonsterRoomHooks.MobEntry(EntityType.ZOMBIE, Weight.of(1))));
      *///?}
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException("cannot set the monster room mobs", e);
    }
  }
}
