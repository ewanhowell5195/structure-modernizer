package com.ewanhowell.structuremodernizer;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InnerClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.mixin.refmap.IReferenceMapper;

final class SharedClasses {
  private static final String MIXIN = "Lorg/spongepowered/asm/mixin/";
  private static final Set<String> PASSIVE = Set.of(MIXIN + "Shadow;", MIXIN + "Unique;", MIXIN + "gen/Accessor;", MIXIN + "gen/Invoker;");
  private static final List<String> INJECTORS = List.of(MIXIN + "injection/", "Lcom/llamalad7/mixinextras/injector/");

  private SharedClasses() {}

  static Set<String> reached(Class<?> shared, Collection<Class<?>> own) {
    String sharedName = Type.getInternalName(shared);
    Map<String, MethodNode> methods = new HashMap<>();
    for (MethodNode method : read(shared.getClassLoader(), sharedName).methods) methods.put(key(method), method);
    Map<String, ClassNode> ownNodes = new HashMap<>();
    for (Class<?> type : own) collect(type.getClassLoader(), Type.getInternalName(type), ownNodes);
    Set<String> reached = new HashSet<>();
    Deque<MethodNode> queue = new ArrayDeque<>();
    for (MethodNode method : methods.values()) if (overridesAbove(shared, method)) reach(reached, queue, methods, key(method));
    for (ClassNode node : ownNodes.values()) for (MethodNode method : node.methods) for (Call call : calls(method)) {
      ClassNode owner = ownNodes.get(call.owner());
      if (call.owner().equals(sharedName) || owner != null && owner.methods.stream().noneMatch(m -> call.key().equals(key(m)))) reach(reached, queue, methods, call.key());
    }
    while (!queue.isEmpty()) for (Call call : calls(queue.pop())) if (call.owner().equals(sharedName)) reach(reached, queue, methods, call.key());
    return reached;
  }

  static boolean affects(IMixinInfo mixin, IReferenceMapper references, Class<?> shared, Set<String> reached) {
    Set<String> keys = new HashSet<>();
    for (MethodNode method : mixin.getClassNode(0).methods) {
      List<AnnotationNode> annotations = new ArrayList<>();
      if (method.visibleAnnotations != null) annotations.addAll(method.visibleAnnotations);
      if (method.invisibleAnnotations != null) annotations.addAll(method.invisibleAnnotations);
      boolean handled = false;
      for (AnnotationNode annotation : annotations) {
        List<?> targets = value(annotation, "method");
        if (PASSIVE.contains(annotation.desc)) handled = true;
        else if (targets != null) {
          for (Object target : targets) {
            String key = selector(references.remap(mixin.getClassRef(), (String) target));
            if (key == null) return true;
            keys.add(key);
          }
          handled = true;
        } else if (INJECTORS.stream().anyMatch(annotation.desc::startsWith)) return true;
        else if (annotation.desc.equals(MIXIN + "Overwrite;")) {
          keys.add(key(method));
          handled = true;
        }
      }
      if (handled || method.name.startsWith("<") || (method.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC)) != 0) continue;
      keys.add(key(method));
      if (overridesAbove(shared, method)) return true;
    }
    return keys.stream().anyMatch(key -> key.contains("(") ? reached.contains(key) : reached.stream().anyMatch(method -> method.startsWith(key + "(")));
  }

  private static String selector(String selector) {
    String member = selector.strip();
    int paren = member.indexOf('(');
    int semicolon = member.indexOf(';');
    if (semicolon >= 0 && (paren < 0 || semicolon < paren)) member = member.substring(semicolon + 1);
    paren = member.indexOf('(');
    String name = paren < 0 ? member : member.substring(0, paren);
    return name.matches("[\\w$<>]+") ? member : null;
  }

  private static List<?> value(AnnotationNode annotation, String name) {
    if (annotation.values == null) return null;
    for (int i = 0; i < annotation.values.size(); i += 2) if (annotation.values.get(i).equals(name)) return (List<?>) annotation.values.get(i + 1);
    return null;
  }

  private static String key(MethodNode method) {
    return method.name + method.desc;
  }

  private static void reach(Set<String> reached, Deque<MethodNode> queue, Map<String, MethodNode> methods, String key) {
    if (methods.containsKey(key) && reached.add(key)) queue.add(methods.get(key));
  }

  private static boolean overridesAbove(Class<?> shared, MethodNode method) {
    if (method.name.startsWith("<") || (method.access & (Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC)) != 0) return false;
    Deque<Class<?>> types = new ArrayDeque<>(List.of(shared.getInterfaces()));
    if (shared.getSuperclass() != null) types.add(shared.getSuperclass());
    while (!types.isEmpty()) {
      Class<?> type = types.pop();
      for (Method declared : type.getDeclaredMethods()) if (declared.getName().equals(method.name) && Type.getMethodDescriptor(declared).equals(method.desc)) return true;
      types.addAll(List.of(type.getInterfaces()));
      if (type.getSuperclass() != null) types.add(type.getSuperclass());
    }
    return false;
  }

  private static List<Call> calls(MethodNode method) {
    List<Call> calls = new ArrayList<>();
    for (AbstractInsnNode instruction : method.instructions) {
      if (instruction instanceof MethodInsnNode call) calls.add(new Call(call.owner, call.name + call.desc));
      else if (instruction instanceof InvokeDynamicInsnNode dynamic) for (Object argument : dynamic.bsmArgs) if (argument instanceof Handle handle) calls.add(new Call(handle.getOwner(), handle.getName() + handle.getDesc()));
    }
    return calls;
  }

  private static void collect(ClassLoader loader, String name, Map<String, ClassNode> nodes) {
    if (nodes.containsKey(name)) return;
    ClassNode node = read(loader, name);
    nodes.put(name, node);
    for (InnerClassNode inner : node.innerClasses) if (inner.name.startsWith(name + "$")) collect(loader, inner.name, nodes);
  }

  private static ClassNode read(ClassLoader loader, String name) {
    try (InputStream in = loader.getResourceAsStream(name + ".class")) {
      if (in == null) throw new IllegalStateException("no class file for " + name);
      ClassNode node = new ClassNode();
      new ClassReader(in).accept(node, ClassReader.SKIP_FRAMES);
      return node;
    } catch (IOException e) {
      throw new UncheckedIOException("could not read " + name, e);
    }
  }

  private record Call(String owner, String key) {}
}
