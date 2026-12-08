package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public record Scatter(Holder<StructureTemplatePool> pool, float chance, IntProvider count, int cellSize, IntProvider jitter, Optional<String> aroundGroup, float mirrorChance) {
  public static final Codec<Scatter> CODEC = RecordCodecBuilder.create(i -> i.group(
    StructureTemplatePool.CODEC.fieldOf("pool").forGetter(Scatter::pool),
    Codec.floatRange(0, 1).optionalFieldOf("chance", 1f).forGetter(Scatter::chance),
    Compat.INT_PROVIDER_CODEC.fieldOf("count").forGetter(Scatter::count),
    ExtraCodecs.POSITIVE_INT.fieldOf("cell_size").forGetter(Scatter::cellSize),
    Compat.INT_PROVIDER_CODEC.optionalFieldOf("jitter", ConstantInt.ZERO).forGetter(Scatter::jitter),
    Codec.STRING.optionalFieldOf("around_group").forGetter(Scatter::aroundGroup),
    Codec.floatRange(0, 1).optionalFieldOf("mirror_chance", 0f).forGetter(Scatter::mirrorChance)
  ).apply(i, Scatter::new));

  public record Placement(StructurePoolElement element, BlockPos position, Rotation rotation, Mirror mirror) {}

  public List<Placement> place(StructureTemplateManager templates, RandomSource random, StructurePoolElement start, BoundingBox startBox) {
    List<Placement> placements = new ArrayList<>();
    if (!isAround(start) || random.nextFloat() > chance) return placements;
    List<BlockPos> slots = new ArrayList<>();
    for (int cellX = -1; cellX <= 1; cellX++) {
      for (int cellZ = -1; cellZ <= 1; cellZ++) if (cellX != 0 || cellZ != 0) slots.add(new BlockPos(startBox.minX() + cellX * cellSize + jitter.sample(random), startBox.minY(), startBox.minZ() + cellZ * cellSize + jitter.sample(random)));
    }
    int pieces = count.sample(random);
    for (int i = 0; i < pieces && !slots.isEmpty(); i++) {
      BlockPos position = slots.remove(random.nextInt(slots.size()));
      Rotation rotation = Rotation.getRandom(random);
      StructurePoolElement element = pool.value().getRandomTemplate(random);
      Mirror mirror = mirrorChance > 0 && random.nextFloat() < mirrorChance ? Mirror.FRONT_BACK : Mirror.NONE;
      if (!TemplatePiece.boundingBox(templates, element, position, rotation, mirror).intersects(startBox)) placements.add(new Placement(element, position, rotation, mirror));
    }
    return placements;
  }

  private boolean isAround(StructurePoolElement start) {
    if (aroundGroup.isEmpty()) return true;
    for (SinglePoolElement single : TemplatePiece.singles(start)) if (single instanceof LimitedPoolElement limited && limited.group().equals(aroundGroup)) return true;
    return false;
  }
}
