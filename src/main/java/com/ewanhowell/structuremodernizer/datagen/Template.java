package com.ewanhowell.structuremodernizer.datagen;

import com.ewanhowell.structuremodernizer.Compat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.FrontAndTop;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

public class Template {
  public record EntityInfo(Vec3 pos, CompoundTag nbt) {}

  public final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
  public final Map<BlockPos, CompoundTag> blockNbt = new HashMap<>();
  public final List<EntityInfo> entities = new ArrayList<>();
  public BlockPos size;
  public int originY;

  public static Template fromCapture(Capture capture, HolderLookup.Provider registries) {
    Template t = new Template();
    for (Map.Entry<BlockPos, BlockState> e : capture.placed.entrySet()) {
      t.blocks.put(e.getKey(), e.getValue());
      CompoundTag tag = capture.blockEntityTag(e.getKey(), registries);
      if (tag != null) t.blockNbt.put(e.getKey(), tag);
    }
    return t;
  }

  public Map<BlockPos, String> dataMarkers() {
    Map<BlockPos, String> markers = new LinkedHashMap<>();
    blocks.forEach((pos, state) -> {
      if (!state.is(Blocks.STRUCTURE_BLOCK)) return;
      CompoundTag tag = blockNbt.get(pos);
      if (tag == null || !Compat.string(tag, "mode").equals("DATA")) throw new IllegalStateException("structure block that is not a data marker at " + pos);
      markers.put(pos, Compat.string(tag, "metadata"));
    });
    return markers;
  }

  public static Template load(CompoundTag root) {
    Template t = new Template();
    t.size = Compat.blockPos(root, "size");
    List<CompoundTag> palette = Compat.compounds(root, "palette");
    for (CompoundTag block : Compat.compounds(root, "blocks")) {
      BlockPos pos = Compat.blockPos(block, "pos");
      t.blocks.put(pos, Compat.blockState(palette.get(Compat.integer(block, "state"))));
      Compat.compound(block, "nbt").ifPresent(tag -> t.blockNbt.put(pos, tag));
    }
    for (CompoundTag entity : Compat.compounds(root, "entities")) t.entities.add(new EntityInfo(Compat.vec3(entity, "pos"), Compat.compound(entity, "nbt").orElseGet(CompoundTag::new)));
    return t;
  }

  public void jigsaw(BlockPos pos, FrontAndTop orientation, String name, String target, String pool) {
    BlockState state = blocks.get(pos);
    if (state == null) throw new IllegalStateException("no block to put a jigsaw over at " + pos);
    if (state.is(Blocks.JIGSAW)) throw new IllegalStateException("two jigsaws at " + pos);
    if (blockNbt.containsKey(pos)) throw new IllegalStateException("jigsaw would replace a block entity at " + pos);
    CompoundTag tag = new CompoundTag();
    tag.putString("id", "minecraft:jigsaw");
    tag.putString("name", name);
    tag.putString("target", target);
    tag.putString("pool", pool);
    tag.putString("final_state", BlockStateParser.serialize(state));
    tag.putString("joint", "aligned");
    tag.putInt("placement_priority", 0);
    tag.putInt("selection_priority", 0);
    blocks.put(pos, Blocks.JIGSAW.defaultBlockState().setValue(JigsawBlock.ORIENTATION, orientation));
    blockNbt.put(pos, tag);
  }

  public Template copy() {
    Template t = new Template();
    t.blocks.putAll(blocks);
    blockNbt.forEach((p, tag) -> t.blockNbt.put(p, tag.copy()));
    for (EntityInfo e : entities) t.entities.add(new EntityInfo(e.pos(), e.nbt().copy()));
    t.size = size;
    t.originY = originY;
    return t;
  }

  public Template inBox(BoundingBox box) {
    int minY = box.minY();
    int maxY = box.maxY();
    for (BlockPos p : blocks.keySet()) {
      if (p.getX() < box.minX() || p.getX() > box.maxX() || p.getZ() < box.minZ() || p.getZ() > box.maxZ()) throw new IllegalStateException("block outside the piece footprint at " + p);
      minY = Math.min(minY, p.getY());
      maxY = Math.max(maxY, p.getY());
    }
    BlockPos offset = new BlockPos(-box.minX(), -minY, -box.minZ());
    Template t = new Template();
    blocks.forEach((p, s) -> t.blocks.put(p.offset(offset), s));
    blockNbt.forEach((p, tag) -> t.blockNbt.put(p.offset(offset), tag));
    for (EntityInfo e : entities) t.entities.add(new EntityInfo(e.pos().add(offset.getX(), offset.getY(), offset.getZ()), e.nbt()));
    t.originY = box.minY() - minY;
    t.size = new BlockPos(box.getXSpan(), maxY - minY + 1, box.getZSpan());
    return t;
  }

  public Template transformed(Mirror mirror, Rotation rotation) {
    BlockPos a = StructureTemplate.transform(BlockPos.ZERO, mirror, rotation, BlockPos.ZERO);
    BlockPos b = StructureTemplate.transform(size.offset(-1, -1, -1), mirror, rotation, BlockPos.ZERO);
    BlockPos shift = new BlockPos(-Math.min(a.getX(), b.getX()), 0, -Math.min(a.getZ(), b.getZ()));
    Template t = new Template();
    blocks.forEach((p, s) -> t.blocks.put(StructureTemplate.transform(p, mirror, rotation, BlockPos.ZERO).offset(shift), s.mirror(mirror).rotate(rotation)));
    blockNbt.forEach((p, tag) -> t.blockNbt.put(StructureTemplate.transform(p, mirror, rotation, BlockPos.ZERO).offset(shift), tag));
    for (EntityInfo e : entities) t.entities.add(new EntityInfo(StructureTemplate.transform(e.pos(), mirror, rotation, BlockPos.ZERO).add(shift.getX(), 0, shift.getZ()), e.nbt()));
    t.size = new BlockPos(Math.abs(a.getX() - b.getX()) + 1, size.getY(), Math.abs(a.getZ() - b.getZ()) + 1);
    t.originY = originY;
    return t;
  }

  public boolean sameAs(Template other) {
    return size.equals(other.size) && originY == other.originY && blocks.equals(other.blocks) && blockNbt.equals(other.blockNbt) && entities.equals(other.entities);
  }

  public CompoundTag toNbt() {
    ListTag palette = new ListTag();
    Map<BlockState, Integer> paletteIndex = new LinkedHashMap<>();
    ListTag blockList = new ListTag();
    blocks.forEach((p, state) -> {
      CompoundTag b = new CompoundTag();
      b.putInt("state", paletteIndex.computeIfAbsent(state, s -> {
        palette.add(NbtUtils.writeBlockState(s));
        return palette.size() - 1;
      }));
      b.put("pos", intList(p));
      CompoundTag tag = blockNbt.get(p);
      if (tag != null) b.put("nbt", tag);
      blockList.add(b);
    });

    ListTag entityList = new ListTag();
    for (EntityInfo e : entities) {
      CompoundTag tag = new CompoundTag();
      ListTag pos = new ListTag();
      for (double v : new double[] {e.pos().x, e.pos().y, e.pos().z}) pos.add(DoubleTag.valueOf(v));
      tag.put("pos", pos);
      //? if >=1.19.4 {
      tag.put("blockPos", intList(BlockPos.containing(e.pos())));
      //?} else
      /*tag.put("blockPos", intList(new BlockPos(e.pos())));*/
      tag.put("nbt", e.nbt());
      entityList.add(tag);
    }

    CompoundTag root = new CompoundTag();
    root.put("size", intList(size));
    root.put("palette", palette);
    root.put("blocks", blockList);
    root.put("entities", entityList);
    root.putInt("DataVersion", Compat.dataVersion());
    return root;
  }

  private static ListTag intList(BlockPos pos) {
    ListTag list = new ListTag();
    for (int v : new int[] {pos.getX(), pos.getY(), pos.getZ()}) list.add(IntTag.valueOf(v));
    return list;
  }
}
