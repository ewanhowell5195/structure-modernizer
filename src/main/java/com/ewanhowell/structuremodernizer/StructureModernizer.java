package com.ewanhowell.structuremodernizer;

import com.ewanhowell.structuremodernizer.world.AvoidLiquidProcessor;
import com.ewanhowell.structuremodernizer.world.BelowSurfaceProcessor;
import com.ewanhowell.structuremodernizer.world.BoundedPoolElementPiece;
import com.ewanhowell.structuremodernizer.world.BranchPoolElement;
import com.ewanhowell.structuremodernizer.world.BranchingJigsawStructure;
import com.ewanhowell.structuremodernizer.world.BuryProcessor;
import com.ewanhowell.structuremodernizer.world.DepthFirstJigsawStructure;
import com.ewanhowell.structuremodernizer.world.FillColumnProcessor;
import com.ewanhowell.structuremodernizer.world.FirstBelowTerrainProcessor;
import com.ewanhowell.structuremodernizer.world.FloorMatchingProcessor;
import com.ewanhowell.structuremodernizer.world.GroundSpreadProcessor;
import com.ewanhowell.structuremodernizer.world.GrowAboveProcessor;
import com.ewanhowell.structuremodernizer.world.LegacyTemplatePiece;
import com.ewanhowell.structuremodernizer.world.LimitedJigsawStructure;
import com.ewanhowell.structuremodernizer.world.LimitedPoolElement;
import com.ewanhowell.structuremodernizer.world.ModFeatures;
import com.ewanhowell.structuremodernizer.world.ModernJigsawStructure;
import com.ewanhowell.structuremodernizer.world.PostProcessProcessor;
import com.ewanhowell.structuremodernizer.world.RandomAttemptsProcessor;
import com.ewanhowell.structuremodernizer.world.RandomMarkerBlockProcessor;
import com.ewanhowell.structuremodernizer.world.RequireCeilingProcessor;
import com.ewanhowell.structuremodernizer.world.RequireProcessor;
import com.ewanhowell.structuremodernizer.world.RoomGridPiece;
import com.ewanhowell.structuremodernizer.world.RoomGridStructure;
import com.ewanhowell.structuremodernizer.world.SeededRuleProcessor;
import com.ewanhowell.structuremodernizer.world.SettledTemplateStructure;
import com.ewanhowell.structuremodernizer.world.SpawnEntityProcessor;
import com.ewanhowell.structuremodernizer.world.SupportColumnProcessor;
import com.ewanhowell.structuremodernizer.world.TemperatureProcessor;
import com.ewanhowell.structuremodernizer.world.UpdateShapesProcessor;
import com.ewanhowell.structuremodernizer.world.VinesProcessor;
import com.ewanhowell.structuremodernizer.world.WeightedListProcessor;
import com.ewanhowell.structuremodernizer.world.WholeTemplatePiece;
import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;

public final class StructureModernizer {
  public static final String MOD_ID = "structure_modernizer";

  public static final Supplier<StructureType<BranchingJigsawStructure>> BRANCHING_JIGSAW = Registrar.register(BuiltInRegistries.STRUCTURE_TYPE, "branching_jigsaw", () -> () -> BranchingJigsawStructure.CODEC);
  public static final Supplier<StructureType<DepthFirstJigsawStructure>> DEPTH_FIRST_JIGSAW = Registrar.register(BuiltInRegistries.STRUCTURE_TYPE, "depth_first_jigsaw", () -> () -> DepthFirstJigsawStructure.CODEC);
  public static final Supplier<StructureType<LimitedJigsawStructure>> LIMITED_JIGSAW = Registrar.register(BuiltInRegistries.STRUCTURE_TYPE, "limited_jigsaw", () -> () -> LimitedJigsawStructure.CODEC);
  public static final Supplier<StructureType<ModernJigsawStructure>> JIGSAW = Registrar.register(BuiltInRegistries.STRUCTURE_TYPE, "jigsaw", () -> () -> ModernJigsawStructure.CODEC);
  public static final Supplier<StructureType<RoomGridStructure>> ROOM_GRID = Registrar.register(BuiltInRegistries.STRUCTURE_TYPE, "room_grid", () -> () -> RoomGridStructure.CODEC);
  public static final Supplier<StructureType<SettledTemplateStructure>> SETTLED_TEMPLATE = Registrar.register(BuiltInRegistries.STRUCTURE_TYPE, "settled_template", () -> () -> SettledTemplateStructure.CODEC);

  public static final Supplier<StructurePoolElementType<BranchPoolElement>> BRANCH_POOL_ELEMENT = Registrar.register(BuiltInRegistries.STRUCTURE_POOL_ELEMENT, "branch_pool_element", () -> () -> BranchPoolElement.CODEC);
  public static final Supplier<StructurePoolElementType<LimitedPoolElement>> LIMITED_POOL_ELEMENT = Registrar.register(BuiltInRegistries.STRUCTURE_POOL_ELEMENT, "limited_pool_element", () -> () -> LimitedPoolElement.CODEC);

  public static final Supplier<StructurePieceType> BOUNDED_POOL_ELEMENT_PIECE = Registrar.register(BuiltInRegistries.STRUCTURE_PIECE, "bounded_pool_element", () -> BoundedPoolElementPiece::new);
  public static final Supplier<StructurePieceType> LEGACY_TEMPLATE_PIECE = Registrar.register(BuiltInRegistries.STRUCTURE_PIECE, "legacy_template", () -> LegacyTemplatePiece::new);
  public static final Supplier<StructurePieceType> ROOM_GRID_PIECE = Registrar.register(BuiltInRegistries.STRUCTURE_PIECE, "room_grid", () -> RoomGridPiece::new);
  public static final Supplier<StructurePieceType> WHOLE_TEMPLATE_PIECE = Registrar.register(BuiltInRegistries.STRUCTURE_PIECE, "whole_template", () -> WholeTemplatePiece::new);

  static {
    processor("avoid_liquid", AvoidLiquidProcessor.CODEC);
    processor("below_surface", BelowSurfaceProcessor.CODEC);
    processor("bury", BuryProcessor.CODEC);
    processor("fill_column", FillColumnProcessor.CODEC);
    processor("first_below_terrain", FirstBelowTerrainProcessor.CODEC);
    processor("floor_matching", FloorMatchingProcessor.CODEC);
    processor("ground_spread", GroundSpreadProcessor.CODEC);
    processor("grow_above", GrowAboveProcessor.CODEC);
    processor("post_process", PostProcessProcessor.CODEC);
    processor("random_attempts", RandomAttemptsProcessor.CODEC);
    processor("random_marker_block", RandomMarkerBlockProcessor.CODEC);
    processor("require", RequireProcessor.CODEC);
    processor("require_ceiling", RequireCeilingProcessor.CODEC);
    processor("seeded_rule", SeededRuleProcessor.CODEC);
    processor("spawn_entity", SpawnEntityProcessor.CODEC);
    processor("support_column", SupportColumnProcessor.CODEC);
    processor("temperature", TemperatureProcessor.CODEC);
    processor("vines", VinesProcessor.CODEC);
    processor("update_shapes", UpdateShapesProcessor.CODEC);
    processor("weighted_list", WeightedListProcessor.CODEC);
    ModFeatures.init();
  }

  private StructureModernizer() {}

  public static void init() {}

  public static Identifier id(String path) {
    return Identifier.fromNamespaceAndPath(MOD_ID, path);
  }

  public static <P extends StructureProcessor> void processor(String name, MapCodec<P> codec) {
    //? if >=26.2 {
    Registrar.register(BuiltInRegistries.STRUCTURE_PROCESSOR, name, () -> codec);
    //?} else {
    /*Registrar.register(BuiltInRegistries.STRUCTURE_PROCESSOR, name, () -> (net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType<P>) () -> codec);
    *///?}
  }
}
