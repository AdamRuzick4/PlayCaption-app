const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');

function setup() {
    let handler, activityCallback, completed = 0;
    const calls = [], replies = [], timers = new Map();
    let timerId = 0;
    const exports = {};
    vm.runInNewContext(fs.readFileSync(__dirname + '/service/switch-input.js', 'utf8'), {
        exports, setTimeout(fn) { timers.set(++timerId, fn); return timerId; }, clearTimeout(id) { timers.delete(id); }
    });
    exports.register({
        register(name, fn) { assert.equal(name, 'switchInput'); handler = fn; },
        call(uri, payload, fn) { calls.push({ uri, payload, fn }); },
        activityManager: {
            create(name, fn) { activityCallback = fn; },
            complete(activity) { assert.equal(activity.id, 1); completed++; }
        }
    });
    return {
        calls, replies, timers,
        request(id) { handler({ payload: { id }, respond: r => replies.push(r) }); },
        activity() { activityCallback({ id: 1 }); },
        get completed() { return completed; },
        respond(index, payload) { calls[index].fn({ payload }); }
    };
}

let s = setup();
s.request('com.webos.app.browser');
assert.equal(s.replies[0].returnValue, false);
assert.equal(s.calls.length, 0);
s = setup();
s.request('com.webos.app.hdmi4');
s.request('com.webos.app.hdmi2');
assert.match(s.replies[0].errorText, /probíhá/);
s.activity();
s.respond(0, { returnValue: true, devices: [{ appId: 'com.webos.app.hdmi4' }] });
assert.equal(s.calls[1].payload.id, 'com.webos.app.hdmi4');
s.respond(1, { returnValue: true });
assert.equal(s.calls[2].payload.id, 'cz.playcaption.overlaytest');
assert.equal(s.calls[2].payload.params.resumeOverlay, true);
s.respond(2, { returnValue: true });
assert.equal(s.replies.at(-1).returnValue, true);
assert.equal(s.completed, 1);
assert.equal(s.timers.size, 0);
s = setup();
s.request('com.webos.app.hdmi2'); s.activity();
s.respond(0, { returnValue: true, devices: [{ appId: 'com.webos.app.hdmi1' }] });
assert.equal(s.calls.length, 1);
assert.equal(s.replies[0].returnValue, false);
assert.equal(s.completed, 1);
s = setup();
s.request('com.webos.app.hdmi2'); s.activity();
s.respond(0, { returnValue: false, errorText: 'denied' });
assert.equal(s.replies[0].errorText, 'denied');
assert.equal(s.completed, 1);
s = setup();
s.request('com.webos.app.hdmi2');
[...s.timers.values()][0]();
s.activity();
assert.equal(s.calls.length, 0, 'Opožděná aktivita nesmí přepnout vstup po timeoutu.');
assert.equal(s.completed, 1);
assert.equal(s.replies.length, 1);

// UI načte skutečné vstupy, použije uloženou volbu a při obnovení neotevře menu.
const nodes = {};
for (const id of ['status', 'subtitle', 'hint', 'inputs', 'input-options', 'input-status', 'input-current', 'toast-fallback']) {
    nodes[id] = { style: {}, hidden: true, textContent: '', setAttribute(name, value) { this[name] = value; }, appendChild(button) { this.children.push(button); }, children: [], focus() { this.focused = true; } };
}
const bridges = [], listeners = {};
function Bridge() {
    bridges.push(this);
    this.call = (uri, payload) => { this.uri = uri; this.payload = JSON.parse(payload); };
    this.cancel = () => {};
}
const preferences = new Map([['playcaption-input', 'com.webos.app.hdmi4']]);
const toastCalls = () => bridges.filter(b => b.uri.endsWith('/toastMode')).map(b => b.payload.on);
const app = fs.readFileSync(__dirname + '/app/app.js', 'utf8');
function launch() {
    vm.runInNewContext(app, {
        document: {
            getElementById: id => nodes[id], addEventListener: (name, fn) => { listeners[name] = fn; },
            createElement: () => ({ focus() { this.focused = true; } })
        },
        window: { PalmSystem: { launchParams: '{}' }, close() {}, addEventListener() {} },
        localStorage: { getItem: key => preferences.get(key), setItem: (key, value) => preferences.set(key, value) },
        PalmServiceBridge: Bridge, Date, setInterval() { return 1; }, clearInterval() {}
    });
}
launch();
const list = bridges.find(b => b.uri.endsWith('/getAllInputStatus'));
list.onservicecallback(JSON.stringify({ returnValue: true, devices: [
    { appId: 'com.webos.app.hdmi2', port: 2, label: '<script>PS5</script>' },
    { appId: 'com.webos.app.hdmi4', port: 4, label: 'Xbox' }
] }));
const buttons = nodes['input-options'].children;
assert.equal(nodes.inputs.hidden, false);
assert.equal(buttons.length, 2);
assert.equal(buttons[1].focused, true);
assert.match(buttons[0].textContent, /<script>PS5<\/script>/, 'Název vstupu se vykresluje jako text.');
assert.deepEqual(toastCalls(), [false], 'Po aktualizaci je záloha vypnutá i se zapamatovaným HDMI.');
buttons[1].onclick();
assert.deepEqual(toastCalls(), [false], 'Výběr HDMI nesmí povolit oznámení.');
assert.equal(bridges.at(-1).payload.id, 'com.webos.app.hdmi4');
assert.equal(buttons[0].disabled, true);
bridges.at(-1).onservicecallback(JSON.stringify({ returnValue: false, errorText: 'denied' }));
assert.equal(nodes['input-status'].textContent, 'denied');
assert.equal(buttons[0].disabled, false);
listeners.webOSRelaunch({ detail: { resumeOverlay: true } });
assert.equal(nodes.inputs.hidden, true);
listeners.webOSRelaunch({ detail: {} });
bridges.at(-1).onservicecallback(JSON.stringify({ returnValue: true, devices: {} }));
assert.match(nodes['input-status'].textContent, /neposkytla/);
listeners.webOSRelaunch({ detail: {} });
bridges.at(-1).onservicecallback('null');
assert.match(nodes['input-status'].textContent, /neposkytla/);
listeners.webOSRelaunch({ detail: {} });
nodes['input-options'].children = [];
bridges.at(-1).onservicecallback(JSON.stringify({ returnValue: true, devices: [
    { appId: 'com.webos.app.hdmi1' }, { appId: 'com.webos.app.hdmi3', port: 99, label: 'Počítač' },
    { appId: 'com.webos.app.browser', port: 2 }
] }));
assert.deepEqual(nodes['input-options'].children.map(b => b.textContent), ['HDMI 1', 'HDMI 3 · Počítač']);
// Šipka od aktuálního obrazu dosáhne na přepínač i bez myši.
listeners.keydown({ keyCode: 40, preventDefault() {} });
listeners.keydown({ keyCode: 40, preventDefault() {} });
listeners.keydown({ keyCode: 40, preventDefault() {} });
const setting = nodes['toast-fallback'];
assert.equal(setting.focused, true);
setting.onclick();
assert.equal(setting['aria-pressed'], 'true');
assert.deepEqual(toastCalls(), [false, true]);
launch();
assert.equal(setting['aria-pressed'], 'true', 'Ruční volba přežije nové spuštění.');
assert.deepEqual(toastCalls(), [false, true, true]);
setting.onclick();
launch();
assert.equal(setting['aria-pressed'], 'false');
assert.deepEqual(toastCalls(), [false, true, true, false, false]);
console.log('OK: přepnutí HDMI, návrat překryvu, ruční záložní oznámení a uložení volby.');
