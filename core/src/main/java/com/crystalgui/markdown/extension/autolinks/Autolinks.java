package com.crystalgui.markdown.extension.autolinks;

import com.crystalgui.markdown.node.AbstractVisitor;
import com.crystalgui.markdown.node.Code;
import com.crystalgui.markdown.node.HtmlInline;
import com.crystalgui.markdown.node.Image;
import com.crystalgui.markdown.node.Link;
import com.crystalgui.markdown.node.Node;
import com.crystalgui.markdown.node.SourceSpan;
import com.crystalgui.markdown.node.Text;
import com.crystalgui.markdown.parser.PostProcessor;
import com.crystalgui.markdown.text.Characters;

import java.util.List;

/**
 * Makes links of the addresses in a text: {@code https://crystalgui.dev}, {@code www.crystalgui.dev} and
 * {@code wolf@crystalgui.dev}. A port of cmark-gfm's {@code extensions/autolink.c} (BSD-2-Clause, Copyright (c) 2014 John
 * MacFarlane, Copyright (c) GitHub, Inc.), which is how GitHub finds them.
 */
public final class Autolinks implements PostProcessor {

    /** A link in a text, and the address it is to. */
    private record Found(int from, int to, String address) {
    }

    @Override
    public Node process(Node document) {
        document.accept(new AbstractVisitor() {
            @Override
            public void visit(Link link) {
            }

            @Override
            public void visit(Image image) {
            }

            @Override
            public void visit(Text text) {
                split(text);
            }
        });
        return document;
    }

    private static void split(Text text) {
        String all = text.getLiteral();
        boolean open = !(text.getPrevious() instanceof Code || text.getPrevious() instanceof Link || text.getPrevious() instanceof HtmlInline);
        int done = 0;
        Node last = text;
        for (Found found = next(all, 0, open); found != null; found = next(all, done, open)) {
            if (found.from > done) last = after(last, piece(text, done, found.from));
            Text words = piece(text, found.from, found.to);
            Link link = new Link(found.address, null);
            link.appendChild(words);
            link.setSourceSpans(words.getSourceSpans());
            last = after(last, link);
            done = found.to;
        }
        if (done == 0) return;
        if (done < all.length()) after(last, piece(text, done, all.length()));
        text.unlink();
    }

    private static Node after(Node last, Node next) {
        last.insertAfter(next);
        return next;
    }

    private static Text piece(Text of, int from, int to) {
        Text piece = new Text(of.getLiteral().substring(from, to));
        List<SourceSpan> spans = of.getSourceSpans();
        // One an entity or an escape shortened no longer lines up
        if (spans.size() == 1) {
            boolean same = spans.get(0).getLength() == of.getLiteral().length();
            piece.addSourceSpan(same ? spans.get(0).subSpan(from, to) : spans.get(0));
        }
        return piece;
    }

    private static Found next(String text, int from, boolean open) {
        for (int at = from; at < text.length(); at++) {
            Found found = switch (text.charAt(at)) {
                case ':' -> url(text, at, from);
                case 'w' -> www(text, at, open);
                case '@' -> email(text, at, from);
                default -> null;
            };
            if (found != null) return found;
        }
        return null;
    }

    private static Found www(String text, int at, boolean open) {
        if (!text.startsWith("www.", at)) return null;
        if (at == 0 ? !open : "*_~(".indexOf(text.charAt(at - 1)) < 0 && !space(text.charAt(at - 1))) return null;
        int end = domain(text, at, false);
        if (end < 0) return null;
        end = trimmed(text, at, word(text, end));
        return end <= at ? null : new Found(at, end, "http://" + text.substring(at, end));
    }

    private static Found url(String text, int at, int from) {
        if (!text.startsWith("://", at)) return null;
        int start = at;
        while (start > from && letter(text.charAt(start - 1))) start--;
        String scheme = text.substring(start, at);
        boolean known = scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https") || scheme.equalsIgnoreCase("ftp");
        if (!known || at + 3 >= text.length() || !host(text, at + 3)) return null;
        int end = domain(text, at + 3, true);
        if (end < 0) return null;
        end = trimmed(text, at, word(text, end));
        return end <= at + 3 ? null : new Found(start, end, text.substring(start, end));
    }

    private static Found email(String text, int at, int from) {
        int start = at;
        String scheme = "mailto:";
        while (start > from) {
            char c = text.charAt(start - 1);
            if (alphanumeric(c) || ".+-_".indexOf(c) >= 0) {
                start--;
            } else {
                for (String named : new String[] {"mailto:", "xmpp:"}) {
                    int before = start - named.length();
                    if (c != ':' || before < from || !text.startsWith(named, before)) continue;
                    if (before > from && alphanumeric(text.charAt(before - 1))) continue;
                    start = before;
                    scheme = "";
                    break;
                }
                break;
            }
        }
        if (start == at) return null;
        boolean xmpp = text.startsWith("xmpp:", start);
        int end = at + 1, dots = 0;
        for (; end < text.length(); end++) {
            char c = text.charAt(end);
            if (alphanumeric(c)) continue;
            if (c == '@') return null;
            if (c == '.' && end + 1 < text.length() && alphanumeric(text.charAt(end + 1))) dots++;
            else if (!(c == '/' && xmpp) && c != '-' && c != '_') break;
        }
        char last = text.charAt(end - 1);
        if (end - at < 2 || dots == 0 || !letter(last) && last != '.') return null;
        end = trimmed(text, at, end);
        return end <= at ? null : new Found(start, end, scheme + text.substring(start, end));
    }

    /** Where the host name at {@code at} ends, or -1 for none: an underscore in its last two parts is no host's. */
    private static int domain(String text, int at, boolean single) {
        int dots = 0, before = 0, here = 0, end = at + 1;
        for (; end < text.length() - 1; end++) {
            char c = text.charAt(end);
            if (c == '_') {
                here++;
            } else if (c == '.') {
                before = here;
                here = 0;
                dots++;
            } else if (c != '-' && !host(text, end)) {
                break;
            }
        }
        if ((before > 0 || here > 0) && dots <= 10) return -1;
        return single || dots > 0 ? Math.min(end, text.length()) : -1;
    }

    private static int word(String text, int end) {
        while (end < text.length() && !space(text.charAt(end)) && text.charAt(end) != '<') end++;
        return end;
    }

    /** {@code end} without the punctuation that ends a sentence, or a bracket that was open before the link. */
    private static int trimmed(String text, int from, int end) {
        int opening = 0, closing = 0;
        for (int i = from; i < end; i++) {
            char c = text.charAt(i);
            if (c == '<') {
                end = i;
                break;
            }
            if (c == '(') opening++;
            else if (c == ')') closing++;
        }
        while (end > from) {
            char c = text.charAt(end - 1);
            if (c == ')') {
                if (closing <= opening) return end;
                closing--;
                end--;
            } else if (c == ';') {
                int name = end - 2;
                while (name > from && letter(text.charAt(name))) name--;
                end = name >= from && name < end - 2 && text.charAt(name) == '&' ? name : end - 1;
            } else if ("?!.,:*_~'\"".indexOf(c) >= 0) {
                end--;
            } else {
                return end;
            }
        }
        return end;
    }

    private static boolean host(String text, int at) {
        int point = text.codePointAt(at);
        // An emoji can be a host; CommonMark counts symbols as punctuation, and GitHub's links don't
        return !Character.isWhitespace(point) && (point > 127 && Character.getType(point) >= Character.MATH_SYMBOL
                && Character.getType(point) <= Character.OTHER_SYMBOL || !Characters.isPunctuationCodePoint(point));
    }

    private static boolean space(char c) {
        return c == ' ' || c >= '\t' && c <= '\r';
    }

    private static boolean letter(char c) {
        return (c | 0x20) >= 'a' && (c | 0x20) <= 'z';
    }

    private static boolean alphanumeric(char c) {
        return letter(c) || c >= '0' && c <= '9';
    }
}
