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
    List<String> layers = DataLayers.layersUpTo(root, version);
    if (layers.isEmpty()) throw new GradleException("no generated data layer for " + version + " or older in " + root);
    Map<String, File> files = DataLayers.effective(root, layers);
    File output = getOutput().get().getAsFile();
    DataLayers.deleteTree(output);
    files.forEach((path, file) -> DataLayers.copy(file, new File(output, path)));
    getLogger().info("assembled {} files from layers {}", files.size(), layers);
  }
}
