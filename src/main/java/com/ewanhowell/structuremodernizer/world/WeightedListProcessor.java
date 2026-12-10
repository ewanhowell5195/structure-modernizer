package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
//? if >=1.21.5 {
import net.minecraft.util.random.WeightedList;
//?} else {
/*import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.random.Weight;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.util.random.WeightedRandomList;
*///?}

public class WeightedListProcessor extends DelegatingProcessor {
  //? if >=1.21.5 {
  public static final MapCodec<WeightedListProcessor> CODEC = WeightedList.nonEmptyCodec(StructureProcessorType.LIST_CODEC.fieldOf("processors")).fieldOf("lists").xmap(WeightedListProcessor::new, p -> p.lists);

  private final WeightedList<Holder<StructureProcessorList>> lists;

  public WeightedListProcessor(WeightedList<Holder<StructureProcessorList>> lists) {
    super(CODEC);
    this.lists = lists;
  }

  @Override
  protected List<StructureProcessor> select(LevelReader level, BlockPos position) {
    return lists.getRandomOrThrow(random(level, position)).value().list();
  }

  @Override
  protected List<StructureProcessor> allProcessors() {
    return lists.unwrap().stream().flatMap(entry -> entry.value().value().list().stream()).toList();
  }
  //?} else {
  /*private static final Codec<WeightedEntry.Wrapper<Holder<StructureProcessorList>>> ENTRY_CODEC = RecordCodecBuilder.create(i -> i.group(
    StructureProcessorType.LIST_CODEC.fieldOf("processors").forGetter(WeightedEntry.Wrapper::data),
    Weight.CODEC.fieldOf("weight").forGetter(WeightedEntry.Wrapper::weight)
  ).apply(i, WeightedEntry.Wrapper::new));

  public static final MapCodec<WeightedListProcessor> CODEC = ExtraCodecs.nonEmptyList(ENTRY_CODEC.listOf()).fieldOf("lists").xmap(entries -> new WeightedListProcessor(WeightedRandomList.create(entries)), processor -> processor.lists.unwrap());

  private final WeightedRandomList<WeightedEntry.Wrapper<Holder<StructureProcessorList>>> lists;

  public WeightedListProcessor(WeightedRandomList<WeightedEntry.Wrapper<Holder<StructureProcessorList>>> lists) {
    super(CODEC);
    this.lists = lists;
  }

  @Override
  protected List<StructureProcessor> select(LevelReader level, BlockPos position) {
    return lists.getRandom(random(level, position)).orElseThrow(() -> new IllegalStateException("weighted_list has no weight to pick from")).data().value().list();
  }

  @Override
  protected List<StructureProcessor> allProcessors() {
    return lists.unwrap().stream().flatMap(entry -> entry.data().value().list().stream()).toList();
  }
  *///?}
}
