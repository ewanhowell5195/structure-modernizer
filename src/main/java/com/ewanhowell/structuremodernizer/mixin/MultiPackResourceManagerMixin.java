package com.ewanhowell.structuremodernizer.mixin;

import com.ewanhowell.structuremodernizer.Fallbacks;
import com.ewanhowell.structuremodernizer.HidingPackResources;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import java.util.Set;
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
public abstract class MultiPackResourceManagerMixin {
  @Shadow @Final private List<PackResources> packs;

  @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/resources/FallbackResourceManager;push(Lnet/minecraft/server/packs/PackResources;)V"))
  private void structureModernizer$hideFallenBack(FallbackResourceManager manager, PackResources pack, Operation<Void> original, @Local(argsOnly = true) PackType type) {
    if (type == PackType.SERVER_DATA && Fallbacks.isOwnPack(pack) && ((FallbackResourceManagerAccessor) manager).getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) {
      Set<Identifier> hidden = Fallbacks.hiddenFiles(packs, pack);
      if (!hidden.isEmpty()) pack = new HidingPackResources(pack, hidden);
    }
    original.call(manager, pack);
  }
}
