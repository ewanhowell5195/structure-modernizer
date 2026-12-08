package com.ewanhowell.structuremodernizer.gradle;

import java.io.File;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

@UntrackedTask(because = "resets the harness server before every run")
public abstract class PrepareTestWorldTask extends DefaultTask {
  @Internal
  public abstract DirectoryProperty getRunDir();

  @Input
  public abstract Property<String> getSeed();

  @TaskAction
  public void prepare() {
    File runDir = getRunDir().get().getAsFile();
    DataLayers.deleteTree(new File(runDir, "world"));
    TestWorlds.write(new File(runDir, "eula.txt"), "eula=true\n");
    TestWorlds.write(new File(runDir, "server.properties"), "level-seed=" + getSeed().get() + "\nserver-port=0\nonline-mode=false\nmax-tick-time=-1\nenable-rcon=false\nsync-chunk-writes=false\n");
  }
}
