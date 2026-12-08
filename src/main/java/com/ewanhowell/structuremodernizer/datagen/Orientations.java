package com.ewanhowell.structuremodernizer.datagen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;

public record Orientations(Template template, List<Entry> entries) {
  public static final String ROTATIONS = "[{ \"rotation\": \"none\" }, { \"rotation\": \"clockwise_90\" }, { \"rotation\": \"180\" }, { \"rotation\": \"counterclockwise_90\" }]";

  public record Entry(Mirror mirror, Rotation rotation) {}

  public static Orientations of(List<Template> byDirectionIndex) {
    return of(byDirectionIndex, template -> template);
  }

  public static Orientations of(List<Template> byDirectionIndex, UnaryOperator<Template> normalise) {
    Template template = byDirectionIndex.getFirst();
    List<Entry> entries = new ArrayList<>();
    for (int i = 0; i < byDirectionIndex.size(); i++) entries.add(find(template, normalise.apply(byDirectionIndex.get(i)), i, normalise));
    return new Orientations(template, entries);
  }

  private static Entry find(Template template, Template target, int index, UnaryOperator<Template> normalise) {
    for (Mirror mirror : Mirror.values()) {
      for (Rotation rotation : Rotation.values()) if (normalise.apply(template.transformed(mirror, rotation)).sameAs(target)) return new Entry(mirror, rotation);
    }
    List<String> closest = null;
    for (Mirror mirror : Mirror.values()) {
      for (Rotation rotation : Rotation.values()) {
        Template candidate = normalise.apply(template.transformed(mirror, rotation));
        List<String> differences = new ArrayList<>();
        if (!candidate.size.equals(target.size)) continue;
        target.blocks.forEach((pos, state) -> {
          if (candidate.blocks.get(pos) != state) differences.add(pos.toShortString() + " " + candidate.blocks.get(pos) + " -> " + state);
        });
        if (closest == null || differences.size() < closest.size()) closest = differences;
      }
    }
    throw new IllegalStateException("orientation " + index + " is not a mirror or rotation of orientation 0, closest differs by " + closest);
  }

  public String json() {
    return entries.stream().map(e -> "{ \"rotation\": \"" + e.rotation().getSerializedName() + "\", \"mirror\": \"" + e.mirror().getSerializedName() + "\" }").collect(Collectors.joining(", ", "[", "]"));
  }
}
