package com.ewanhowell.structuremodernizer.world;

import com.mojang.serialization.MapCodec;
import java.util.List;
//? if <1.20
/*import net.minecraft.nbt.CompoundTag;*/
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.templatesystem.ProcessorRule;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class SeededRuleProcessor extends ModProcessor {
  public static final MapCodec<SeededRuleProcessor> CODEC = ProcessorRule.CODEC.listOf().fieldOf("rules").xmap(SeededRuleProcessor::new, p -> p.rules);

  private final List<ProcessorRule> rules;

  public SeededRuleProcessor(List<ProcessorRule> rules) {
    super(CODEC);
    this.rules = rules;
  }

  @Override
  protected StructureTemplate.StructureBlockInfo processBlock(Placement placement, StructureTemplate.StructureBlockInfo processedBlockInfo) {
    LevelReader level = placement.level();
    RandomSource random = random(level, processedBlockInfo.pos());
    for (ProcessorRule rule : rules) {
      //? if >=26.2 {
      boolean matches = rule.test(level, processedBlockInfo.state(), placement.templateRelativePos(), processedBlockInfo.pos(), placement.referencePos(), random);
      //?} else {
      /*boolean matches = rule.test(processedBlockInfo.state(), level.getBlockState(processedBlockInfo.pos()), placement.templateRelativePos(), processedBlockInfo.pos(), placement.referencePos(), random);
      *///?}
      //? if >=1.20 {
      if (matches) return new StructureTemplate.StructureBlockInfo(processedBlockInfo.pos(), rule.getOutputState(), rule.getOutputTag(random, processedBlockInfo.nbt()));
      //?} else
      /*if (matches) return new StructureTemplate.StructureBlockInfo(processedBlockInfo.pos(), rule.getOutputState(), outputTag(rule.getOutputTag(), processedBlockInfo.nbt()));*/
    }
    return processedBlockInfo;
  }

  //? if <1.20 {
  /*public static final String KEEP_NBT = "structure_modernizer:keep";
  public static final String APPEND_NBT = "structure_modernizer:append";

  public static CompoundTag outputTag(CompoundTag output, CompoundTag processed) {
    if (output == null) return null;
    if (output.contains(KEEP_NBT)) return processed;
    if (!output.contains(APPEND_NBT)) return output;
    CompoundTag append = output.getCompound(APPEND_NBT);
    return processed == null ? append.copy() : processed.merge(append);
  }
  *///?}
}
