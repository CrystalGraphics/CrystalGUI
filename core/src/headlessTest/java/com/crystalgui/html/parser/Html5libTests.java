package com.crystalgui.html.parser;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** The parsers' shared tests, kept zipped: some are about carriage returns and nulls, which Git would change. */
final class Html5libTests {

    private Html5libTests() {
    }

    /** The files of one folder, by name. */
    static Map<String, String> files(String folder) throws IOException {
        Map<String, String> out = new TreeMap<>();
        try (ZipInputStream zip = new ZipInputStream(Html5libTests.class.getResourceAsStream("/com/crystalgui/html/html5lib-tests.zip"))) {
            for (ZipEntry entry; (entry = zip.getNextEntry()) != null; ) {
                if (!entry.getName().startsWith(folder + "/")) continue;
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                for (int read; (read = zip.read(buffer)) > 0; ) bytes.write(buffer, 0, read);
                out.put(entry.getName().substring(folder.length() + 1), new String(bytes.toByteArray(), StandardCharsets.UTF_8));
            }
        }
        return out;
    }
}
