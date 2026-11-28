package com.crystalgui.language.java.page;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import com.crystalgui.application.page.script.ScriptBudget;
import com.crystalgui.language.run.ScriptPolicy;
import com.crystalgui.language.run.exec.RefusedTypes;

/**
 * The boundary a server's Java runs behind: refused unless allowed, every allowed class safe in all the members it
 * leaves reachable, and checked as it runs. Applied to the client's own compile of the server's source, never to bytes.
 *
 * <pre>{@code
 * List<String> refused = ServerJava.refusals(classes);     // empty, or every reach the script may not make
 * Map<String, byte[]> checked = ServerJava.instrument(classes);
 * }</pre>
 *
 * <ul>
 *   <li>{@link #POLICY}: the page facade, the language's basics, the collections a page needs and
 *       {@code java.util.function}; nothing of {@code java.io}, {@code java.nio}, {@code java.net}, reflection,
 *       {@code Class}, {@code ClassLoader}, {@code Thread}, {@code System} or {@code java.util.concurrent}.</li>
 *   <li>Members are asked by owner and name, and the ones that reach outside a page or make memory in one step are
 *       refused by signature ({@link #DENIED}): {@code getClass}, {@code wait}, {@code notify}, capacity
 *       constructors, {@code repeat}, {@code format}, {@code nCopies}, {@code copyOf}.</li>
 *   <li>Also refused: a handler typed {@code Throwable} or {@code Error} (it would swallow the stop), a
 *       {@code synchronized} block or method, a declared {@code finalize}, {@code multianewarray}, and an
 *       {@code invokedynamic} whose bootstrap is not a lambda's or a string concatenation's.</li>
 *   <li>{@link #instrument} writes a budget checkpoint at every method entry and backward branch and an array-size
 *       check before every array, both {@link ScriptBudget}'s.</li>
 * </ul>
 */
public final class ServerJava {

    /** What a server's Java may name. */
    public static final ScriptPolicy POLICY = ScriptPolicy.builder()
            .deny(ScriptPolicy.UNSAFE)
            .allow("com.crystalgui.application.page.script.api")
            .allow("java.lang.String", "java.lang.StringBuilder", "java.lang.CharSequence", "java.lang.Math",
                    "java.lang.Object", "java.lang.Number", "java.lang.Integer", "java.lang.Long", "java.lang.Double",
                    "java.lang.Float", "java.lang.Short", "java.lang.Byte", "java.lang.Boolean", "java.lang.Character",
                    "java.lang.Comparable", "java.lang.Iterable", "java.lang.Override", "java.lang.FunctionalInterface",
                    "java.lang.SuppressWarnings", "java.lang.Deprecated", "java.lang.SafeVarargs",
                    // THROWABLE, BECAUSE THE VERIFIER LOADS EVERY HANDLER'S SUPERTYPES: catching it is the handler scan's to refuse
                    "java.lang.Throwable", "java.lang.Exception", "java.lang.RuntimeException", "java.lang.IllegalArgumentException",
                    "java.lang.IllegalStateException", "java.lang.ArithmeticException", "java.lang.NullPointerException",
                    "java.lang.IndexOutOfBoundsException", "java.lang.NumberFormatException",
                    "java.lang.UnsupportedOperationException", "java.lang.ClassCastException")
            .allow("java.util.List", "java.util.ArrayList", "java.util.Map", "java.util.Map$Entry", "java.util.HashMap",
                    "java.util.LinkedHashMap", "java.util.Set", "HashSet", "java.util.LinkedHashSet",
                    "java.util.Collection", "java.util.Iterator", "java.util.Collections", "java.util.Arrays",
                    "java.util.Objects", "java.util.Comparator", "java.util.function")
            .denyingEverythingElse()
            .build();

    /** Members refused whoever owns them: {@code owner#name(descriptor)}, the owner or name {@code *} for any. */
    public static final Set<String> DENIED = Set.of(
            "*#getClass()Ljava/lang/Class;", "*#wait()V", "*#wait(J)V", "*#wait(JI)V", "*#notify()V", "*#notifyAll()V",
            "*#printStackTrace*", "*#getStackTrace*", "*#fillInStackTrace*",
            "java/lang/String#repeat*", "java/lang/String#format*", "java/lang/String#formatted*",
            "java/lang/StringBuilder#<init>(I)V", "java/lang/StringBuilder#setLength*", "java/lang/StringBuilder#ensureCapacity*",
            "java/lang/StringBuilder#repeat*",
            "java/util/ArrayList#<init>(I)V", "java/util/ArrayList#ensureCapacity*",
            "java/util/HashMap#<init>(I)V", "java/util/HashMap#<init>(IF)V", "java/util/LinkedHashMap#<init>(I)V",
            "java/util/LinkedHashMap#<init>(IF)V", "java/util/LinkedHashMap#<init>(IFZ)V", "java/util/HashSet#<init>(I)V",
            "java/util/HashSet#<init>(IF)V", "java/util/LinkedHashSet#<init>(I)V", "java/util/LinkedHashSet#<init>(IF)V",
            "java/util/HashMap#newHashMap*", "java/util/HashSet#newHashSet*", "java/util/LinkedHashMap#newLinkedHashMap*",
            "java/util/Collections#nCopies*", "java/util/Arrays#copyOf*", "java/util/Arrays#copyOfRange*",
            "java/util/Arrays#fill*", "java/util/Arrays#setAll*", "java/util/Arrays#stream*", "java/util/Collection#stream*",
            "java/util/List#stream*", "java/util/Collection#parallelStream*", "java/util/Collections#synchronized*");

    private static final Set<String> BOOTSTRAPS = Set.of("java/lang/invoke/LambdaMetafactory",
            "java/lang/invoke/StringConcatFactory");
    private static final String BUDGET = ScriptBudget.class.getName().replace('.', '/');

    private ServerJava() {
    }

    /** Whether a loader may hand the script {@code binaryName}. */
    public static boolean permits(String binaryName) {
        return binaryName.equals(ScriptBudget.class.getName()) || POLICY.allowsClass(binaryName);
    }

    /** Every reach of {@code classes} the boundary refuses, each a line naming it; empty for none. */
    public static List<String> refusals(Map<String, byte[]> classes) {
        Set<String> out = new LinkedHashSet<>();
        for (String type : RefusedTypes.in(classes, ServerJava::permits)) out.add("names " + type);
        for (Map.Entry<String, byte[]> e : classes.entrySet()) scan(e.getKey(), e.getValue(), classes, out);
        return new ArrayList<>(out);
    }

    private static void scan(String className, byte[] bytes, Map<String, byte[]> own, Set<String> out) {
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                String where = className + "." + name;
                if ((access & Opcodes.ACC_SYNCHRONIZED) != 0) out.add(where + " is synchronized");
                if (name.equals("finalize") && descriptor.equals("()V")) out.add(where + " declares finalize");
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitTryCatchBlock(Label start, Label end, Label handler, String type) {
                        if (type != null && (type.equals("java/lang/Throwable") || type.equals("java/lang/Error"))) {
                            out.add(where + " catches " + type.replace('/', '.') + ", which would swallow its stop");
                        }
                    }

                    @Override
                    public void visitInsn(int opcode) {
                        if (opcode == Opcodes.MONITORENTER) out.add(where + " synchronizes");
                    }

                    @Override
                    public void visitMultiANewArrayInsn(String desc, int dims) {
                        out.add(where + " makes a " + dims + "-dimensional array at once; nest one-dimensional ones");
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String desc, boolean itf) {
                        member(where, owner, name, desc, own, out);
                    }

                    @Override
                    public void visitFieldInsn(int opcode, String owner, String name, String desc) {
                        if (!own.containsKey(owner.replace('/', '.')) && !POLICY.allowsMember(owner.replace('/', '.'), name)) {
                            out.add(where + " reaches " + owner.replace('/', '.') + "." + name);
                        }
                    }

                    @Override
                    public void visitInvokeDynamicInsn(String name, String desc, Handle bootstrap, Object... args) {
                        if (!BOOTSTRAPS.contains(bootstrap.getOwner())) {
                            out.add(where + " bootstraps through " + bootstrap.getOwner().replace('/', '.'));
                        }
                        for (Object arg : args) {
                            if (arg instanceof Handle h) member(where, h.getOwner(), h.getName(), h.getDesc(), own, out);
                        }
                    }
                };
            }
        }, ClassReader.SKIP_FRAMES);
    }

    private static void member(String where, String owner, String name, String desc, Map<String, byte[]> own, Set<String> out) {
        if (owner.startsWith("[")) {
            if (name.equals("clone")) return;     // an array's own copy, of a size the script already made
            owner = "java/lang/Object";
        }
        if (owner.equals(BUDGET)) return;
        // THE SCRIPT'S OWN CLASS AS OWNER may be a subclass of an allowed one (`extends ArrayList`), its inherited
        // members called on itself: every denial applies to it whoever the rule names
        boolean ours = own.containsKey(owner.replace('/', '.'));
        String signature = name + desc;
        for (String rule : DENIED) {
            int hash = rule.indexOf('#');
            String ruleOwner = rule.substring(0, hash), ruleMember = rule.substring(hash + 1);
            boolean ownerMatches = ruleOwner.equals("*") || ruleOwner.equals(owner) || ours;
            boolean memberMatches = ruleMember.endsWith("*") ? signature.startsWith(ruleMember.substring(0, ruleMember.length() - 1))
                    : signature.equals(ruleMember);
            if (ownerMatches && memberMatches) {
                out.add(where + " calls " + owner.replace('/', '.') + "." + name + ", which a page script may not");
                return;
            }
        }
        if (!ours && !POLICY.allowsMember(owner.replace('/', '.'), name)) out.add(where + " calls " + owner.replace('/', '.') + "." + name);
    }

    /** {@code classes} with a budget checkpoint at every method entry and backward branch, and every array's size checked. */
    public static Map<String, byte[]> instrument(Map<String, byte[]> classes) {
        Map<String, byte[]> out = new HashMap<>();
        for (Map.Entry<String, byte[]> e : classes.entrySet()) out.put(e.getKey(), instrument(e.getValue()));
        return out;
    }

    private static byte[] instrument(byte[] original) {
        ClassReader reader = new ClassReader(original);
        // MAXS RECOMPUTED, FRAMES KEPT: a dup before an array grows the stack by one and adds no branch
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor next = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (next == null || (access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0) return next;
                return new MethodVisitor(Opcodes.ASM9, next) {
                    private final Set<Label> seen = new HashSet<>();

                    @Override
                    public void visitCode() {
                        super.visitCode();
                        checkpoint();
                    }

                    @Override
                    public void visitLabel(Label label) {
                        super.visitLabel(label);
                        seen.add(label);
                    }

                    @Override
                    public void visitJumpInsn(int opcode, Label label) {
                        if (seen.contains(label)) checkpoint();
                        super.visitJumpInsn(opcode, label);
                    }

                    @Override
                    public void visitIntInsn(int opcode, int operand) {
                        if (opcode == Opcodes.NEWARRAY) items();
                        super.visitIntInsn(opcode, operand);
                    }

                    @Override
                    public void visitTypeInsn(int opcode, String type) {
                        if (opcode == Opcodes.ANEWARRAY) items();
                        super.visitTypeInsn(opcode, type);
                    }

                    private void checkpoint() {
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, BUDGET, "checkpoint", "()V", false);
                    }

                    // the count on the stack, passed through the check and back
                    private void items() {
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, BUDGET, "items", "(I)I", false);
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }
}
