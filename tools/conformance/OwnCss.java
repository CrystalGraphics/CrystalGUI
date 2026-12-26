import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import com.crystalgui.style.variable.DeferredValue;
import com.crystalgui.style.variable.StyleEnvironment;
import com.crystalgui.style.variable.VarText;
import com.crystalgui.ui.dom.UIElementRegistry;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Prints what the engine refuses of each stylesheet named in a list: its own warnings, and each declaration that parses
 * and computes to nothing. {@code own-css.py} runs it before and after a change, and compares.
 */
public class OwnCss {

    public static void main(String[] args) throws Exception {
        // The warnings go to System.out too, so each stays under its sheet
        System.setErr(System.out);
        UIElementRegistry.bootstrap();
        List<String> files = Files.readAllLines(Path.of(args[0]), StandardCharsets.UTF_8);
        Map<String, VarText> definitions = new HashMap<>();
        for (String file : files) {
            for (CssSyntax.Rule rule : CssSyntax.rules(Files.readString(Path.of(file), StandardCharsets.UTF_8))) {
                for (CssSyntax.Declaration each : rule.declarations()) {
                    if (each.isCustom()) definitions.put(each.name(), VarText.parse(each.value()));
                }
            }
        }
        StyleEnvironment environment = StyleEnvironment.EMPTY.with(definitions);
        PrintStream out = System.out;
        for (String file : files) {
            out.println("@@ " + Path.of(file).getFileName());
            try {
                StyleSheet sheet = StyleSheet.parse(Files.readString(Path.of(file), StandardCharsets.UTF_8), "own:sheet.css");
                for (StyleRule rule : sheet.getRules()) {
                    for (StyleRule.Declaration each : rule.declarations()) {
                        StyleValue<?> value = each.value() instanceof DeferredValue<?> deferred
                                ? deferred.resolve(environment) : each.value();
                        if (value == null || value.compute() == null) {
                            out.println("no value: " + each.property().name + ": " + (value == null ? "(var)" : value.rawValue));
                        }
                    }
                }
            } catch (Throwable failed) {
                out.println("failed: " + failed);
            }
        }
        System.exit(0);
    }
}
