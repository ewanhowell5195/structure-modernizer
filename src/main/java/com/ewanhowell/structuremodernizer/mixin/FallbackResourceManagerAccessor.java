package com.ewanhowell.structuremodernizer.mixin;

import net.minecraft.server.packs.resources.FallbackResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(FallbackResourceManager.class)
public interface FallbackResourceManagerAccessor {
  @Accessor("namespace")
  String getNamespace();
}
