package com.crystalgui.html.element.media;

import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.style.sheet.MediaQuery;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Which file an {@code <img>} shows: of its {@code <picture>}'s sources, its {@code srcset} and its {@code src}. */
final class HtmlSources {

    /** A file and how many of its pixels go in one of the page's. */
    private record Candidate(String address, float density) {}

    private static final Pattern VIEWPORT = Pattern.compile("(\\d+(?:\\.\\d+)?)(vw|px)");

    private HtmlSources() {
    }

    /** The {@code <source>} that is for this screen, or null for the {@code img}'s own. */
    @Nullable
    static HtmlNode source(HtmlNode img, MediaQuery.Screen screen) {
        HtmlNode picture = img.parent();
        if (picture == null || !picture.is("picture")) return null;
        for (HtmlNode each : picture.children()) {
            if (each == img) return null;
            if (!each.is("source") || each.attribute("srcset") == null) continue;
            String media = each.attribute("media"), type = each.attribute("type");
            if (media != null && !media.trim().isEmpty() && !MediaQuery.holds(media, screen)) continue;
            if (type == null || type.trim().isEmpty() || shows(type.trim().toLowerCase(Locale.ROOT))) return each;
        }
        return null;
    }

    static boolean shows(String type) {
        return switch (type) {
            case "image/png", "image/jpeg", "image/jpg", "image/gif", "image/webp", "image/svg+xml", "image/apng" -> true;
            default -> false;
        };
    }

    /** The address to ask for, or null where it names none. */
    @Nullable
    static String choose(HtmlNode img, MediaQuery.Screen screen) {
        HtmlNode source = source(img, screen);
        List<Candidate> candidates = candidates((source == null ? img : source).attribute("srcset"),
                (source == null ? img : source).attribute("sizes"), screen);
        String src = img.attribute("src");
        if (source == null && src != null && !src.trim().isEmpty()) candidates.add(new Candidate(src.trim(), 1f));
        Candidate best = null;
        for (Candidate each : candidates) {
            boolean enough = each.density >= screen.resolution();
            if (best == null || (enough ? best.density < screen.resolution() || each.density < best.density
                    : each.density > best.density)) best = each;
        }
        return best == null ? null : best.address;
    }

    private static List<Candidate> candidates(@Nullable String srcset, @Nullable String sizes, MediaQuery.Screen screen) {
        List<Candidate> out = new ArrayList<>();
        if (srcset == null) return out;
        int at = 0;
        while (at < srcset.length()) {
            while (at < srcset.length() && (srcset.charAt(at) == ',' || Character.isWhitespace(srcset.charAt(at)))) at++;
            int end = at;
            while (end < srcset.length() && !Character.isWhitespace(srcset.charAt(end))) end++;
            String address = srcset.substring(at, end);
            if (address.isEmpty()) break;
            at = end;
            float density = 1f;
            if (address.endsWith(",")) {
                while (address.endsWith(",")) address = address.substring(0, address.length() - 1);
            } else {
                int comma = srcset.indexOf(',', at);
                String says = srcset.substring(at, comma < 0 ? srcset.length() : comma).trim();
                at = comma < 0 ? srcset.length() : comma + 1;
                density = density(says, sizes, screen);
            }
            if (density > 0f) out.add(new Candidate(address, density));
        }
        return out;
    }

    private static float density(String says, @Nullable String sizes, MediaQuery.Screen screen) {
        if (says.isEmpty()) return 1f;
        try {
            float number = Float.parseFloat(says.substring(0, says.length() - 1));
            return says.endsWith("x") ? number : says.endsWith("w") ? number / width(sizes, screen) : 0f;
        } catch (NumberFormatException wrong) {
            return 0f;
        }
    }

    private static float width(@Nullable String sizes, MediaQuery.Screen screen) {
        for (String each : sizes == null ? new String[0] : sizes.split(",")) {
            int cut = each.trim().lastIndexOf(' ');
            String media = cut < 0 ? "" : each.trim().substring(0, cut);
            Matcher length = VIEWPORT.matcher(each.trim().substring(cut + 1));
            if (!length.matches() || !media.isEmpty() && !MediaQuery.holds(media, screen)) continue;
            float value = Float.parseFloat(length.group(1));
            return Math.max(1f, length.group(2).equals("vw") ? value * screen.width() / 100f : value);
        }
        return Math.max(1f, screen.width());
    }
}
