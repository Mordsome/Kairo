package dev.mordo.kairo.port;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.classfile.Annotation;
import java.lang.classfile.AnnotationElement;
import java.lang.classfile.AnnotationValue;
import java.lang.classfile.AttributedElement;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.FieldModel;
import java.lang.classfile.MethodModel;
import java.lang.classfile.constantpool.ClassEntry;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.NewObjectInstruction;
import java.lang.constant.ClassDesc;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Finds every mixin that doesn't fit the Minecraft being built for, without starting the game: a target class, method,
 * field or call that isn't there, or a handler whose parameters no longer match. The compiler sees none of these, and
 * the game only finds them one crash at a time. Runs in every build, for each Minecraft line.
 *
 * <p>Not covered, so look at them by hand when moving to a new Minecraft: which local a {@code @ModifyVariable} takes,
 * constants in {@code @ModifyConstant}, ordinals, and code that still fits but means something else. How many places each
 * hook lands in is written to {@code build/tmp/test/mixin-spots.txt} (26.4: in {@code build/mc26.4}): where the two files differ,
 * Minecraft moved some of the code, and a hook may only do half its work.
 */
class MixinCheckTest {
	private static final Pattern SELECTOR = Pattern.compile("(?:L([^;]+);)?([^(:*]+)?(\\*)?(\\(.*)?(?::(.+))?");
	private final Map<String, ClassModel> classes = new HashMap<>();
	private final List<String> problems = new ArrayList<>();
	private final java.util.TreeMap<String, Long> spots = new java.util.TreeMap<>();
	private int checked;

	@Test
	void everyMixinFits() throws IOException {
		int mixins = 0;
		for (String dir : System.getProperty("kairo.mixinclasses").split(Pattern.quote(java.io.File.pathSeparator))) {
			List<Path> files;
			try (Stream<Path> walk = Files.walk(Path.of(dir))) {
				files = walk.filter(f -> f.toString().endsWith(".class")).sorted().toList();
			}
			for (Path file : files) {
				ClassModel model = ClassFile.of().parse(file);
				Annotation mixin = annotations(model).stream().filter(a -> name(a).equals("Mixin")).findFirst().orElse(null);
				if (mixin != null && annotations(model).stream().noneMatch(a -> name(a).equals("Pseudo"))) {
					mixins++;
					check(model, mixin);
				}
			}
		}
		System.out.println("Mixins: " + mixins + " classes, " + checked + " targets checked");
		Files.write(Path.of(System.getProperty("kairo.mixinspots")), spots.entrySet().stream().map(e -> e.getKey() + " = " + e.getValue()).toList());
		assertTrue(mixins > 80, "only " + mixins + " mixins found: is kairo.mixinclasses right?");
		assertTrue(problems.isEmpty(), problems.size() + " mixin targets don't fit this Minecraft:\n" + String.join("\n", problems));
	}

	private void check(ClassModel mixin, Annotation annotation) {
		List<String> targets = new ArrayList<>();
		for (AnnotationValue v : list(element(annotation, "value"))) {
			targets.add(internal(((AnnotationValue.OfClass) v).classSymbol()));
		}
		for (AnnotationValue v : list(element(annotation, "targets"))) {
			targets.add(((AnnotationValue.OfString) v).stringValue().replace('.', '/'));
		}
		String self = mixin.thisClass().asInternalName().replaceFirst(".*/", "");
		for (String target : targets) {
			ClassModel into = load(target);
			checked++;
			if (into == null) {
				problems.add(self + ": no class " + target);
				continue;
			}
			for (FieldModel field : mixin.fields()) {
				if (has(field, "Shadow") && findField(into, field.fieldName().stringValue(), field.fieldType().stringValue()) == null) {
					problems.add(self + ": no field " + field.fieldName().stringValue() + " " + field.fieldType().stringValue() + " in " + target);
				}
			}
			for (MethodModel method : mixin.methods()) {
				method(self + "." + method.methodName().stringValue(), method, into);
			}
		}
	}

	private void method(String where, MethodModel method, ClassModel into) {
		String name = method.methodName().stringValue();
		String type = method.methodType().stringValue();
		for (Annotation a : annotations(method)) {
			AnnotationValue value = element(a, "value");
			String given = value instanceof AnnotationValue.OfString s ? s.stringValue() : null;
			switch (name(a)) {
				case "Shadow", "Overwrite" -> need(where, findMethod(into, name, type) != null, "method " + name + type, into);
				case "Invoker" -> {
					String called = given != null ? given : decapitalise(name.replaceFirst("^(.*\\$)?(call|invoke|new|create)", ""));
					if (called.equals("<init>")) {
						String params = type.substring(0, type.indexOf(')') + 1) + "V";
						need(where, findMethod(into, "<init>", params) != null, "constructor " + params, into);
					} else {
						need(where, findMethod(into, called, type) != null, "method " + called + type, into);
					}
				}
				case "Accessor" -> {
					String field = given != null ? given : decapitalise(name.replaceFirst("^(.*\\$)?(get|set|is)", ""));
					String fieldType = type.startsWith("()") ? type.substring(2) : type.substring(1, type.indexOf(')'));
					need(where, findField(into, field, fieldType) != null, "field " + field + " " + fieldType, into);
				}
				default -> {
					if (element(a, "method") != null) {
						injector(where, a, method, into);
					}
				}
			}
		}
	}

	private void injector(String where, Annotation a, MethodModel handler, ClassModel into) {
		if (element(a, "require") instanceof AnnotationValue.OfInt i && i.intValue() == 0) {
			return; // allowed to find nothing
		}
		for (String selector : list(element(a, "method")).stream().map(v -> ((AnnotationValue.OfString) v).stringValue()).distinct().toList()) {
			Matcher m = SELECTOR.matcher(selector);
			List<MethodModel> found = !m.matches() ? List.of() : into.methods().stream()
				.filter(t -> m.group(3) != null ? m.group(2) == null || t.methodName().stringValue().startsWith(m.group(2)) : t.methodName().equalsString(m.group(2)))
				.filter(t -> m.group(4) == null || t.methodType().equalsString(m.group(4)))
				.toList();
			need(where, !found.isEmpty(), "method " + selector, into);
			if (found.isEmpty()) {
				continue;
			}
			if (name(a).equals("Inject")) {
				need(where, found.stream().anyMatch(t -> fits(handler, t)), "method " + selector + " with the parameters "
					+ handler.methodType().stringValue() + " expects (there: " + found.getFirst().methodType().stringValue() + ")", into);
			}
			List<AnnotationValue> ats = new ArrayList<>(list(element(a, "at")));
			for (AnnotationValue slice : list(element(a, "slice"))) {
				Annotation s = ((AnnotationValue.OfAnnotation) slice).annotation();
				ats.addAll(list(element(s, "from")));
				ats.addAll(list(element(s, "to")));
			}
			for (AnnotationValue at : ats) {
				if (element(((AnnotationValue.OfAnnotation) at).annotation(), "target") instanceof AnnotationValue.OfString target) {
					long count = found.stream().mapToLong(t -> uses(t, target.stringValue())).sum();
					need(where, count > 0, "use of " + target.stringValue() + " in " + selector, into);
					Matcher used = SELECTOR.matcher(target.stringValue());
					spots.merge(where + " @" + name(a) + " " + (used.matches() ? used.group(2) : target.stringValue()), count, Long::sum);
				}
			}
		}
	}

	/** An @Inject handler takes all of the target's parameters or none, then the CallbackInfo that goes with its return type. */
	private static boolean fits(MethodModel handler, MethodModel target) {
		List<ClassDesc> mine = handler.methodTypeSymbol().parameterList();
		List<ClassDesc> theirs = target.methodTypeSymbol().parameterList();
		int info = 0;
		while (info < mine.size() && !mine.get(info).displayName().startsWith("CallbackInfo")) {
			info++;
		}
		boolean returns = !target.methodTypeSymbol().returnType().descriptorString().equals("V");
		return info < mine.size() && mine.get(info).displayName().equals(returns ? "CallbackInfoReturnable" : "CallbackInfo")
			&& (info == 0 || mine.subList(0, info).equals(theirs));
	}

	/** How often the method's code has this call, field access or new object. */
	private static long uses(MethodModel method, String target) {
		Matcher m = SELECTOR.matcher(target);
		if (!m.matches() || method.code().isEmpty()) {
			return 0;
		}
		String owner = m.group(1);
		String name = m.group(2);
		return method.code().get().elementStream().filter(e -> switch (e) {
			case InvokeInstruction i -> is(owner, i.owner()) && i.name().equalsString(name) && (m.group(4) == null || i.type().equalsString(m.group(4)));
			case FieldInstruction f -> is(owner, f.owner()) && f.name().equalsString(name) && (m.group(5) == null || f.type().equalsString(m.group(5)));
			case NewObjectInstruction n -> name == null ? is(owner, n.className()) : owner == null && n.className().asInternalName().equals(name);
			default -> false;
		}).count();
	}

	private static boolean is(@Nullable String owner, ClassEntry there) {
		return owner == null || there.asInternalName().equals(owner);
	}

	private void need(String where, boolean ok, String what, ClassModel in) {
		checked++;
		if (!ok) {
			problems.add(where + ": no " + what + " in " + in.thisClass().asInternalName());
		}
	}

	private @Nullable ClassModel load(String name) {
		return classes.computeIfAbsent(name, n -> {
			try (InputStream in = MixinCheckTest.class.getClassLoader().getResourceAsStream(n + ".class")) {
				return in == null ? null : ClassFile.of().parse(in.readAllBytes());
			} catch (IOException e) {
				throw new java.io.UncheckedIOException(e);
			}
		});
	}

	private static @Nullable FieldModel findField(ClassModel in, String name, String type) {
		return in.fields().stream().filter(f -> f.fieldName().equalsString(name) && f.fieldType().equalsString(type)).findFirst().orElse(null);
	}

	private static @Nullable MethodModel findMethod(ClassModel in, String name, String type) {
		return in.methods().stream().filter(t -> t.methodName().equalsString(name) && t.methodType().equalsString(type)).findFirst().orElse(null);
	}

	private static boolean has(AttributedElement on, String annotation) {
		return annotations(on).stream().anyMatch(a -> name(a).equals(annotation));
	}

	private static List<Annotation> annotations(AttributedElement on) {
		List<Annotation> all = new ArrayList<>();
		on.findAttribute(Attributes.runtimeVisibleAnnotations()).ifPresent(x -> all.addAll(x.annotations()));
		on.findAttribute(Attributes.runtimeInvisibleAnnotations()).ifPresent(x -> all.addAll(x.annotations()));
		return all;
	}

	private static String name(Annotation a) {
		return a.classSymbol().displayName();
	}

	private static @Nullable AnnotationValue element(Annotation a, String name) {
		return a.elements().stream().filter(e -> e.name().equalsString(name)).map(AnnotationElement::value).findFirst().orElse(null);
	}

	private static List<AnnotationValue> list(@Nullable AnnotationValue value) {
		return value == null ? List.of() : value instanceof AnnotationValue.OfArray array ? array.values() : List.of(value);
	}

	private static String internal(ClassDesc type) {
		String s = type.descriptorString();
		return s.substring(1, s.length() - 1);
	}

	private static String decapitalise(String s) {
		return s.isEmpty() ? s : s.equals(s.toUpperCase(java.util.Locale.ROOT)) ? s : Character.toLowerCase(s.charAt(0)) + s.substring(1);
	}
}
