package com.ewanhowell.structuremodernizer.world;

import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.util.RandomSource;

public final class Weighted {
  private Weighted() {}

  public static <T> T pick(List<T> entries, ToIntFunction<T> weight, RandomSource random) {
    int total = 0;
    for (T entry : entries) total += weight.applyAsInt(entry);
    if (total == 0) return null;
    int selection = random.nextInt(total);
    for (T entry : entries) {
      selection -= weight.applyAsInt(entry);
      if (selection < 0) return entry;
    }
    throw new IllegalStateException("weights do not add up");
  }
}
