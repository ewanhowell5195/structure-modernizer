package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.ewanhowell.structuremodernizer.mixin.ListPoolElementAccessor;
import com.ewanhowell.structuremodernizer.mixin.SinglePoolElementAccessor;
import com.mojang.serialization.DynamicOps;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.pools.ListPoolElement;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public abstract class TemplatePiece extends StructurePiece {
  protected final StructureTemplateManager templates;
  protected final StructurePoolElement element;
  protected BlockPos position;
  protected final Rotation rotation;
  protected final Mirror mirror;

  protected TemplatePiece(StructurePieceType type, StructureTemplateManager templates, StructurePoolElement element, BlockPos position, Rotation rotation, Mirror mirror, BoundingBox box) {
    super(type, 0, box);
    this.templates = templates;
    this.element = element;
    this.position = position;
    this.rotation = rotation;
    this.mirror = mirror;
  }

  protected TemplatePiece(StructurePieceType type, StructurePieceSerializationContext context, CompoundTag tag) {
    super(type, tag);
    DynamicOps<Tag> ops = context.registryAccess().createSerializationContext(NbtOps.INSTANCE);
    this.templates = context.structureTemplateManager();
    this.element = NbtCodecs.read(tag, "pool_element", StructurePoolElement.CODEC, ops);
    this.position = new BlockPos(Compat.integer(tag, "PosX"), Compat.integer(tag, "PosY"), Compat.integer(tag, "PosZ"));
    this.rotation = NbtCodecs.read(tag, "rotation", Rotation.CODEC);
    this.mirror = NbtCodecs.read(tag, "mirror", Mirror.CODEC);
  }

  public static SinglePoolElementAccessor accessor(SinglePoolElement single) {
    return (SinglePoolElementAccessor) (Object) single;
  }

  public static List<SinglePoolElement> singles(StructurePoolElement element) {
    if (element instanceof SinglePoolElement single) return List.of(single);
    if (element instanceof ListPoolElement list) {
      List<SinglePoolElement> out = new ArrayList<>();
      for (StructurePoolElement child : ((ListPoolElementAccessor) list).getElementList()) out.addAll(singles(child));
      return out;
    }
    throw new IllegalStateException("template pieces need single or list pool elements, got " + element);
  }

  public static BoundingBox boundingBox(StructureTemplateManager templates, StructurePoolElement element, BlockPos position, Rotation rotation, Mirror mirror) {
    StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation).setMirror(mirror);
    List<BoundingBox> boxes = new ArrayList<>();
    for (SinglePoolElement single : singles(element)) boxes.add(accessor(single).invokeGetTemplate(templates).getBoundingBox(settings, position));
    return BoundingBox.encapsulatingBoxes(boxes).orElseThrow();
  }

  @Override
  protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
    DynamicOps<Tag> ops = context.registryAccess().createSerializationContext(NbtOps.INSTANCE);
    NbtCodecs.store(tag, "pool_element", StructurePoolElement.CODEC, ops, element);
    tag.putInt("PosX", position.getX());
    tag.putInt("PosY", position.getY());
    tag.putInt("PosZ", position.getZ());
    NbtCodecs.store(tag, "rotation", Rotation.CODEC, rotation);
    NbtCodecs.store(tag, "mirror", Mirror.CODEC, mirror);
  }
}
