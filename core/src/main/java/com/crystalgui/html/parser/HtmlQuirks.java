package com.crystalgui.html.parser;

import javax.annotation.Nullable;
import java.util.Locale;

/** Which doctypes mean a page from before the standards, where a table stays inside a paragraph. The HTML standard's list. */
final class HtmlQuirks {

    private static final String[] OLD = {
            "+//silmaril//dtd html pro v0r11 19970101//", "-//as//dtd html 3.0 aswedit + extensions//",
            "-//advasoft ltd//dtd html 3.0 aswedit + extensions//", "-//ietf//dtd html", "-//metrius//dtd metrius presentational//",
            "-//microsoft//dtd internet explorer 2.0 html", "-//microsoft//dtd internet explorer 2.0 tables//",
            "-//microsoft//dtd internet explorer 3.0 html", "-//microsoft//dtd internet explorer 3.0 tables//",
            "-//netscape comm. corp.//dtd html//", "-//netscape comm. corp.//dtd strict html//", "-//o'reilly and associates//dtd html",
            "-//sq//dtd html 2.0 hotmetal + extensions//", "-//softquad software//dtd hotmetal pro 6.0::19990601::extensions to html 4.0//",
            "-//softquad//dtd hotmetal pro 4.0::19971010::extensions to html 4.0//", "-//spyglass//dtd html 2.0 extended//",
            "-//sun microsystems corp.//dtd hotjava html//", "-//sun microsystems corp.//dtd hotjava strict html//",
            "-//w3c//dtd html 3 1995-03-24//", "-//w3c//dtd html 3.2 draft//", "-//w3c//dtd html 3.2 final//", "-//w3c//dtd html 3.2//",
            "-//w3c//dtd html 3.2s draft//", "-//w3c//dtd html 4.0 frameset//", "-//w3c//dtd html 4.0 transitional//",
            "-//w3c//dtd html experimental 19960712//", "-//w3c//dtd html experimental 970421//", "-//w3c//dtd w3 html//",
            "-//w3o//dtd w3 html 3.0//", "-//webtechs//dtd mozilla html 2.0//", "-//webtechs//dtd mozilla html//"};

    private HtmlQuirks() {
    }

    static boolean quirky(String name, String publicId, @Nullable String systemId) {
        String id = publicId.toLowerCase(Locale.ROOT);
        if (!name.equals("html") || id.equals("-//w3o//dtd w3 html strict 3.0//en//") || id.equals("-/w3c/dtd html 4.0 transitional/en")
                || id.equals("html") || "http://www.ibm.com/data/dtd/v11/ibmxhtml1-transitional.dtd".equalsIgnoreCase(systemId)) return true;
        for (String each : OLD) if (id.startsWith(each)) return true;
        return systemId == null && (id.startsWith("-//w3c//dtd html 4.01 frameset//") || id.startsWith("-//w3c//dtd html 4.01 transitional//"));
    }
}
