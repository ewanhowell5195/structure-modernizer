package com.ewanhowell.structuremodernizer.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChestBlock.class)
public abstract class ChestBlockMixin {
  @ModifyReturnValue(method = "mirror", at = @At("RETURN"))
  private BlockState structureModernizer$keepDoubleChest(BlockState mirrored, BlockState state, Mirror mirror) {
    return mirror == Mirror.NONE ? mirrored : mirrored.setValue(ChestBlock.TYPE, mirrored.getValue(ChestBlock.TYPE).getOpposite());
  }
}
