package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

public enum LiquidSettings implements StringRepresentable {
  IGNORE_WATERLOGGING("ignore_waterlogging"),
  APPLY_WATERLOGGING("apply_waterlogging");

  public static final Codec<LiquidSettings> CODEC = StringRepresentable.fromValues(LiquidSettings::values);

  private final String name;

  LiquidSettings(String name) {
    this.name = name;
  }

  @Override
  public String getSerializedName() {
    return name;
  }
}
