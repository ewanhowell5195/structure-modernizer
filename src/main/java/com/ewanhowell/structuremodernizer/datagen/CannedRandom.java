package com.ewanhowell.structuremodernizer.datagen;

import java.util.ArrayDeque;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;

public class CannedRandom implements RandomSource {
  private final float floatVal;
  private final boolean boolVal;
  public int intVal;
  private final ArrayDeque<Integer> script = new ArrayDeque<>();

  public CannedRandom(float floatVal, boolean boolVal) {
    this.floatVal = floatVal;
    this.boolVal = boolVal;
  }

  public CannedRandom script(int... values) {
    for (int v : values) script.add(v);
    return this;
  }

  @Override public RandomSource fork() { return new CannedRandom(floatVal, boolVal); }
  @Override public PositionalRandomFactory forkPositional() { throw new UnsupportedOperationException("forkPositional"); }
  @Override public void setSeed(long seed) {}
  @Override public int nextInt() { return 0; }
  @Override public int nextInt(int bound) { return Math.min(script.isEmpty() ? intVal : script.poll(), bound - 1); }
  @Override public long nextLong() { return 0; }
  @Override public boolean nextBoolean() { return boolVal; }
  @Override public float nextFloat() { return floatVal; }
  @Override public double nextDouble() { return floatVal; }
  @Override public double nextGaussian() { return 0; }
}
