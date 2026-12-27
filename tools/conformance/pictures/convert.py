"""A test's page, as Chrome parsed it, written as the picture scene reads it: one stylesheet and an element tree.

Sheets are joined in document order with @import inlined; url()s of files become wpt: assets; a style attribute becomes
a rule that outranks the sheets. White space is collapsed where Chrome says it collapses, since this engine keeps it.
"""
import base64
import re
import urllib.parse

INLINE = {"span", "a", "b", "i", "em", "strong", "code", "sup", "sub", "br", "small", "big", "abbr", "font", "u", "s",
          "label", "q", "cite", "var", "kbd", "samp", "mark", "time", "nobr", "bdi", "bdo", "dfn", "ins", "del", "tt"}
HIDDEN = {"head", "style", "title", "meta", "link", "script", "template", "base"}

# Run in the page once it has loaded: the tree as Chrome parsed it, linked sheets fetched, scripts dropped.
# p marks an element whose white space Chrome keeps.
DUMP = """(function(){
var walk=function(n){if(n.nodeType===3)return n.data;if(n.nodeType!==1)return null;var t=n.localName;if(t==='script')return null;
var a={};for(var i=0;i<n.attributes.length;i++)a[n.attributes[i].name]=n.attributes[i].value;var o={t:t,a:a,c:[]};
if(/preserve|break-spaces/.test(getComputedStyle(n).whiteSpaceCollapse||''))o.p=1;
if(t==='style')o.s=n.textContent;
else if(t==='link'&&/(^| )stylesheet( |$)/i.test(a.rel||'')){try{var q=new XMLHttpRequest();q.open('GET',n.href,false);q.send();
o.s=q.status<400?q.responseText:'';o.base=n.href}catch(e){o.s=''}}
else for(var k=0;k<n.childNodes.length;k++){var r=walk(n.childNodes[k]);if(r!==null)o.c.push(r)}return o};
return walk(document.documentElement)})()"""


def resolve(root, base, url):
    """The file a url names, from the folder of what wrote it; None for anything that is not one."""
    url = url.split("#")[0].split("?")[0]
    if url.startswith("http://127.0.0.1"):
        url = urllib.parse.urlsplit(url).path
    if not url or re.match(r"[a-z][a-z0-9+.-]*:", url, re.I):
        return None
    path = (root / url.lstrip("/")) if url.startswith("/") else (base / url)
    path = path.resolve()
    return path if path.is_file() and path.is_relative_to(root) else None


def sheet(root, css, base, depth=0):
    def imported(found):
        target = resolve(root, base, found.group(1) or found.group(2))
        if target is None or depth > 4:
            return ""
        inner = sheet(root, target.read_text(encoding="utf-8", errors="ignore"), target.parent, depth + 1)
        media = found.group(3).strip()
        return f"@media {media} {{\n{inner}\n}}" if media else inner

    css = re.sub(r"<!--|-->", "", css)
    css = re.sub(r"@import\s+(?:url\(\s*[\"']?([^\"')]+)[\"']?\s*\)|[\"']([^\"']+)[\"'])([^;]*);", imported, css)

    def inlined(found):
        target = resolve(root, base, found.group(2).strip())
        # A file of the tests, mounted as the asset namespace `wpt`, as a game reads one of its own
        return found.group(0) if target is None else f'url("wpt:{target.relative_to(root).as_posix()}")'

    css = re.sub(r"url\(\s*([\"']?)([^\"')]*)\1\s*\)", inlined, css)
    return re.sub(r":root\b", "html", css)


def encoded(text):
    return base64.b64encode(text.encode("utf-8", "replace")).decode()


def lines(node, depth, out):
    """`E depth tag`, then its `A name value`s, then its children; `T depth text`. Names plain, values base64."""
    if isinstance(node, str):
        out.append(f"T\t{depth}\t{encoded(node)}")
        return
    out.append(f"E\t{depth}\t{node['t']}")
    for name, value in node["a"].items():
        out.append(f"A\t{name}\t{encoded(value)}")
    for child in node["c"]:
        lines(child, depth + 1, out)


def convert(root, path, tree):
    """The text of a test's tree file, from DUMP's answer for the page at `path` under `root`."""
    base = (root / path).parent
    sheets, inline = [], []

    def build(node):
        tag, attrs = node["t"], node.get("a", {})
        if tag in HIDDEN:
            if "s" in node and attrs.get("type", "text/css").strip().lower() in ("", "text/css"):
                where = base
                if node.get("base"):
                    where = (root / urllib.parse.urlsplit(node["base"]).path.lstrip("/")).parent
                css = sheet(root, node["s"], where)
                media = attrs.get("media", "").strip()
                if "alternate" not in attrs.get("rel", "").lower():
                    sheets.append(f"@media {media} {{\n{css}\n}}" if media else css)
            for child in node.get("c", []):
                if isinstance(child, dict):
                    build(child)
            return None
        out = {"t": tag, "a": dict(attrs), "c": []}
        if attrs.get("style", "").strip():
            out["a"]["data-wpt"] = str(len(inline) + 1)
            inline.append(f'[data-wpt="{len(inline) + 1}"]:not(#z#z#z#z#z#z) {{ {sheet(root, attrs["style"], base)} }}')
        kept = bool(node.get("p"))
        kids = node.get("c", [])
        flows = any(isinstance(c, dict) and c["t"] in INLINE for c in kids)
        for at, child in enumerate(kids):
            if not isinstance(child, str):
                made = build(child)
                if made is not None:
                    out["c"].append(made)
                continue
            text = child
            if not kept:
                text = re.sub(r"[ \t\r\n\f]+", " ", child)
                # Among inline elements a space between words is kept; at the block's own edges it is not. Only spaces:
                # a no-break space is text
                if not flows:
                    text = text.strip(" ")
                if at == 0 and tag not in INLINE:
                    text = text.lstrip(" ")
                if at == len(kids) - 1 and tag not in INLINE:
                    text = text.rstrip(" ")
                # A space alone between two elements goes inside the one before: a text of its own is counted by
                # :nth-child, which a text node on the web is not
                if text == " " and out["c"] and isinstance(out["c"][-1], dict):
                    last = out["c"][-1]
                    if last["c"] and isinstance(last["c"][-1], str):
                        last["c"][-1] += " "
                        continue
            if text and (kept or text.strip(" ")):
                out["c"].append(text)
        return out

    body = build(tree)
    text = [f"S\t{encoded(chr(10).join(sheets) + chr(10) + chr(10).join(inline))}"]
    lines(body, 0, text)
    return "\n".join(text) + "\n"
