package com.ewanhowell.structuremodernizer.gradle;

import java.io.File;
import java.util.List;
import java.util.Map;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

public abstract class AssembleDataTask extends DefaultTask {
  @InputDirectory
  @PathSensitive(PathSensitivity.RELATIVE)
  public abstract DirectoryProperty getLayersRoot();

  @Input
  public abstract Property<String> getMinecraftVersion();

  @OutputDirectory
  public abstract DirectoryProperty getOutput();

  @TaskAction
  public void assemble() {
    File root = getLayersRoot().get().getAsFile();
    String version = getMinecraftVersion().get();
    List<String> layers = DataLayers.layersFor(root, version);
    if (layers.isEmpty()) throw new GradleException("no generated data layers in " + root);
    Map<String, File> files = DataLayers.effective(root, layers);
    File output = getOutput().get().getAsFile();
    DataLayers.deleteTree(output);
    boolean plural = Versions.compare(version, "1.21") < 0;
    files.forEach((path, file) -> DataLayers.copy(file, new File(output, plural ? pluralFolders(path) : path)));
    getLogger().info("assembled {} files from layers {}", files.size(), layers);
  }

  private static final List<String> SINGULAR_FOLDERS = List.of("structure", "advancement", "recipe", "loot_table", "predicate", "item_modifier", "function", "tags/function", "tags/item", "tags/block", "tags/entity_type", "tags/fluid", "tags/game_event");

  private static String pluralFolders(String path) {
    String[] parts = path.split("/", 3);
    if (parts.length < 3 || !parts[0].equals("data")) return path;
    for (String folder : SINGULAR_FOLDERS) {
      if (parts[2].startsWith(folder + "/")) return "data/" + parts[1] + "/" + folder + "s/" + parts[2].substring(folder.length() + 1);
    }
    return path;
  }
}
