package com.ewanhowell.structuremodernizer.gradle;

import java.io.File;
import java.util.List;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

@UntrackedTask(because = "compares freshly generated worlds")
public abstract class VerifyWorldTask extends DefaultTask {
  private static final String IGNORED_ENTITY_FIELDS = "attributes,EggLayTime,scute_time";
  private static final String IGNORED_BLOCKS = "minecraft:bee_nest";

  @Input
  @Optional
  public abstract Property<String> getBaseline();

  @Internal
  public abstract Property<File> getWorlds();

  @Internal
  public abstract Property<File> getWorld();

  @Internal
  public abstract Property<File> getRootDir();

  @Input
  public abstract Property<String> getNodePath();

  @Input
  public abstract Property<String> getSeed();

  @Input
  public abstract Property<String> getStarts();

  @TaskAction
  public void verify() {
    if (!getBaseline().isPresent()) throw new GradleException("set -Pbaseline to a world name in " + getWorlds().get() + ", a world folder or a git ref");
    String baseline = getBaseline().get();
    File baselineWorld = baselineWorld(baseline);
    File world = getWorld().get();
    File root = getRootDir().get();
    List<String> command = List.of("node", new File(root, "tools/compare-worlds.mjs").getPath(), baselineWorld.getPath(), world.getPath(), "--all", "--areas", new File(baselineWorld, TestWorlds.AREAS) + "," + new File(world, TestWorlds.AREAS), "--ignore-entity-fields", IGNORED_ENTITY_FIELDS, "--ignore-blocks", IGNORED_BLOCKS);
    int exit = TestWorlds.run(root, command);
    if (exit == 1) throw new GradleException(world.getName() + " differs from " + baseline);
    if (exit != 0) throw new GradleException("compare-worlds failed with exit code " + exit);
  }

  private File baselineWorld(String baseline) {
    File named = TestWorlds.world(getWorlds().get(), baseline);
    if (new File(named, TestWorlds.AREAS).isFile()) return named;
    File root = getRootDir().get();
    String sha;
    try {
      sha = TestWorlds.git(root, "rev-parse", "--verify", baseline + "^{commit}");
    } catch (GradleException e) {
      throw new GradleException(baseline + " is not a test world in " + getWorlds().get() + ", a world folder or a git ref", e);
    }
    String id = sha.substring(0, 12);
    File world = new File(getWorlds().get(), id + "-" + getSeed().get() + "-" + getStarts().get());
    if (new File(world, TestWorlds.AREAS).isFile()) return world;
    TestWorlds.git(root, "cat-file", "-e", sha + ":src/harness");
    File worktree = new File(root, "build/harness/" + id);
    DataLayers.deleteTree(worktree);
    TestWorlds.git(root, "worktree", "add", "--detach", worktree.getPath(), sha);
    try {
      String wrapper = new File(worktree, System.getProperty("os.name").startsWith("Windows") ? "gradlew.bat" : "gradlew").getPath();
      int exit = TestWorlds.run(worktree, List.of(wrapper, "-q", getNodePath().get() + ":generateTestWorld", "-PtestWorld=" + world.getAbsolutePath(), "-Pseed=" + getSeed().get(), "-PharnessStarts=" + getStarts().get()));
      if (exit != 0) throw new GradleException("generating the " + baseline + " test world failed");
    } finally {
      DataLayers.deleteTree(worktree);
      TestWorlds.git(root, "worktree", "prune");
    }
    return world;
  }
}
