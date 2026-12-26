// Served in place of testharnessreport.js, so it runs in every page straight after the test library. The library itself is
// the real one: this only notes, for the case being played, whether each of its tests passes in this browser.
setup({ output: false });
(function () {
  const page = { cases: [] };
  let current = null, seen = null;
  const setting = () => {
    // What the page's cases are played in: its own CSS, and its elements
    const css = [...document.querySelectorAll('style')].map(e => e.textContent).join('\n').trim();
    const body = document.body ? document.body.cloneNode(true) : null;
    if (body) body.querySelectorAll('script, style').forEach(e => e.remove());
    const html = body ? body.innerHTML.trim() : '';
    if (css) page.css = css;
    if (html) page.body = html;
  };
  window.listening = {
    // Plays one case, noting the tests it runs. A case inside another is the outer one's.
    play(entry, run, after) {
      if (current) return run();
      if (!page.cases.length) setting();
      current = { ...entry, tests: [] };
      page.cases.push(current);
      try {
        return run();
      } finally {
        const done = current;
        current = null;
        if (after) after(done);
      }
    },
    // What the browser had, for a comparison about to be made
    saw(actual) { seen = actual; },
  };
  const real = window.test;
  window.test = function (body, name, ...rest) {
    if (!current) return real.call(this, body, name, ...rest);
    const into = current;
    return real.call(this, function (...given) {
      seen = null;
      const note = { name, pass: false };
      into.tests.push(note);
      try {
        const result = body.apply(this, given);
        note.pass = true;
        return result;
      } finally {
        if (seen !== null) note.actual = seen;
      }
    }, name, ...rest);
  };
  add_completion_callback(tests => {
    page.tests = tests.length;
    window.parent.postMessage({ page }, '*');
  });
})();
