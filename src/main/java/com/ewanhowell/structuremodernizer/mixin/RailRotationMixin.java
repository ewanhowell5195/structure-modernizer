package com.ewanhowell.structuremodernizer.mixin;

import net.minecraft.world.level.block.DetectorRailBlock;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.RailBlock;
import org.spongepowered.asm.mixin.Mixin;
//? if <1.20.3 {
/*import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}

@Mixin({RailBlock.class, PoweredRailBlock.class, DetectorRailBlock.class})
public abstract class RailRotationMixin {
  //? if <1.20.3 {
  /*@Inject(method = "rotate", at = @At("HEAD"), cancellable = true)
  private void structureModernizer$keepStraightRails(BlockState state, Rotation rotation, CallbackInfoReturnable<BlockState> cir) {
    RailShape shape = state.getValue(((BaseRailBlock) (Object) this).getShapeProperty());
    if (rotation == Rotation.CLOCKWISE_180 && (shape == RailShape.NORTH_SOUTH || shape == RailShape.EAST_WEST)) cir.setReturnValue(state);
  }
  *///?}
}
