package com.ewanhowell.structuremodernizer;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
//? if >=1.19.3
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
//? if >=1.20.5
import net.minecraft.server.packs.repository.KnownPack;
import net.minecraft.world.level.levelgen.feature.EndGatewayFeature;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.MonsterRoomFeature;
import net.minecraft.world.level.levelgen.structure.ScatteredFeaturePiece;
import net.minecraft.world.level.levelgen.structure.SinglePieceStructure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.BuriedTreasurePieces;
import net.minecraft.world.level.levelgen.structure.structures.BuriedTreasureStructure;
import net.minecraft.world.level.levelgen.structure.structures.DesertPyramidPiece;
import net.minecraft.world.level.levelgen.structure.structures.DesertPyramidStructure;
import net.minecraft.world.level.levelgen.structure.structures.EndCityPieces;
import net.minecraft.world.level.levelgen.structure.structures.EndCityStructure;
import net.minecraft.world.level.levelgen.structure.structures.IglooPieces;
import net.minecraft.world.level.levelgen.structure.structures.IglooStructure;
import net.minecraft.world.level.levelgen.structure.structures.JungleTemplePiece;
import net.minecraft.world.level.levelgen.structure.structures.JungleTempleStructure;
import net.minecraft.world.level.levelgen.structure.structures.MineshaftPieces;
import net.minecraft.world.level.levelgen.structure.structures.MineshaftStructure;
import net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces;
import net.minecraft.world.level.levelgen.structure.structures.NetherFortressStructure;
import net.minecraft.world.level.levelgen.structure.structures.NetherFossilPieces;
import net.minecraft.world.level.levelgen.structure.structures.NetherFossilStructure;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentStructure;
import net.minecraft.world.level.levelgen.structure.structures.OceanRuinPieces;
import net.minecraft.world.level.levelgen.structure.structures.OceanRuinStructure;
import net.minecraft.world.level.levelgen.structure.structures.RuinedPortalPiece;
import net.minecraft.world.level.levelgen.structure.structures.RuinedPortalStructure;
import net.minecraft.world.level.levelgen.structure.structures.ShipwreckPieces;
import net.minecraft.world.level.levelgen.structure.structures.ShipwreckStructure;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdStructure;
import net.minecraft.world.level.levelgen.structure.structures.SwampHutPiece;
import net.minecraft.world.level.levelgen.structure.structures.SwampHutStructure;
import net.minecraft.world.level.levelgen.structure.structures.WoodlandMansionPieces;
import net.minecraft.world.level.levelgen.structure.structures.WoodlandMansionStructure;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.mixin.refmap.IReferenceMapper;

public final class Fallbacks {
  private static final Logger LOGGER = LogUtils.getLogger();
  private static final String MIXIN_MOD_ID = "fabric-modId";
  private static final String FEATURE_FOLDER = "worldgen/feature/";
  //? if >=1.19.3
  private static final FileToIdConverter TEMPLATES = new FileToIdConverter("structure", ".nbt");
  private static final Identifier UNUSED_TEMPLATE = Identifier.withDefaultNamespace("end_city/tower_floor");
  private static final List<Group> GROUPS = List.of(
    structure(List.of("swamp_hut"), null, SwampHutStructure.class, SwampHutPiece.class, ScatteredFeaturePiece.class),
    structure(List.of("desert_pyramid"), null, DesertPyramidStructure.class, DesertPyramidPiece.class, SinglePieceStructure.class, ScatteredFeaturePiece.class),
    structure(List.of("jungle_pyramid"), null, JungleTempleStructure.class, JungleTemplePiece.class, SinglePieceStructure.class, ScatteredFeaturePiece.class),
    structure(List.of("buried_treasure"), null, BuriedTreasureStructure.class, BuriedTreasurePieces.class),
    structure(List.of("igloo"), "igloo", IglooStructure.class, IglooPieces.class, TemplateStructurePiece.class),
    structure(List.of("shipwreck", "shipwreck_beached"), "shipwreck", ShipwreckStructure.class, ShipwreckPieces.class, TemplateStructurePiece.class),
    structure(List.of("ocean_ruin_cold", "ocean_ruin_warm"), "underwater_ruin", OceanRuinStructure.class, OceanRuinPieces.class, TemplateStructurePiece.class),
    structure(List.of("ruined_portal", "ruined_portal_desert", "ruined_portal_jungle", "ruined_portal_mountain", "ruined_portal_nether", "ruined_portal_ocean", "ruined_portal_swamp"), "ruined_portal", RuinedPortalStructure.class, RuinedPortalPiece.class, TemplateStructurePiece.class),
    structure(List.of("nether_fossil"), "nether_fossils", NetherFossilStructure.class, NetherFossilPieces.class, TemplateStructurePiece.class),
    structure(List.of("end_city"), "end_city", EndCityStructure.class, EndCityPieces.class, TemplateStructurePiece.class),
    structure(List.of("mineshaft", "mineshaft_mesa"), null, MineshaftStructure.class, MineshaftPieces.class),
    structure(List.of("fortress"), null, NetherFortressStructure.class, NetherFortressPieces.class),
    structure(List.of("stronghold"), null, StrongholdStructure.class, StrongholdPieces.class),
    structure(List.of("monument"), null, OceanMonumentStructure.class, OceanMonumentPieces.class),
    structure(List.of("mansion"), "woodland_mansion", WoodlandMansionStructure.class, WoodlandMansionPieces.class, TemplateStructurePiece.class),
    feature(List.of("monster_room"), List.of(FEATURE_FOLDER), MonsterRoomFeature.class),
    feature(List.of("end_gateway_return", "end_gateway_delayed"), List.of(FEATURE_FOLDER), EndGatewayFeature.class),
    //? if >=26.3 {
    feature(List.of("end_spike"), List.of(FEATURE_FOLDER), net.minecraft.world.level.levelgen.feature.EndSpikeFeature.class),
    feature(List.of("end_podium_active", "end_podium_inactive"), List.of(FEATURE_FOLDER), EndPodiumFeature.class)
    //?} else {
    /*feature(List.of("end_spike"), List.of(FEATURE_FOLDER), net.minecraft.world.level.levelgen.feature.EndSpikeFeature.class),
    feature(List.of(StructureModernizer.MOD_ID + ":end_podium_active", StructureModernizer.MOD_ID + ":end_podium_inactive"), List.of(FEATURE_FOLDER), EndPodiumFeature.class),
    feature(List.of("desert_well"), List.of(FEATURE_FOLDER, "worldgen/placed_feature/"), net.minecraft.world.level.levelgen.feature.DesertWellFeature.class)
    *///?}
  );
  private static final Set<Class<?>> SHARED = GROUPS.stream().flatMap(group -> group.classes().stream()).filter(type -> GROUPS.stream().filter(group -> group.classes().contains(type)).count() > 1).collect(Collectors.toSet());

  private static Map<Group, Set<String>> mixinOwners;
  private static Set<Identifier> ownReferences;
  private static boolean lithostitchedLoaded;
  private static List<String> logged = List.of();

  private Fallbacks() {}

  public static synchronized Set<Identifier> hiddenFiles(List<PackResources> packs, PackResources own) {
    if (packs.stream().filter(Fallbacks::isOwnPack).count() != 1) throw new IllegalStateException("expected one " + StructureModernizer.MOD_ID + " pack in " + packs.stream().map(Packs::id).toList());
    checkOwnFiles(own);
    List<PackResources> vanilla = packs.stream().filter(Fallbacks::isVanilla).toList();
    if (vanilla.isEmpty()) throw new IllegalStateException("no vanilla pack in " + packs.stream().map(Packs::id).toList());
    Set<Identifier> references = ownReferences(own);
    Map<Group, Set<String>> mixins = mixinOwners();
    Map<String, Set<String>> lithostitched = lithostitchedLoaded ? OtherMods.lithostitchedLists(packs.stream().filter(pack -> pack != own && !isVanilla(pack)).toList()) : Map.of();
    Set<Identifier> hidden = new HashSet<>();
    List<String> lines = new ArrayList<>();
    for (Group group : GROUPS) {
      Set<String> causes = new TreeSet<>();
      Set<Identifier> customised = new HashSet<>();
      for (Identifier file : group.watchedFiles(vanilla, references)) {
        //? if >=1.19.3 {
        if (file.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) && vanilla.stream().noneMatch(pack -> Packs.has(pack, PackType.SERVER_DATA, file))) throw new IllegalStateException("vanilla has no " + file + " to watch for " + group.name());
        //?} else
        /*if (file.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) && !file.getPath().startsWith("worldgen/") && vanilla.stream().noneMatch(pack -> Packs.has(pack, PackType.SERVER_DATA, file))) throw new IllegalStateException("vanilla has no " + file + " to watch for " + group.name());*/
        for (PackResources pack : packs) {
          if (pack == own || isVanilla(pack) || !Packs.has(pack, PackType.SERVER_DATA, file)) continue;
          if (group.files().contains(file) && usesOwnType(pack, file)) customised.add(file);
          else causes.add("pack " + Packs.id(pack));
        }
      }
      causes.addAll(mixins.getOrDefault(group, Set.of()));
      causes.addAll(OtherMods.lithostitchedCauses(group.ids().get(0), lithostitched));
      if (causes.isEmpty()) {
        hidden.addAll(customised);
        continue;
      }
      hidden.addAll(group.files());
      lines.add(group.name() + " falls back to vanilla because of " + String.join(", ", causes));
    }
    if (!lines.equals(logged)) lines.forEach(LOGGER::info);
    logged = lines;
    return hidden;
  }

  private static boolean usesOwnType(PackResources pack, Identifier file) {
    try (InputStream in = Packs.open(pack, PackType.SERVER_DATA, file); Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
      JsonElement json = JsonParser.parseReader(reader);
      if (!json.isJsonObject() || !json.getAsJsonObject().has("type")) return false;
      Identifier type = Identifier.tryParse(json.getAsJsonObject().get("type").getAsString());
      return type != null && type.getNamespace().equals(StructureModernizer.MOD_ID);
    } catch (IOException e) {
      throw new UncheckedIOException("could not read " + file + " from " + Packs.id(pack), e);
    }
  }

  public static boolean isOwnPack(PackResources pack) {
    return StructureModernizer.MOD_ID.equals(Platform.modId(pack));
  }

  private static boolean isVanilla(PackResources pack) {
    //? if >=1.20.5 {
    return pack.knownPackInfo().map(KnownPack::isVanilla).orElse(false);
    //?} else if >=1.19.3 {
    /*return pack instanceof net.minecraft.server.packs.VanillaPackResources || pack.isBuiltin() && Set.of("bundle", "trade_rebalance", "update_1_21").contains(Packs.id(pack));
    *///?} else
    /*return pack instanceof net.minecraft.server.packs.VanillaPackResources;*/
  }

  private static void checkOwnFiles(PackResources own) {
    Set<Identifier> files = new HashSet<>();
    for (String folder : List.of("worldgen", "structure")) Packs.list(own, PackType.SERVER_DATA, Identifier.DEFAULT_NAMESPACE, folder, (id, supplier) -> files.add(id));
    Set<Identifier> grouped = GROUPS.stream().flatMap(group -> group.files().stream()).filter(file -> file.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)).collect(Collectors.toSet());
    if (!files.equals(grouped)) throw new IllegalStateException(StructureModernizer.MOD_ID + " overrides " + new TreeSet<>(files) + " but its fallback groups cover " + new TreeSet<>(grouped));
  }

  private static Set<Identifier> ownReferences(PackResources own) {
    if (ownReferences != null) return ownReferences;
    Set<Identifier> references = new HashSet<>();
    for (String namespace : own.getNamespaces(PackType.SERVER_DATA)) {
      Packs.list(own, PackType.SERVER_DATA, namespace, "worldgen", (id, supplier) -> {
        if (!id.getPath().endsWith(".json")) return;
        try (InputStream in = supplier.get(); Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
          collectReferences(JsonParser.parseReader(reader), references);
        } catch (IOException e) {
          throw new UncheckedIOException("could not read " + id + " from " + Packs.id(own), e);
        }
      });
    }
    ownReferences = references;
    return references;
  }

  private static void collectReferences(JsonElement element, Set<Identifier> references) {
    if (element.isJsonObject()) element.getAsJsonObject().entrySet().forEach(entry -> collectReferences(entry.getValue(), references));
    else if (element.isJsonArray()) element.getAsJsonArray().forEach(child -> collectReferences(child, references));
    else if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
      Identifier id = Identifier.tryParse(element.getAsString());
      if (id != null) references.add(id);
    }
  }

  private static Map<Group, Set<String>> mixinOwners() {
    if (mixinOwners != null) return mixinOwners;
    String ownPackage = StructureModernizer.class.getPackageName() + ".mixin.";
    Map<Group, Set<String>> owners = new LinkedHashMap<>();
    Map<String, Group> constants = constants();
    List<IMixinConfig> configs = mixinConfigs();
    lithostitchedLoaded = OtherMods.lithostitchedLoaded(configs.stream().map(IMixinConfig::getMixinPackage).toList());
    for (IMixinConfig config : configs) {
      if (ownPackage.equals(config.getMixinPackage()) || OtherMods.ignoresMixins(config.getMixinPackage())) continue;
      String owner = config.hasDecoration(MIXIN_MOD_ID) ? "mod " + config.getDecoration(MIXIN_MOD_ID) : "mixin config " + config.getName();
      for (String target : config.getTargets()) for (Group group : GROUPS) if (group.targets(target) && affects(config, target, group)) addOwner(owners, group, owner);
      for (Object mixin : (List<?>) field(config, "mixins")) for (MethodNode method : ((IMixinInfo) mixin).getClassNode(0).methods) for (AbstractInsnNode instruction : method.instructions) if (instruction instanceof FieldInsnNode read && read.getOpcode() == Opcodes.GETSTATIC && constants.containsKey(read.owner + "." + read.name)) addOwner(owners, constants.get(read.owner + "." + read.name), owner);
    }
    for (Group group : GROUPS) for (Class<?> type : group.classes()) for (String owner : Platform.transformerOwners(type.getName())) addOwner(owners, group, owner);
    mixinOwners = owners;
    return owners;
  }

  private static void addOwner(Map<Group, Set<String>> owners, Group group, String owner) {
    owners.computeIfAbsent(group, key -> new TreeSet<>()).add(owner);
  }

  private static Map<String, Group> constants() {
    Map<String, Group> constants = new HashMap<>();
    for (Field field : StructureType.class.getFields()) {
      if (!Modifier.isStatic(field.getModifiers()) || field.getType() != StructureType.class) continue;
      if (!(field.getGenericType() instanceof ParameterizedType type)) throw new IllegalStateException("StructureType." + field.getName() + " has no structure type argument");
      for (Group group : GROUPS) if (group.classes().contains(type.getActualTypeArguments()[0])) constants.put(Type.getInternalName(StructureType.class) + "." + field.getName(), group);
    }
    for (Field field : Feature.class.getFields()) {
      if (!Modifier.isStatic(field.getModifiers()) || !Feature.class.isAssignableFrom(field.getType())) continue;
      Object feature = staticValue(field);
      for (Group group : GROUPS) if (group.classes().contains(feature.getClass())) constants.put(Type.getInternalName(Feature.class) + "." + field.getName(), group);
    }
    return constants;
  }

  private static Object staticValue(Field field) {
    try {
      return field.get(null);
    } catch (IllegalAccessException e) {
      throw new IllegalStateException("cannot read " + field, e);
    }
  }

  private static boolean affects(IMixinConfig config, String target, Group group) {
    Class<?> shared = SHARED.stream().filter(type -> type.getName().equals(target)).findFirst().orElse(null);
    if (shared == null) return true;
    Set<String> reached = SharedClasses.reached(shared, group.classes().stream().filter(type -> !SHARED.contains(type)).toList());
    IReferenceMapper references = (IReferenceMapper) field(config, "refMapper");
    for (Object mixin : (List<?>) field(config, "mixins")) {
      IMixinInfo info = (IMixinInfo) mixin;
      if (info.getTargetClasses().stream().anyMatch(name -> name.replace('/', '.').equals(target)) && SharedClasses.affects(info, references, shared, reached)) return true;
    }
    return false;
  }

  private static List<IMixinConfig> mixinConfigs() {
    if (Mixins.getUnvisitedCount() > 0) throw new IllegalStateException(Mixins.getUnvisitedCount() + " mixin configs have not been selected yet");
    Object transformer = MixinEnvironment.getCurrentEnvironment().getActiveTransformer();
    if (transformer == null) throw new IllegalStateException("no active mixin transformer");
    List<?> configs = (List<?>) field(field(transformer, "processor"), "configs");
    if (configs.isEmpty()) throw new IllegalStateException("the mixin processor has no configs");
    return configs.stream().map(IMixinConfig.class::cast).toList();
  }

  static Object field(Object owner, String name) {
    try {
      Field field = owner.getClass().getDeclaredField(name);
      field.setAccessible(true);
      return field.get(owner);
    } catch (ReflectiveOperationException | RuntimeException e) {
      throw new IllegalStateException("cannot read " + name + " from " + owner.getClass().getName(), e);
    }
  }

  private static Group structure(List<String> names, String templates, Class<?>... classes) {
    return new Group(names.stream().map(Identifier::withDefaultNamespace).toList(), names.stream().map(name -> Identifier.withDefaultNamespace("worldgen/structure/" + name + ".json")).toList(), templates, List.of(classes));
  }

  private static Group feature(List<String> names, List<String> folders, Class<?>... classes) {
    List<Identifier> ids = names.stream().map(Identifier::parse).toList();
    return new Group(ids, ids.stream().flatMap(id -> folders.stream().map(folder -> Identifier.fromNamespaceAndPath(id.getNamespace(), folder + id.getPath() + ".json"))).toList(), null, List.of(classes));
  }

  private record Group(List<Identifier> ids, List<Identifier> files, String templates, List<Class<?>> classes) {
    String name() {
      return ids.stream().map(Identifier::toString).collect(Collectors.joining(", "));
    }

    Set<Identifier> watchedFiles(List<PackResources> vanilla, Set<Identifier> ownReferences) {
      Set<Identifier> watched = new HashSet<>(files);
      if (templates != null) for (PackResources pack : vanilla) Packs.list(pack, PackType.SERVER_DATA, Identifier.DEFAULT_NAMESPACE, "structure/" + templates, (file, supplier) -> {
        //? if >=1.19.3 {
        Identifier template = TEMPLATES.fileToId(file);
        //?} else
        /*Identifier template = Identifier.fromNamespaceAndPath(file.getNamespace(), file.getPath().substring(file.getPath().indexOf('/') + 1, file.getPath().length() - ".nbt".length()));*/
        if (!template.equals(UNUSED_TEMPLATE) && !ownReferences.contains(template)) watched.add(file);
      });
      return watched;
    }

    boolean targets(String className) {
      return classes.stream().anyMatch(type -> className.equals(type.getName()) || className.startsWith(type.getName() + "$"));
    }
  }
}
