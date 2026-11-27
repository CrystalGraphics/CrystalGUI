// The interest the balance earns a year at the rate typed, worked out with no round trip
function update() {
    var rate = Number(page.slot('rate', 'value')) || 0;
    page.set('interest', 'text', page.t('cguibank.interest', Math.round(page.number('gold') * rate / 100)));
}
page.on('rate', 'text', update);
page.watch('gold', update);
update();
