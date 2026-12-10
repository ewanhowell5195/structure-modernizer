package com.ewanhowell.structuremodernizer.gradle;

import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import org.gradle.api.GradleException;

public final class DataLayers {
  private static final String REMOVED_SUFFIX = "-removed.txt";

  private DataLayers() {}

  private static List<String> versions(File root) {
    File[] entries = root.listFiles();
    if (entries == null) throw new GradleException("no generated data folder at " + root);
    Set<String> found = new HashSet<>();
    for (File entry : entries) {
      String name = entry.getName();
      if (name.chars().noneMatch(Character::isDigit)) continue;
      String version = entry.isDirectory() ? name : name.endsWith(REMOVED_SUFFIX) ? name.substring(0, name.length() - REMOVED_SUFFIX.length()) : null;
      if (version == null || !Versions.isRelease(version)) throw new GradleException("not a layer folder or removal list: " + entry);
      found.add(version);
    }
    List<String> versions = new ArrayList<>(found);
    versions.sort(Versions::compare);
    if (!versions.isEmpty() && removalFile(root, versions.getLast()).exists()) throw new GradleException("base layer " + versions.getLast() + " has a removal list");
    return versions;
  }

  public static Optional<String> base(File root) {
    List<String> versions = versions(root);
    return versions.isEmpty() ? Optional.empty() : Optional.of(versions.getLast());
  }

  public static List<String> layersFor(File root, String version) {
    return chain(root, version, true);
  }

  public static List<String> layersAbove(File root, String version) {
    return chain(root, version, false);
  }

  private static List<String> chain(File root, String version, boolean inclusive) {
    List<String> versions = versions(root);
    if (versions.isEmpty()) return List.of();
    String base = versions.getLast();
    if (Versions.compare(version, base) >= 0) return inclusive ? List.of(base) : List.of();
    List<String> chain = new ArrayList<>(List.of(base));
    for (String v : versions.reversed()) {
      int order = Versions.compare(v, version);
      if (!v.equals(base) && (order > 0 || inclusive && order == 0)) chain.add(v);
    }
    return chain;
  }

  public static File removalFile(File root, String version) {
    return new File(root, version + REMOVED_SUFFIX);
  }

  public static List<String> readRemovals(File root, String version) {
    File file = removalFile(root, version);
    if (!file.exists()) return List.of();
    try {
      return Files.readAllLines(file.toPath(), StandardCharsets.UTF_8).stream().map(String::trim).filter(line -> !line.isEmpty()).toList();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  public static Map<String, File> effective(File root, List<String> layers) {
    Map<String, File> files = new TreeMap<>();
    for (String version : layers) {
      Map<String, File> layer = files(new File(root, version));
      for (String removed : readRemovals(root, version)) {
        if (layer.containsKey(removed)) throw new GradleException("layer " + version + " both holds and removes " + removed);
        if (files.remove(removed) == null) throw new GradleException("layer " + version + " removes " + removed + ", which no newer layer holds");
      }
      files.putAll(layer);
    }
    return files;
  }

  public static Map<String, File> files(File dir) {
    Map<String, File> files = new TreeMap<>();
    if (!dir.isDirectory()) return files;
    Path base = dir.toPath();
    try (Stream<Path> walk = Files.walk(base)) {
      walk.filter(Files::isRegularFile).forEach(path -> {
        String relative = base.relativize(path).toString().replace(File.separatorChar, '/');
        if (!relative.startsWith(".cache/")) files.put(relative, path.toFile());
      });
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return files;
  }

  public static boolean sameData(String path, File a, File b) {
    try {
      if (Files.mismatch(a.toPath(), b.toPath()) == -1) return true;
      if (!path.endsWith(".nbt")) return false;
      Map<String, Object> x = readNbt(a);
      Map<String, Object> y = readNbt(b);
      x.remove("DataVersion");
      y.remove("DataVersion");
      return x.equals(y);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> readNbt(File file) throws IOException {
    try (InputStream in = new GZIPInputStream(Files.newInputStream(file.toPath()))) {
      DataInputStream data = new DataInputStream(in);
      if (data.readByte() != 10) throw new GradleException("NBT file without a root compound: " + file);
      data.readUTF();
      Map<String, Object> root = (Map<String, Object>) readTag(data, 10);
      if (data.read() != -1) throw new GradleException("trailing data after the NBT root in " + file);
      return root;
    }
  }

  private static Object readTag(DataInputStream data, int type) throws IOException {
    return switch (type) {
      case 1 -> data.readByte();
      case 2 -> data.readShort();
      case 3 -> data.readInt();
      case 4 -> data.readLong();
      case 5 -> data.readFloat();
      case 6 -> data.readDouble();
      case 7 -> readList(data, 1);
      case 8 -> data.readUTF();
      case 9 -> readList(data, data.readByte());
      case 10 -> {
        Map<String, Object> map = new HashMap<>();
        for (int child = data.readByte(); child != 0; child = data.readByte()) map.put(data.readUTF(), readTag(data, child));
        yield map;
      }
      case 11 -> readList(data, 3);
      case 12 -> readList(data, 4);
      default -> throw new GradleException("unknown NBT tag type " + type);
    };
  }

  private static List<Object> readList(DataInputStream data, int type) throws IOException {
    int length = data.readInt();
    List<Object> list = new ArrayList<>();
    for (int i = 0; i < length; i++) list.add(readTag(data, type));
    return list;
  }

  public static void deleteTree(File dir) {
    if (!dir.exists()) return;
    try (Stream<Path> walk = Files.walk(dir.toPath())) {
      for (Path path : walk.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  public static void deleteEmptyDirs(File dir) {
    if (!dir.exists()) return;
    try (Stream<Path> walk = Files.walk(dir.toPath())) {
      for (Path path : walk.filter(Files::isDirectory).sorted(Comparator.reverseOrder()).toList()) {
        try (Stream<Path> children = Files.list(path)) {
          if (children.findAny().isEmpty()) Files.delete(path);
        }
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  public static void copy(File from, File to) {
    try {
      Files.createDirectories(to.toPath().getParent());
      Files.copy(from.toPath(), to.toPath());
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
