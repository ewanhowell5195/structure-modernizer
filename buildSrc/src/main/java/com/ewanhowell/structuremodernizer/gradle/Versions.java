package com.ewanhowell.structuremodernizer.gradle;

import java.util.Arrays;
import java.util.Collection;
import java.util.Optional;
import java.util.regex.Pattern;
import org.gradle.api.GradleException;

public final class Versions {
  private static final Pattern RELEASE = Pattern.compile("\\d+(\\.\\d+)*");

  private Versions() {}

  public static boolean isRelease(String version) {
    return RELEASE.matcher(version).matches();
  }

  public static int compare(String a, String b) {
    int[] x = parse(a);
    int[] y = parse(b);
    for (int i = 0; i < Math.max(x.length, y.length); i++) {
      int diff = Integer.compare(i < x.length ? x[i] : 0, i < y.length ? y[i] : 0);
      if (diff != 0) return diff;
    }
    return 0;
  }

  public static Optional<String> latestUpTo(Collection<String> versions, String version) {
    return versions.stream().filter(v -> compare(v, version) <= 0).max(Versions::compare);
  }

  private static int[] parse(String version) {
    if (!isRelease(version)) throw new GradleException("not a release version: " + version);
    return Arrays.stream(version.split("\\.")).mapToInt(Integer::parseInt).toArray();
  }
}
