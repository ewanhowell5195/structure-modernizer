package com.ewanhowell.structuremodernizer.mixin;

import com.ewanhowell.structuremodernizer.Fallbacks;
import com.ewanhowell.structuremodernizer.HidingModResourcePack;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.resource.ModResourcePack;
import net.fabricmc.fabric.impl.resource.loader.FabricModResourcePack;
import net.fabricmc.fabric.impl.resource.loader.GroupResourcePack;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.FallbackResourceManager;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MultiPackResourceManager.class)
public abstract class FabricModsPackMixin {
  @Shadow @Final private List<PackResources> packs;

  @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/resources/FallbackResourceManager;push(Lnet/minecraft/server/packs/PackResources;)V"))
  private void structureModernizer$hideFallenBackInGroup(FallbackResourceManager manager, PackResources pack, Operation<Void> original, @Local(argsOnly = true) PackType type) {
    if (type == PackType.SERVER_DATA && pack instanceof GroupResourcePack group && ((FallbackResourceManagerAccessor) manager).getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) {
      List<ModResourcePack> children = ((GroupResourcePackAccessor) group).getPacks();
      ModResourcePack own = children.stream().filter(Fallbacks::isOwnPack).findFirst().orElse(null);
      if (own != null) {
        Set<Identifier> hidden = Fallbacks.hiddenFiles(packs.stream().<PackResources>flatMap(entry -> entry instanceof GroupResourcePack other ? ((GroupResourcePackAccessor) other).getPacks().stream() : Stream.of(entry)).toList(), own);
        if (!hidden.isEmpty()) pack = new FabricModResourcePack(type, children.stream().map(child -> child == own ? new HidingModResourcePack(own, hidden) : child).toList());
      }
    }
    original.call(manager, pack);
  }
}
