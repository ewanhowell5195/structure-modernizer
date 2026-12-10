package com.ewanhowell.structuremodernizer.world;

import com.ewanhowell.structuremodernizer.Compat;
import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
//? if <1.21.2 {
/*import net.minecraft.world.level.EmptyBlockGetter;
*///?}

public class RequireProcessor extends ModProcessor {
  public static final MapCodec<RequireProcessor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
    RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("blocks").forGetter(p -> p.blocks),
    Test.CODEC.fieldOf("test").forGetter(p -> p.test),
    BlockState.CODEC.optionalFieldOf("state").forGetter(p -> p.state),
    BlockState.CODEC.optionalFieldOf("otherwise").forGetter(p -> p.otherwise)
  ).apply(i, RequireProcessor::new));

  private final HolderSet<Block> blocks;
  private final Test test;
  private final Optional<BlockState> state;
  private final Optional<BlockState> otherwise;

  public RequireProcessor(HolderSet<Block> blocks, Test test, Optional<BlockState> state, Optional<BlockState> otherwise) {
    super(CODEC);
    this.blocks = blocks;
    this.test = test;
    this.state = state;
    this.otherwise = otherwise;
  }

  public enum TestType implements StringRepresentable {
    BLOCK(BlockTest.CODEC),
    STURDY_NEIGHBORS(SturdyNeighbors.CODEC),
    FACE_STURDY(FaceSturdy.CODEC),
    ATTACHED(Attached.CODEC),
    ALWAYS(Always.CODEC),
    NOT(Not.CODEC);

    public static final Codec<TestType> CODEC = StringRepresentable.fromEnum(TestType::values);

    private final MapCodec<? extends Test> codec;

    TestType(MapCodec<? extends Test> codec) {
      this.codec = codec;
    }

    @Override
    public String getSerializedName() {
      return name().toLowerCase(Locale.ROOT);
    }
  }

  public sealed interface Test permits BlockTest, SturdyNeighbors, FaceSturdy, Attached, Always, Not {
    Codec<Test> CODEC = TestType.CODEC.dispatch(Test::type, type -> type.codec);

    TestType type();

    boolean test(Context context, BlockPos pos);
  }

  public record BlockTest(Side side, BlockPredicate predicate, boolean includePiece) implements Test {
    public static final MapCodec<BlockTest> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
      Side.CODEC.fieldOf("side").forGetter(BlockTest::side),
      BlockPredicate.CODEC.fieldOf("predicate").forGetter(BlockTest::predicate),
      Codec.BOOL.optionalFieldOf("include_piece", false).forGetter(BlockTest::includePiece)
    ).apply(i, BlockTest::new));

    @Override
    public TestType type() {
      return TestType.BLOCK;
    }

    @Override
    public boolean test(Context context, BlockPos pos) {
      BlockPos tested = switch (side) {
        case SELF -> pos;
        case BELOW -> pos.below();
      };
      BlockState required = includePiece ? context.piece().get().get(tested) : null;
      if (required == null) required = context.level().getBlockState(tested);
      return predicate.predicate.test(required);
    }
  }

  public record SturdyNeighbors(int min) implements Test {
    public static final MapCodec<SturdyNeighbors> CODEC = Codec.intRange(0, 6).fieldOf("min").xmap(SturdyNeighbors::new, SturdyNeighbors::min);

    @Override
    public TestType type() {
      return TestType.STURDY_NEIGHBORS;
    }

    @Override
    public boolean test(Context context, BlockPos pos) {
      BoundingBox chunkBB = context.chunkBB();
      int sturdy = 0;
      for (Direction direction : Direction.values()) {
        BlockPos neighbor = pos.relative(direction);
        BlockState state = context.piece().get().get(neighbor);
        if (state == null && (chunkBB == null || chunkBB.isInside(neighbor))) state = context.level().getBlockState(neighbor);
        if (state != null && !state.is(context.blocks()) && state.isFaceSturdy(context.level(), neighbor, direction.getOpposite())) sturdy++;
      }
      return sturdy >= min;
    }
  }

  public record FaceSturdy(Direction face) implements Test {
    public static final MapCodec<FaceSturdy> CODEC = Direction.CODEC.fieldOf("face").xmap(FaceSturdy::new, FaceSturdy::face);

    @Override
    public TestType type() {
      return TestType.FACE_STURDY;
    }

    @Override
    public boolean test(Context context, BlockPos pos) {
      return context.level().getBlockState(pos).isFaceSturdy(context.level(), pos, face);
    }
  }

  public record Attached(HolderSet<Block> blocks) implements Test {
    public static final MapCodec<Attached> CODEC = RegistryCodecs.holderSet(Registries.BLOCK).fieldOf("blocks").xmap(Attached::new, Attached::blocks);

    @Override
    public TestType type() {
      return TestType.ATTACHED;
    }

    @Override
    public boolean test(Context context, BlockPos pos) {
      BlockState state = context.piece().get().get(pos);
      Direction facing = state.getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).or(() -> state.getOptionalValue(BlockStateProperties.FACING)).orElseThrow(() -> new IllegalStateException("attached test block " + state + " at " + pos + " has no facing"));
      BlockPos tested = pos.relative(context.settings().getRotation().rotate(context.settings().getMirror().mirror(facing)).getOpposite());
      BlockState attached = context.piece().get().get(tested);
      if (attached == null) attached = context.level().getBlockState(tested);
      return attached.is(blocks);
    }
  }

  public record Always() implements Test {
    public static final MapCodec<Always> CODEC = MapCodec.unit(new Always());

    @Override
    public TestType type() {
      return TestType.ALWAYS;
    }

    @Override
    public boolean test(Context context, BlockPos pos) {
      return true;
    }
  }

  public record Not(Test test) implements Test {
    public static final MapCodec<Not> CODEC = Compat.lazy(() -> Test.CODEC).fieldOf("test").xmap(Not::new, Not::test);

    @Override
    public TestType type() {
      return TestType.NOT;
    }

    @Override
    public boolean test(Context context, BlockPos pos) {
      return !test.test(context, pos);
    }
  }

  public enum Side implements StringRepresentable {
    SELF,
    BELOW;

    public static final Codec<Side> CODEC = StringRepresentable.fromEnum(Side::values);

    @Override
    public String getSerializedName() {
      return name().toLowerCase(Locale.ROOT);
    }
  }

  public enum BlockPredicate implements StringRepresentable {
    SOLID(state -> state.isSolid()),
    //? if >=1.21.2 {
    SOLID_RENDER(BlockState::isSolidRender),
    //?} else {
    /*SOLID_RENDER(state -> state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)),
    *///?}
    NOT_AIR(state -> !state.isAir());

    public static final Codec<BlockPredicate> CODEC = StringRepresentable.fromEnum(BlockPredicate::values);
    private final Predicate<BlockState> predicate;

    BlockPredicate(Predicate<BlockState> predicate) {
      this.predicate = predicate;
    }

    @Override
    public String getSerializedName() {
      return name().toLowerCase(Locale.ROOT);
    }
  }

  public record Context(ServerLevelAccessor level, StructurePlaceSettings settings, BoundingBox chunkBB, HolderSet<Block> blocks, Supplier<Map<BlockPos, BlockState>> piece) {}

  @Override
  public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos position, BlockPos referencePos, List<StructureTemplate.StructureBlockInfo> originalBlockInfoList, List<StructureTemplate.StructureBlockInfo> processedBlockInfoList, StructurePlaceSettings settings) {
    Context context = new Context(level, settings, settings.getBoundingBox(), blocks, Suppliers.memoize(() -> processedBlockInfoList.stream().collect(Collectors.toMap(StructureTemplate.StructureBlockInfo::pos, StructureTemplate.StructureBlockInfo::state, (first, second) -> second))));
    return replaceMatching(processedBlockInfoList, blocks, (info, out) -> {
      if (test.test(context, info.pos())) out.add(state.isPresent() ? new StructureTemplate.StructureBlockInfo(info.pos(), state.get(), null) : info);
      else if (otherwise.isPresent()) out.add(new StructureTemplate.StructureBlockInfo(info.pos(), otherwise.get(), null));
    });
  }
}
