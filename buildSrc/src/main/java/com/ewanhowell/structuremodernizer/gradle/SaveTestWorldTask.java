package com.ewanhowell.structuremodernizer.gradle;

import java.io.File;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

@UntrackedTask(because = "moves the world the harness server just generated")
public abstract class SaveTestWorldTask extends DefaultTask {
  @Internal
  public abstract Property<File> getWorld();

  @Internal
  public abstract Property<File> getTarget();

  @TaskAction
  public void save() {
    File world = getWorld().get();
    File target = getTarget().get();
    if (!new File(world, TestWorlds.AREAS).isFile()) throw new GradleException("harness did not finish, no " + TestWorlds.AREAS + " in " + world);
    DataLayers.deleteTree(target);
    target.getAbsoluteFile().getParentFile().mkdirs();
    if (!world.renameTo(target)) throw new GradleException("could not move " + world + " to " + target);
    getLogger().lifecycle("test world written to {}", target);
  }
}
