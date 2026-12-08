package com.ewanhowell.structuremodernizer.gradle;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import org.gradle.api.GradleException;
import org.gradle.api.Project;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.JavaExec;
import org.gradle.api.tasks.TaskProvider;

public final class TestWorlds {
  static final String AREAS = "harness-areas.txt";

  private TestWorlds() {}

  public static void register(Project project, TaskProvider<JavaExec> run) {
    File runDir = project.file("run/harness");
    File worlds = new File(runDir, "worlds");
    Provider<String> seed = project.getProviders().gradleProperty("seed").orElse("12345");
    Provider<String> starts = project.getProviders().gradleProperty("harnessStarts").orElse("5");
    Provider<File> target = project.getProviders().gradleProperty("testWorld").orElse("current").map(name -> world(worlds, name));

    TaskProvider<PrepareTestWorldTask> prepare = project.getTasks().register("prepareTestWorld", PrepareTestWorldTask.class, task -> {
      task.getRunDir().set(runDir);
      task.getSeed().set(seed);
    });
    run.configure(task -> {
      task.dependsOn(prepare);
      task.systemProperty("structure_modernizer.harness.starts", starts.get());
    });
    TaskProvider<SaveTestWorldTask> generate = project.getTasks().register("generateTestWorld", SaveTestWorldTask.class, task -> {
      task.setGroup("verification");
      task.setDescription("Generates the harness areas of every structure using this mod's types into run/harness/worlds/<testWorld>");
      task.dependsOn(run);
      task.getWorld().set(new File(runDir, "world"));
      task.getTarget().set(target);
    });
    project.getTasks().register("verifyWorld", VerifyWorldTask.class, task -> {
      task.setGroup("verification");
      task.setDescription("Generates a test world and compares it with -Pbaseline: a world name, a world folder or a git ref");
      task.dependsOn(generate);
      task.getBaseline().set(project.getProviders().gradleProperty("baseline"));
      task.getWorlds().set(worlds);
      task.getWorld().set(target);
      task.getRootDir().set(project.getRootDir());
      task.getNodePath().set(project.getPath());
      task.getSeed().set(seed);
      task.getStarts().set(starts);
    });
  }

  static File world(File worlds, String name) {
    File file = new File(name);
    return file.isAbsolute() ? file : new File(worlds, name);
  }

  static void write(File file, String text) {
    try {
      Files.createDirectories(file.getParentFile().toPath());
      Files.writeString(file.toPath(), text, StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  static String git(File dir, String... args) {
    List<String> command = new ArrayList<>(List.of("git"));
    command.addAll(List.of(args));
    try {
      Process process = new ProcessBuilder(command).directory(dir).start();
      String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
      String error = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8).trim();
      if (process.waitFor() != 0) throw new GradleException(String.join(" ", command) + " failed: " + error);
      return output;
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new GradleException("interrupted running " + command, e);
    }
  }

  static int run(File dir, List<String> command) {
    try {
      Process process = new ProcessBuilder(command).directory(dir).redirectErrorStream(true).start();
      process.getInputStream().transferTo(System.out);
      return process.waitFor();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new GradleException("interrupted running " + command, e);
    }
  }
}
