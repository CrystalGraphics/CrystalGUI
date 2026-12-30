// Runs in each page: turns it into what CrystalGUI has too (flex columns for blocks, a sized block for text), then records
// every element's own CSS and where the browser put it.
(function () {
  const KEEP = /^(display|position|top|left|right|bottom|width|height|(min|max)-(width|height)|(min-|max-)?(inline|block)-size|margin-.*|padding-.*|border-(top|left|right|bottom)-width|box-sizing|flex-(direction|wrap|grow|shrink|basis|line-count)|order|(row|column)-gap|(align|justify)-(items|self|content)|grid-.*|overflow-[xy]|direction|writing-mode|text-orientation|aspect-ratio|container-type|contain|float|clear|fit-tolerance)$/;
  const px = n => Math.round(n * 1000) / 1000;
  const all = () => [...document.body.querySelectorAll('*')].filter(e => !/^(SCRIPT|STYLE|LINK|BR|TITLE|META|TEMPLATE)$/.test(e.tagName));
  // In shrinking pages (flexbox's own tests) items keep their flex-shrink; elsewhere none shrinks, there or here
  window.record = function (shrinking) {
    const skip = [];
    document.querySelectorAll('body > p, script, br').forEach(e => e.remove());
    // Numbers from counter(), as text, which :nth-child() doesn't count
    const counters = {};
    for (const e of all()) {
      for (const [, name, by] of getComputedStyle(e).counterIncrement.matchAll(/([\w-]+) (-?\d+)/g)) {
        if (name !== 'list-item') counters[name] = (counters[name] || 0) + +by;
      }
      const from = /^counter\(([\w-]+)/.exec(getComputedStyle(e, '::before').content);
      if (from) e.prepend(String(counters[from[1]] || 0));
    }
    // Generated text and boxes, as real elements carrying their rules' declarations
    const generated = [];
    for (const e of all()) for (const pseudo of ['before', 'after']) {
      const content = getComputedStyle(e, `::${pseudo}`).content;
      if (!/^"[^"]*"$/.test(content)) continue;
      let css = '';
      for (const sheet of document.styleSheets) { try { for (const r of sheet.cssRules) {
        for (const s of (r.selectorText || '').split(',')) {
          const of = new RegExp(`::?${pseudo}\\s*$`);
          if (of.test(s) && e.matches(s.replace(of, '').replace(/(^|[\s>+~])\s*$/, '$1*'))) css += r.style.cssText;
        }
      } } catch (x) {} }
      const made = document.createElement('x-pseudo');
      made.style.cssText = css;
      made.textContent = content.slice(1, -1);
      generated.push([e, pseudo, made]);
    }
    document.head.insertAdjacentHTML('beforeend', '<style>*::before, *::after { content: none !important } '
      // An animation would be measured at whatever moment the recorder reached it
      + '* { animation: none !important; transition: none !important } '
      // A page taller than the window would be measured beside its scrollbar
      + 'html { scrollbar-width: none }</style>');
    for (const [e, pseudo, made] of generated) pseudo === 'before' ? e.prepend(made) : e.append(made);
    // Text: Ahem's shape, a square for each letter
    const walk = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT), texts = [];
    while (walk.nextNode()) texts.push(walk.currentNode);
    for (const t of texts) {
      const words = t.data.split(/[\s\u200b]+/).filter(w => w);
      if (t.parentElement.closest('style')) continue;
      if (!words.length) { t.remove(); continue; }
      const size = parseFloat(getComputedStyle(t.parentElement).fontSize), line = document.createElement('div');
      // Words that wrap: a row of blocks
      line.style.cssText = 'display:flex;flex-flow:row wrap;align-content:flex-start;align-items:flex-start';
      for (const w of words) {
        const word = document.createElement('div');
        // A vertical line's words run down it
        const [along, across] = getComputedStyle(t.parentElement).writingMode === 'horizontal-tb' ? ['width', 'height'] : ['inline-size', 'block-size'];
        word.style.cssText = `display:block;flex-shrink:0;${along}:${size * w.length}px;${across}:${size}px`;
        line.append(word);
      }
      t.replaceWith(line);
    }
    const old = new Map(all().map(e => [e, getComputedStyle(e).display]));
    // Floats only do anything among blocks, so a page with one keeps its blocks. CrystalGUI has both
    // Loose table parts in the body need it a block too, to stand in an anonymous table
    const flows = [...old.keys()].some(e => getComputedStyle(e).float !== 'none')
      || [...document.body.children].some(e => /^table-/.test(old.get(e)));
    for (const [e, d] of old) {
      const c = getComputedStyle(e);
      if (/^(FIELDSET|BUTTON|INPUT|SELECT|TEXTAREA|LEGEND|IFRAME|VIDEO)$/.test(e.tagName)) skip.push(e.tagName.toLowerCase());
      if (/scroll/.test(c.overflowX + c.overflowY + c.scrollbarGutter) || c.scrollbarGutter !== 'auto') skip.push('scrollbar');
      // `auto` lays out as `hidden` does until something overflows and a scrollbar takes room
      if (/auto/.test(c.overflowX + c.overflowY) && (e.scrollWidth > e.clientWidth || e.scrollHeight > e.clientHeight)) skip.push('overflow auto');
    }
    // A flow-root body, so no child's margin moves the whole page
    document.body.style.cssText = (flows ? 'display:flow-root'
      : 'display:flex;flex-direction:column;flex-wrap:nowrap;align-items:stretch') + ';margin:0;padding:0;width:800px;position:relative';
    for (const [e, d] of old) {
      const table = /table/.test(d);
      // A table is as wide as its content where a block around it, rewritten as a column, would stretch it
      if (/^inline/.test(d) || (table && /^(inline-)?table$/.test(d) && !/flex|grid/.test(old.get(e.parentElement) || '')))
        e.style.setProperty('align-self', 'flex-start', 'important');
      if (table) e.style.setProperty('display', d, 'important');
      else if (/grid-lanes/.test(d)) e.style.setProperty('display', 'grid-lanes', 'important');
      else if (/grid/.test(d)) e.style.setProperty('display', 'grid', 'important');
      else if (/flex/.test(d)) e.style.setProperty('display', 'flex', 'important');
      // No box of its own to rewrite: its children are its parent's
      else if (d === 'contents') continue;
      // A block holding loose rows or cells stays one, or no anonymous table is made round them
      else if (d === 'block' && [...e.children].some(k => /^table-/.test(old.get(k)))) e.style.setProperty('display', 'block', 'important');
      // A list item is a block here: its marker is drawing, not a box
      else if (d !== 'none' && flows) {
        e.style.setProperty('display', /^(flow-root|inline-block)$/.test(d) ? 'flow-root' : 'block', 'important');
        // An inline box took no width, and was as wide as its content
        if (d === 'inline') e.style.setProperty('inline-size', 'fit-content', 'important');
      } else if (d !== 'none') {
        e.style.setProperty('display', 'flex', 'important');
        e.style.setProperty('flex-direction', 'column', 'important');
        for (const p of ['align-items', 'justify-content', 'align-content', 'row-gap', 'column-gap']) e.style.setProperty(p, 'normal', 'important');
      }
      // What was in a block never shrank
      if (!shrinking || !/flex/.test(old.get(e.parentElement) || '')) e.style.setProperty('flex-shrink', '0', 'important');
    }
    const rules = [];
    for (const sheet of document.styleSheets) { try { for (const r of sheet.cssRules) if (r.style && r.selectorText) rules.push(r); } catch (x) {} }
    const weight = s => (s.match(/#/g) || []).length * 100 + (s.match(/[.\[:]/g) || []).length * 10 + (s.match(/(^|[\s>+~])[a-z]/gi) || []).length;
    const own = e => {
      const out = {}, root = parseFloat(getComputedStyle(document.documentElement).fontSize), em = parseFloat(getComputedStyle(e).fontSize);
      const vertical = getComputedStyle(e).writingMode !== 'horizontal-tb';
      // A `ch` is the width of this element's font's zero, and the font isn't recorded
      const ch = () => {
        const s = getComputedStyle(e), pen = document.createElement('canvas').getContext('2d');
        pen.font = `${s.fontStyle} ${s.fontWeight} ${s.fontSize} ${s.fontFamily}`;
        return pen.measureText('0').width;
      };
      const put = (style, important) => {
        for (const p of style) if (KEEP.test(p) && (style.getPropertyPriority(p) === 'important') === important) {
          const v = style.getPropertyValue(p);
          // A vertical element keeps its logical names: which side each is, the page under test decides
          // A var() means nothing without its custom property, which isn't recorded
          const said = v.includes('var(') ? getComputedStyle(e).getPropertyValue(p) : v;
          if (v) out[vertical ? p : p.replace('inline-size', 'width').replace('block-size', 'height')] = said.replace(/(-?[\d.]+)(rem|em|ch)\b/g, (m, n, unit) => px(n * (unit === 'em' ? em : unit === 'ch' ? ch() : root)) + 'px');
        }
      };
      const hits = [];
      rules.forEach((r, i) => { for (const s of r.selectorText.split(',')) { try { if (e.matches(s)) hits.push([weight(s), i, r]); } catch (x) {} } });
      hits.sort((a, b) => a[0] - b[0] || a[1] - b[1]);
      for (const important of [false, true]) { hits.forEach(h => put(h[2].style, important)); put(e.style, important); }
      const c = getComputedStyle(e);
      for (const side of ['top', 'right', 'bottom', 'left']) {
        out[`border-${side}-width`] = c[`border-${side}-width`];
      }
      // A lanes container's `normal` tolerance is its font's size, which only the browser's page knows
      if (/grid-lanes/.test(c.display)) out['fit-tolerance'] ||= em + 'px';
      // What the browser's own stylesheet gives a heading, a paragraph, a rule, a list or other block text
      if (/^(P|H[1-6]|HR|PRE|XMP|LISTING|UL|OL|DL|BLOCKQUOTE|FIGURE)$/.test(e.tagName)) for (const side of ['top', 'bottom']) out[`margin-${side}`] ||= c[`margin-${side}`];
      if (/^(BLOCKQUOTE|FIGURE)$/.test(e.tagName)) for (const side of ['left', 'right']) out[`margin-${side}`] ||= c[`margin-${side}`];
      // A rule is centred by its auto margins, which the computed style gives as lengths
      if (e.tagName === 'HR') for (const side of ['left', 'right']) out[`margin-${side}`] ||= 'auto';
      if (/^(UL|OL)$/.test(e.tagName)) for (const side of ['left', 'right']) out[`padding-${side}`] ||= c[`padding-${side}`];
      const logical = { 'block-start': 'top', 'block-end': 'bottom', 'inline-start': c.direction === 'rtl' ? 'right' : 'left',
        'inline-end': c.direction === 'rtl' ? 'left' : 'right' };
      for (const [from, to] of vertical ? [] : Object.entries(logical)) {
        for (const p of ['margin-', 'padding-']) {
          if (out[p + from]) { out[p + to] = out[p + from]; delete out[p + from]; }
        }
      }
      for (const p of Object.keys(out)) {
        // `normal` here overrides the parent's align-items or justify-items, so it isn't unset
        if (p !== 'display' && !(/^(align|justify)-self$/.test(p) && out[p] === 'normal') && !(/^overflow/.test(p) && out[p] === 'auto') && !(/^(margin|grid-template)/.test(p) && out[p] === 'auto') && /^(initial|unset|revert|normal|auto|none)$/.test(out[p]) || (out[p] === '0px' && /^(margin|padding|border)/.test(p))
          || (out[p] === '0' && /^flex/.test(p)) || (out[p] === 'row' && p === 'grid-auto-flow') || (out[p] === 'nowrap' && p === 'flex-wrap')) delete out[p];
      }
      if (shrinking && c.flexShrink !== '0') out['flex-shrink'] = c.flexShrink;
      // What the browser's own stylesheet and HTML's attributes give a table's parts
      if (/table/.test(old.get(e) || '')) {
        for (const p of ['box-sizing', 'border-spacing', 'border-collapse', 'table-layout', 'caption-side', 'empty-cells',
          'vertical-align', 'padding-top', 'padding-right', 'padding-bottom', 'padding-left']) {
          // Chrome answers padding in used pixels, which would replace a percentage a rule wrote
          if (!(p.startsWith('padding-') && /%/.test(out[p] || ''))) out[p] = c.getPropertyValue(p);
        }
      }
      // What the anonymous table round loose rows and cells inherits from the element holding them
      else if ([...e.children].some(k => /^table-/.test(old.get(k)))) {
        for (const p of ['border-spacing', 'border-collapse']) out[p] = c.getPropertyValue(p);
      }
      // Which lays a table out differently: a collapsed row or column takes no room
      if (c.visibility === 'collapse' && /table/.test(old.get(e) || '')) out.visibility = 'collapse';
      // The width and height attributes of a picture or a table's part are CSS no rule wrote
      if (/^(IMG|TABLE|TD|TH|COL|COLGROUP|TR)$/.test(e.tagName)) for (const side of ['width', 'height']) {
        const v = e.getAttribute(side);
        if (v && !out[side]) out[side] = /%$/.test(v) ? v : parseFloat(v) + 'px';
      }
      // Both attributes of a picture are also a ratio, which it keeps where its own size doesn't count
      if (/^(IMG|CANVAS)$/.test(e.tagName) && /^auto \d/.test(c.aspectRatio)) out['aspect-ratio'] ||= c.aspectRatio;
      // The dir attribute is a direction no rule wrote
      if (e.hasAttribute('dir')) out.direction ||= c.direction;
      return out;
    };
    const origin = document.body.getBoundingClientRect();
    const node = e => {
      const r = e.getBoundingClientRect(), css = own(e), c = getComputedStyle(e);
      const n = { css, box: [px(r.left - origin.left), px(r.top - origin.top), px(r.width), px(r.height)] };
      if (e.id) n.id = e.id;
      // How many columns and rows a cell or a column covers, which no stylesheet says. A rowspan of 0 reaches the end
      const spans = /^(TD|TH)$/.test(e.tagName) ? [e.colSpan, e.rowSpan || 65534] : /^COL(GROUP)?$/.test(e.tagName) ? [e.span, 1] : [1, 1];
      if (spans[0] > 1 || spans[1] > 1) n.spans = spans;
      // A picture's own size, which layout sizes it from
      if (e.tagName === 'IMG') n.natural = [e.naturalWidth, e.naturalHeight];
      else if (e.tagName === 'CANVAS') n.natural = [e.width, e.height];
      else if (e.tagName === 'svg') {
        const box = e.viewBox.baseVal, set = ['width', 'height'].map(a => parseFloat(e.getAttribute(a)));
        // With neither side of its own, a viewBox is a shape and no size
        if (!set.some(v => v >= 0) && box && box.width) n.viewBox = [box.width, box.height];
        else n.natural = set.every(v => v >= 0) ? set : box && box.width ? [box.width, box.height] : [300, 150];
      }
      if (/grid/.test(c.display)) n.tracks = [c.gridTemplateColumns, c.gridTemplateRows];
      // Its shapes are drawing, not boxes
      const kids = e.tagName === 'svg' ? [] : [...e.children].filter(k => !/^(SCRIPT|STYLE|LINK|BR|TEMPLATE|TITLE|META)$/.test(k.tagName)).map(node);
      if (kids.length) n.kids = kids;
      return n;
    };
    const kids = [...document.body.children].filter(k => !/^(SCRIPT|STYLE|LINK|BR|TEMPLATE|TITLE|META)$/.test(k.tagName)).map(node);
    // What body says of itself, past what's set on it here
    const body = own(document.body);
    for (const p of Object.keys(body)) if (/^(display|width|position|margin-.*|flex-.*|align-items|overflow-[xy])$/.test(p)) delete body[p];
    if (getComputedStyle(document.body).direction === 'rtl') body.direction = 'rtl';
    // The root may have said it, with no rule on body
    const mode = getComputedStyle(document.body).writingMode;
    if (mode !== 'horizontal-tb') body['writing-mode'] = mode;
    return { skip: [...new Set(skip)], flows, ...(Object.keys(body).length && { body }), kids };
  };
})();
