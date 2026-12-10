package com.ewanhowell.structuremodernizer.mixin;

import java.util.List;
import net.fabricmc.fabric.api.resource.ModResourcePack;
import net.fabricmc.fabric.impl.resource.loader.GroupResourcePack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = GroupResourcePack.class, remap = false)
public interface GroupResourcePackAccessor {
  @Accessor
  List<ModResourcePack> getPacks();
}
