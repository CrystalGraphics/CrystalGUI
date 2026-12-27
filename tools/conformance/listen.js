// Appended to each of the tests' own *-testcommon.js files: wraps the helpers it defines, so each call is written down as a
// case. The helper itself still runs, unchanged.
(function () {
  if (!window.listening) return;
  const plain = value => value === undefined ? null : value;
  // What a value should be written back as: itself, where the test doesn't say
  const or = (expect, value) => expect === undefined || expect === null || expect === '' ? value : expect;
  const wrap = (name, describe, after) => {
    const real = window[name];
    if (typeof real !== 'function' || real.listened) return;
    window[name] = function (...given) {
      return listening.play(describe(...given), () => real.apply(this, given), after);
    };
    window[name].listened = true;
  };
  // One answer for the case: whether every test in it passed in this browser
  const verdict = done => {
    done.chrome = done.tests.length > 0 && done.tests.every(t => t.pass);
    delete done.tests;
  };
  const target = () => document.getElementById('target') || document.createElement('div');

  wrap('test_valid_value', (property, value, serialized) => ({ kind: 'valid', property, value, expect: or(serialized, value) }), done => {
    verdict(done);
    const e = target();
    e.style[done.property] = '';
    e.style[done.property] = done.value;
    done.is = e.style.getPropertyValue(done.property);
  });
  wrap('test_invalid_value', (property, value) => ({ kind: 'invalid', property, value }), verdict);
  // What the page's script had set inline by now: the target's own, but for the property under test, its ancestors'
  // together, the root's first so a closer one wins, and those of the elements in it that have an id, as rules
  // A value naming currentcolor also takes the target's colour, which a rule of the page's may have given it
  const styled = (property, value) => {
    const e = document.getElementById('target');
    if (!e || !e.style) return {};
    const own = document.createElement('div').style;
    own.cssText = e.style.cssText;
    own[property] = '';
    if (property !== 'color' && /currentcolor/i.test(value) && !own.color) own.color = getComputedStyle(e).color;
    let above = '';
    for (let each = e.parentElement; each; each = each.parentElement) {
      if (each.style && each.style.cssText) above = each.style.cssText + ' ' + above;
    }
    const inside = [...e.querySelectorAll('[id][style]')].filter(each => each.style.cssText)
      .map(each => `:is(#${CSS.escape(each.id)}, #no#no#no) { ${each.style.cssText} }`).join(' ');
    return { ...(own.cssText ? { on: own.cssText } : {}), ...(above ? { above: above.trim() } : {}),
      ...(inside ? { inside } : {}) };
  };
  // `close`: the page compares with a tolerance of its own
  wrap('test_computed_value', (property, value, computed, title, options) =>
    ({ kind: 'computed', property, value, expect: or(computed, value), ...styled(property, value),
      ...(options && options.comparisonFunction ? { close: true } : {}) }), done => {
    verdict(done);
    const e = document.getElementById('target');
    if (!e) return;
    e.style[done.property] = '';
    e.style[done.property] = done.value;
    done.is = plain(getComputedStyle(e)[done.property]);
  });
  wrap('test_pseudo_computed_value', (pseudo, property, value, computed) =>
    ({ kind: 'computed', pseudo, property, value, expect: or(computed, value) }), verdict);
  wrap('test_shorthand_value', (property, value, longhands) => ({ kind: 'shorthand', property, value, expect: longhands }), verdict);
  wrap('test_valid_forgiving_selector', (selector, expect) => ({ kind: 'forgiving-selector', value: selector, expect: or(expect, selector) }), verdict);
  wrap('test_valid_selector', (selector, expect) => ({ kind: 'valid-selector', value: selector, expect: or(expect, selector) }), verdict);
  wrap('test_invalid_selector', selector => ({ kind: 'invalid-selector', value: selector }), verdict);
  wrap('test_valid_rule', (rule, expect) => ({ kind: 'valid-rule', value: rule, expect: or(expect, rule) }), verdict);
  wrap('test_invalid_rule', rule => ({ kind: 'invalid-rule', value: rule }), verdict);
  wrap('test_keyframes_name_valid', name => ({ kind: 'valid-rule', value: `@keyframes ${name} {}` }), verdict);
  wrap('test_keyframes_name_invalid', name => ({ kind: 'invalid-rule', value: `@keyframes ${name} {}` }), verdict);
  wrap('assert_inherited', (property, initial, other) => ({ kind: 'inherited', property, expect: plain(initial), value: other }), verdict);
  wrap('assert_not_inherited', (property, initial, other) => ({ kind: 'not-inherited', property, expect: plain(initial), value: other }), verdict);

  // ── Movement ──
  // What the page's script changes about the whole page while it plays: a class on the root, a style element of its own
  const written_styles = new Set(document.querySelectorAll('style'));
  const around = () => {
    const root = document.documentElement.className;
    const sheet = [...document.querySelectorAll('style')].filter(each => !written_styles.has(each))
      // Without the helpers' own keyframes, which they add one of for every check
      .map(each => each.textContent.replace(/@keyframes animation\d+ \{(?:[^{}]*\{[^{}]*\})*[^{}]*\}/g, '').trim())
      .filter(each => each).join('\n');
    return { ...(root ? { root } : {}), ...(sheet ? { sheet } : {}) };
  };
  const WAYS = {
    'CSS Transitions': 'transition',
    'CSS Transitions with transition: all': 'transition-all',
    'CSS Transitions with transition-behavior:allow-discrete': 'transition-discrete',
    'CSS Transitions with transition-property:all and transition-behavor:allow-discrete': 'transition-all-discrete',
    'CSS Animations': 'animation',
    'Web Animations': 'animate',
  };
  const keyframe = value => value === window.neutralKeyframe ? { neutral: true } : plain(value);
  const written = options => Object.fromEntries(Object.entries(options)
    .filter(([name]) => name !== 'comparisonFunction').map(([name, value]) => [name, keyframe(value)]));
  // Each check: when, what it should be, what the browser had, and the ways of animating it that passed and failed
  const checks = done => {
    const found = new Map();
    for (const t of done.tests) {
      const m = /^(?:Compositing )?(.*?): property <[\s\S]*? at \((.*?)\) should be \[([\s\S]*)\](?: for <(.*)>)?$/.exec(t.name);
      if (!m) continue;
      const key = JSON.stringify([m[2], m[3], m[4]]);
      if (!found.has(key)) found.set(key, { at: +m[2], expect: m[3], ...(m[4] ? { property: m[4] } : {}), pass: [], fail: {} });
      const check = found.get(key), way = WAYS[m[1]] || m[1];
      if (t.pass) { check.pass.push(way); check.is = plain(t.actual); } else check.fail[way] = plain(t.actual);
    }
    done.checks = [...found.values()];
    for (const each of done.checks) if (!Object.keys(each.fail).length) delete each.fail;
    delete done.tests;
  };
  const same = (actual, expected) => assert_equals(normalizeValue(actual), normalizeValue(expected));
  for (const [name, kind] of [['test_interpolation', 'interpolation'], ['test_no_interpolation', 'no-interpolation'],
    ['test_not_animatable', 'not-animatable'], ['test_composition', 'composition']]) {
    const real = window[name];
    if (typeof real !== 'function' || real.listened) continue;
    window[name] = function (options, ...rest) {
      const compare = options.comparisonFunction || same;
      const listened = { ...options, comparisonFunction: (actual, expected) => { listening.saw(actual); compare(actual, expected); } };
      return listening.play({ kind, ...written(options), ...around(), ...(options.comparisonFunction ? { close: true } : {}) },
        () => real.call(this, listened, ...rest), checks);
    };
    window[name].listened = true;
  }
})();
