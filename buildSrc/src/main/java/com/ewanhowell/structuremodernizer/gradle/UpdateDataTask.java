package com.ewanhowell.structuremodernizer.gradle;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

@UntrackedTask(because = "compares fresh datagen output with the committed layers")
public abstract class UpdateDataTask extends DefaultTask {
  @Internal
  public abstract DirectoryProperty getLayersRoot();

  @Internal
  public abstract DirectoryProperty getDatagenOutput();

  @Input
  public abstract Property<String> getMinecraftVersion();

  @Input
  public abstract Property<Boolean> getWrite();

  @TaskAction
  public void update() {
    File root = getLayersRoot().get().getAsFile();
    String version = getMinecraftVersion().get();
    Map<String, File> generated = DataLayers.files(getDatagenOutput().get().getAsFile());
    if (generated.isEmpty()) throw new GradleException("datagen wrote nothing to " + getDatagenOutput().get());
    Map<String, File> inherited = DataLayers.effective(root, DataLayers.layersBefore(root, version));

    Map<String, File> layer = new TreeMap<>();
    generated.forEach((path, file) -> {
      File old = inherited.get(path);
      if (old == null || !DataLayers.sameData(path, old, file)) layer.put(path, file);
    });
    List<String> removed = new ArrayList<>();
    for (String path : inherited.keySet()) if (!generated.containsKey(path)) removed.add(path);

    File layerDir = new File(root, version);
    File removalFile = DataLayers.removalFile(root, version);
    Map<String, File> current = DataLayers.files(layerDir);
    List<String> changes = changes(current, layer, removed, DataLayers.readRemovals(root, version));

    if (!getWrite().get()) {
      if (!changes.isEmpty()) throw new GradleException("datagen output differs from the " + version + " layer:\n" + String.join("\n", changes));
      getLogger().lifecycle("{} layer matches datagen: {} files, {} removed", version, layer.size(), removed.size());
      return;
    }

    try {
      for (Map.Entry<String, File> entry : current.entrySet()) if (!layer.containsKey(entry.getKey())) Files.delete(entry.getValue().toPath());
      for (Map.Entry<String, File> entry : layer.entrySet()) {
        File old = current.get(entry.getKey());
        if (old != null && DataLayers.sameData(entry.getKey(), old, entry.getValue())) continue;
        if (old != null) Files.delete(old.toPath());
        DataLayers.copy(entry.getValue(), new File(layerDir, entry.getKey()));
      }
      DataLayers.deleteEmptyDirs(layerDir);
      if (removed.isEmpty()) Files.deleteIfExists(removalFile.toPath());
      else Files.writeString(removalFile.toPath(), String.join("\n", removed) + "\n", StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    getLogger().lifecycle("{} layer: {} files, {} removed, {} changes", version, layer.size(), removed.size(), changes.size());
    for (String change : changes) getLogger().lifecycle(change);
  }

  private static List<String> changes(Map<String, File> current, Map<String, File> layer, List<String> removed, List<String> currentRemoved) {
    List<String> changes = new ArrayList<>();
    layer.forEach((path, file) -> {
      File old = current.get(path);
      if (old == null) changes.add("added " + path);
      else if (!DataLayers.sameData(path, old, file)) changes.add("changed " + path);
    });
    for (String path : current.keySet()) if (!layer.containsKey(path)) changes.add("dropped " + path);
    for (String path : removed) if (!currentRemoved.contains(path)) changes.add("now removed " + path);
    for (String path : currentRemoved) if (!removed.contains(path)) changes.add("no longer removed " + path);
    return changes;
  }
}
