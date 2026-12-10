package com.ewanhowell.structuremodernizer.gradle;

import dev.kikugie.stonecutter.build.StonecutterBuildExtension;
import dev.kikugie.stonecutter.data.StonecutterProject;
import dev.kikugie.stonecutter.data.property.StructuredPropertiesExtension;
import java.io.File;
import java.util.Arrays;
import java.util.List;
import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.file.Directory;
import org.gradle.api.plugins.BasePluginExtension;
import org.gradle.api.plugins.JavaPlugin;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.tasks.Delete;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.TaskContainer;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.compile.JavaCompile;
import org.gradle.jvm.toolchain.JavaLanguageVersion;
import org.gradle.language.jvm.tasks.ProcessResources;

public class ModPlugin implements Plugin<Project> {
  private static final String DATA_LOADER = "fabric";
  private static final String UPDATE_TASK = "updateGeneratedData";

  @Override
  public void apply(Project project) {
    project.getPluginManager().apply(JavaPlugin.class);
    StonecutterBuildExtension sc = project.getExtensions().getByType(StonecutterBuildExtension.class);
    StructuredPropertiesExtension props = sc.getProperties();
    String minecraft = sc.getCurrent().getVersion();
    String loader = sc.getCurrent().getProject().substring(minecraft.length() + 1);
    int java = Versions.compare(minecraft, "26") >= 0 ? 25 : Versions.compare(minecraft, "1.20.5") >= 0 ? 21 : 17;
    Directory layers = project.getRootProject().getLayout().getProjectDirectory().dir("src/generated");
    TaskContainer tasks = project.getTasks();

    ModExtension mod = project.getExtensions().create("mod", ModExtension.class);
    mod.getDatagenOutput().set(project.getLayout().getBuildDirectory().dir("datagen"));
    MapProperty<String, String> resourceProperties = mod.getResourceProperties();
    resourceProperties.put("version", props.get("mod.version"));
    resourceProperties.put("minecraft", props.get("mod.minecraft"));
    resourceProperties.put("java", String.valueOf(java));
    resourceProperties.put("legacy_mixins", Versions.compare(minecraft, "1.20") < 0 ? ", \"RuleProcessorMixin\", \"StructureTemplateFinalizeMixin\"" : "");

    project.setVersion(props.get("mod.version"));
    project.getExtensions().getByType(BasePluginExtension.class).getArchivesName().set(project.getRootProject().getName() + "-" + loader + "-" + minecraft);

    TaskProvider<AssembleDataTask> assemble = tasks.register("assembleGeneratedData", AssembleDataTask.class, task -> {
      task.getLayersRoot().set(layers);
      task.getMinecraftVersion().set(minecraft);
      task.getOutput().set(project.getLayout().getBuildDirectory().dir("generatedData"));
    });

    SourceSet main = project.getExtensions().getByType(SourceSetContainer.class).getByName(SourceSet.MAIN_SOURCE_SET_NAME);
    File[] srcDirs = new File(project.getRootDir(), "src").listFiles(File::isDirectory);
    if (srcDirs == null) throw new GradleException("no src folder in " + project.getRootDir());
    String versionSrc = Versions.latestUpTo(Arrays.stream(srcDirs).map(File::getName).filter(Versions::isRelease).toList(), minecraft).orElseThrow(() -> new GradleException("no src/<version> folder at or below " + minecraft));
    main.getJava().srcDir("src/" + versionSrc + "/java");
    main.getJava().srcDir("src/" + loader + "/java");
    main.getResources().srcDir("src/" + loader + "/resources");
    main.getResources().srcDir(assemble);

    project.getExtensions().getByType(JavaPluginExtension.class).getToolchain().getLanguageVersion().set(JavaLanguageVersion.of(Math.max(java, 21)));
    tasks.withType(JavaCompile.class).configureEach(task -> {
      task.getOptions().setEncoding("UTF-8");
      task.getOptions().getRelease().set(java);
    });
    tasks.named("processResources", ProcessResources.class).configure(task -> {
      task.getInputs().property("resourceProperties", resourceProperties);
      task.filesMatching(List.of("fabric.mod.json", "META-INF/neoforge.mods.toml", "META-INF/mods.toml", "*.mixins.json"), details -> details.expand(resourceProperties.get()));
    });

    TaskProvider<Delete> cleanDatagen = tasks.register("cleanDatagen", Delete.class, task -> task.delete(mod.getDatagenOutput()));
    tasks.named(name -> name.equals("runDatagen")).configureEach(task -> task.dependsOn(cleanDatagen));

    List<StonecutterProject> dataNodes = sc.getVersions().stream().filter(n -> n.getProject().equals(n.getVersion() + "-" + DATA_LOADER)).toList();
    for (boolean write : loader.equals(DATA_LOADER) ? List.of(true, false) : List.of(false)) {
      tasks.register(write ? UPDATE_TASK : "checkGeneratedData", UpdateDataTask.class, task -> {
        task.setGroup("datagen");
        task.dependsOn("runDatagen");
        task.getLayersRoot().set(layers);
        task.getDatagenOutput().set(mod.getDatagenOutput());
        task.getMinecraftVersion().set(minecraft);
        task.getWrite().set(write);
        for (StonecutterProject other : dataNodes) {
          int order = Versions.compare(other.getVersion(), minecraft);
          if (order > 0 || order == 0 && !write) task.mustRunAfter(project.getParent().absoluteProjectPath(other.getProject() + ":" + UPDATE_TASK));
        }
      });
    }
  }
}
