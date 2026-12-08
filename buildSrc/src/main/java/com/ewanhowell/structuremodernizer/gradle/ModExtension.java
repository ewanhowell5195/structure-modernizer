package com.ewanhowell.structuremodernizer.gradle;

import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.MapProperty;

public abstract class ModExtension {
  public abstract MapProperty<String, String> getResourceProperties();

  public abstract DirectoryProperty getDatagenOutput();
}
