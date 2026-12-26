package com.crystalgui.conformance;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.config.Configurator;
import org.junit.Test;

import com.crystalgui.style.sheet.DeclarationParser;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Whether a stylesheet may name every property that Chromium's source does. It says that a name is known, not that everything
 * about it works: the reading and movement suites say that.
 */
public class NamesConformanceTest {

    @Test
    public void knowsEveryPropertyInChromium() throws IOException {
        Configurator.setRootLevel(Level.OFF);
        Configurator.setAllLevels("", Level.OFF);
        Score score = new Score("names");
        try (InputStream in = NamesConformanceTest.class.getResourceAsStream("/conformance/names.json")) {
            JsonObject recorded = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> why : recorded.getAsJsonObject("leftOut").entrySet()) {
                for (JsonElement ignored : why.getValue().getAsJsonArray()) score.leaveOut(why.getKey());
            }
            for (JsonElement each : recorded.getAsJsonArray("names")) {
                String name = each.getAsString();
                // Every property takes initial, and an unknown one is dropped
                score.check("css_properties.json5", name,
                        () -> DeclarationParser.parseBlock(name + ": initial").isEmpty() ? "not a property here" : null);
            }
        }
        score.hold();
    }
}
