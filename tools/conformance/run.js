// The page the browser is opened at: loads the test pages in frames, several at a time, and hands back what each one heard.
(async function () {
  const { pages, seconds, together } = await (await fetch('/conformance/pages')).json();
  let next = 0;
  const one = path => new Promise(finish => {
    const frame = document.createElement('iframe');
    frame.style.cssText = 'width:800px;height:600px;border:0';
    let over = false;
    const end = page => {
      if (over) return;
      over = true;
      removeEventListener('message', heard);
      clearTimeout(timer);
      frame.remove();
      finish(page);
    };
    const heard = event => { if (event.source === frame.contentWindow && event.data && event.data.page) end(event.data.page); };
    const timer = setTimeout(() => end({ cases: [], late: true }), seconds * 1000);
    addEventListener('message', heard);
    frame.src = '/' + path;
    document.body.append(frame);
  });
  const worker = async () => {
    while (next < pages.length) {
      const path = pages[next++];
      const page = await one(path);
      await fetch('/conformance/heard', { method: 'POST', body: JSON.stringify({ path, page }) });
    }
  };
  await Promise.all(Array.from({ length: together }, worker));
  await fetch('/conformance/done', { method: 'POST' });
})();
