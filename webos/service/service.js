/* SPDX-License-Identifier: AGPL-3.0-or-later */
"use strict";
if (typeof Buffer.from !== "function" || Buffer.from === Uint8Array.from) {
    // starý webOS (LG 2016, Node 0.12) Buffer.from nezná
    Buffer.from = function (value, encoding) { return new Buffer(value, encoding); };
}
// Šest argumentů podporuje i Node 0.12 ve starších LG.
function sendBuffer(socket, buffer, port, address, callback) {
    socket.send(buffer, 0, buffer.length, port, address, callback);
}
var Service = require("webos-service");
var dgram = require("dgram");
var os = require("os");
var crypto = require("crypto");
var parse = require("./protocol").parse;
var service = new Service(require("./package.json").name);
require("./switch-input").register(service);
var subscriptions = {};
var socket = null;
var announceTimer = null;
var retryTimer = null;
var retryDelay = 1000;
var ready = false;
var storyPeer = null;
var receiverName = "LG PlayCaption";
var networkReady = false;
var announcement = null;
var sender = null;
var senderSeen = 0;
var rejectedAt = 0;

// Toast režim: na TV, které neudrží web-overlay přes externí HDMI (např. webOS 6 Lite),
// se titulek ukáže jako systémový toast – ten webOS kreslí i přes obraz z HDMI.
// Službu přitom drží naživu trvalá aktivita, takže poslouchá dál i po zavření UI appky.
var toastMode = false;
var keepActivity = null;      // rozpracovaná nebo běžící aktivita pro příjem bez UI
var lastToastId = null;
var toastGeneration = 0;
var lastToastText = "";
var lastToastAt = 0;
var toastStory = null;
var phoneToast = null;

function clearPhoneToast() {
    if (phoneToast && phoneToast.toastId && phoneToast.toastId === lastToastId) closeToast();
    phoneToast = null;
}

// PCF1 je opakovaný snímek celého chatu. Dočtené zprávy při doplnění překladu neopakuj.
function showPhoneToast(packet, now) {
    var phone = packet.phone;
    if (!phone) { clearPhoneToast(); return; }
    if (!phoneToast || phoneToast.title !== phone.title) {
        clearPhoneToast();
        phoneToast = {title:phone.title, rows:[], nextAt:0};
    }
    var panel = phoneToast;
    if (panel.id !== packet.id) {
        var old = panel.rows.slice();
        panel.rows = [];
        phone.items.forEach(function (item) {
            if (["o","j","k","v"].indexOf(item.type) < 0) return;
            var text = [item.name, item.text, item.place].filter(Boolean).join(" · ").trim();
            if (!text) return;
            var i = old.map(function (row) { return row.text; }).indexOf(text);
            panel.rows.push(i < 0 ? {text:text, pages:storyPages(text), index:0} : old.splice(i, 1)[0]);
        });
        panel.id = packet.id;
    }
    if (now < panel.nextAt) return;
    if (toastStory && !toastStory.paused && toastStory.index < toastStory.pages.length && now - toastStory.lastSeen < 5000) return;
    var row = panel.rows.find(function (r) { return r.index < r.pages.length; });
    if (!row) return;
    var attempt = {};
    panel.attempt = attempt;
    panel.nextAt = now + 5000;
    var text = row.pages[row.index];
    requestToast(text, function (ok, id) {
        if (phoneToast !== panel || panel.attempt !== attempt || panel.rows.indexOf(row) < 0) return false;
        if (ok) { row.index++; panel.toastId = id; }
        panel.nextAt = Date.now() + (ok ? Math.max(2000, text.length * 70) : 1000);
        return ok;
    });
}

function showToast(text) {
    text = String(text == null ? "" : text).replace(/\s+/g, " ").trim().slice(0, 200);
    var now = Date.now();
    // stejný text do 4 s neopakuj (OCR posílá tutéž repliku z více snímků)
    if (!text || (text === lastToastText && now - lastToastAt < 4000)) return;
    lastToastText = text;
    lastToastAt = now;
    requestToast(text);
}

function closeToast() {
    toastGeneration++;
    if (lastToastId) {
        try { service.call("luna://com.webos.notification/closeToast", { toastId: lastToastId }, function () {}); } catch (error) {}
        lastToastId = null;
    }
}

function requestToast(text, accepted) {
    closeToast();
    var generation = toastGeneration;
    try {
        service.call("luna://com.webos.notification/createToast", { message: text }, function (reply) {
            var result = reply && reply.payload;
            var ok = !!result && result.returnValue === true;
            if (generation !== toastGeneration) {
                if (ok && result.toastId) {
                    try { service.call("luna://com.webos.notification/closeToast", { toastId: result.toastId }, function () {}); } catch (error) {}
                }
                return;
            }
            if (accepted && !accepted(ok, result && result.toastId)) return;
            if (ok && result.toastId) lastToastId = result.toastId;
        });
    } catch (error) { if (accepted) accepted(false); }
}

// Systémový toast pojme omezený text. Posílej krátké stránky bez dělení znaků v páru.
function storyPages(text) {
    return text.match(/\S+/g)
        .reduce(function (pages, word) {
            var i = pages.length - 1;
            if (i >= 0 && pages[i].length + 1 + word.length <= 64) pages[i] += " " + word;
            else while (word.length) {
                var end = Math.min(word.length, 64);
                if (end < word.length && /[\uD800-\uDBFF]/.test(word.charAt(end - 1))) end--;
                pages.push(word.slice(0, end)); word = word.slice(end);
            }
            return pages;
        }, []);
}

function toastStoryState(packet, now) {
    var page = toastStory;
    if (!page || page.id !== packet.id) {
        if (page) {
            var old = page.id.split("."), next = packet.id.split(".");
            if (old[0] === next[0]) {
                for (var n = 1; n < 4; n++) {
                    if (+next[n] < +old[n]) return null;
                    if (+next[n] > +old[n]) break;
                }
            }
            closeToast();
        }
        page = toastStory = {id:packet.id, pages:packet.text.trim() ? storyPages(packet.text) : [],
            index:0, until:0, retryAt:0, pending:null, lastSeen:now};
    }
    if (page.index === page.pages.length) return "done";
    if (packet.paused || now - page.lastSeen > 5000) {
        if (page.until || page.pending) closeToast();
        page.until = 0; page.pending = null; page.retryAt = 0;
    }
    page.lastSeen = now;
    page.paused = packet.paused;
    if (packet.paused) return "reading";
    if (page.until && now >= page.until) {
        page.index++; page.until = 0; page.retryAt = 0;
        if (page.index === page.pages.length) return "done";
    }
    if (!page.until && now >= page.retryAt) {
        var text = page.pages[page.index], attempt = {};
        page.pending = attempt;
        page.retryAt = now + 5000; // Luna může přijít o odpověď; opakování posílá telefon.
        requestToast(text, function (ok) {
            if (toastStory !== page || page.pending !== attempt) return false;
            page.pending = null;
            if (ok) {
                var letters = text.replace(/[\uD800-\uDBFF][\uDC00-\uDFFF]/g, "_").length;
                var duration = packet.adjustableTiming ?
                    Math.ceil(Math.max(1500, Math.ceil(letters * 1000 / 18)) * packet.durationPercent * 80 / 10000) :
                    Math.max(1800, Math.ceil(letters * 1000 / 14));
                page.until = Date.now() + duration;
            } else page.retryAt = Date.now() + 1000;
            return ok;
        });
    }
    return page.until ? "reading" : null;
}

// Trvalá aktivita udrží službu (a UDP socket) naživu i bez otevřené UI appky.
function startKeepAlive() {
    if (keepActivity !== null) return;
    var activity = keepActivity = { id: null };
    try {
        service.activityManager.create("playcaption-toast-keepalive", function (value) {
            if (keepActivity === activity) activity.id = value;
            else if (value) {
                try { service.activityManager.complete(value, function () {}); } catch (error) {}
            }
        });
    } catch (error) { keepActivity = null; }
}
function stopKeepAlive() {
    var activity = keepActivity;
    keepActivity = null;
    if (activity && activity.id) {
        try { service.activityManager.complete(activity.id, function () {}); } catch (error) {}
    }
}

function notify(payload) {
    Object.keys(subscriptions).forEach(function (key) { subscriptions[key].respond(payload); });
}

function closeSocket() {
    if (retryTimer !== null) clearTimeout(retryTimer);
    retryTimer = null;
    clearInterval(announceTimer);
    announceTimer = null;
    ready = false;
    networkReady = false;
    announcement = null;
    storyPeer = null;
    var previous = socket;
    socket = null;
    if (previous) { try { previous.close(); } catch (error) {} }
}

function stop() {
    closeSocket();
    clearPhoneToast();
    toastStory = null;
    sender = null;
    senderSeen = 0;
    rejectedAt = 0;
    retryDelay = 1000;
}

function wantsReceiver() {
    return toastMode || Object.keys(subscriptions).length > 0;
}

function retry(error) {
    closeSocket();
    notify({ returnValue: false, errorText: "Příjem UDP selhal: " + (error.code || "UNKNOWN") });
    if (!wantsReceiver()) return;
    retryTimer = setTimeout(function () { retryTimer = null; start(); }, retryDelay);
    retryDelay = Math.min(retryDelay * 2, 15000);
}

function start() {
    if (socket || retryTimer !== null || !wantsReceiver()) return;
    var receiver;
    try { receiver = dgram.createSocket("udp4"); }
    catch (error) { retry(error); return; }
    socket = receiver;
    function announce() {
        if (socket !== receiver) return;
        // Po obnovení Wi-Fi/LAN se IP i broadcast mohou změnit bez restartu služby.
        var addresses = [];
        var identity = os.hostname();
        var interfaces = os.networkInterfaces();
        Object.keys(interfaces).forEach(function (name) {
            interfaces[name].forEach(function (iface) {
                if (iface.internal || iface.family !== "IPv4") return;
                identity += iface.mac;
                var ip = iface.address.split(".");
                var mask = iface.netmask.split(".");
                addresses.push(ip.map(function (part, i) { return Number(part) | (255 ^ Number(mask[i])); }).join("."));
            });
        });
        var id = crypto.createHash("sha256").update(identity).digest("hex").slice(0, 12);
        var name = "LG PlayCaption · " + id.toUpperCase();
        receiverName = name;
        networkReady = addresses.length > 0;
        announcement = Buffer.from("PLAYCAPTION_TV\tlg-" + id + "\t" + receiverName + "\t0", "utf8");
        // Stav je i heartbeat odběru Luna; ticho ve hře není výpadek služby.
        notify({ returnValue:true, ready:ready, networkReady:networkReady, name:receiverName });
        if (socket !== receiver) return;
        addresses.forEach(function (address) {
            sendBuffer(receiver, announcement, 41988, address, function (error) {
                if (error) console.error("PlayCaption discovery:", error.code);
            });
        });
    }
    receiver.on("error", function (error) {
        if (socket !== receiver) return;
        retry(error);
    });
    receiver.on("close", function () { if (socket === receiver) retry({ code: "CLOSED" }); });
    receiver.on("message", function (buffer, remote) {
        if (socket !== receiver) return;
        var query = buffer.length === 49 && /^PLAYCAPTION_FIND\t([a-f0-9]{32})$/.exec(buffer.toString("utf8"));
        if (query && ready && announcement) {
            sendBuffer(receiver, Buffer.concat([announcement, Buffer.from("\t" + query[1])]), remote.port, remote.address, function () {});
            return;
        }
        var packet = parse(buffer);
        var now = Date.now();
        if (!packet) return;
        // Starý Android mění UDP porty: do budoucího párování držíme zdroj podle IP.
        if (sender && sender !== remote.address && now - senderSeen < 5000) {
            if (!rejectedAt || now - rejectedAt >= 5000) {
                rejectedAt = now;
                notify({ returnValue: true, otherSender: true });
            }
            return;
        }
        if (packet.kind === "storyQuery") {
            sendBuffer(receiver, Buffer.from("PCA1\t" + packet.id + "\tready"), remote.port, remote.address, function () {});
            return;
        }
        if (sender !== remote.address) { clearPhoneToast(); storyPeer = null; toastStory = null; }
        sender = remote.address;
        senderSeen = now;
        if (packet.kind === "story") storyPeer = {id:packet.id,address:remote.address,port:remote.port};
        notify({ returnValue: true, packet: packet, source: remote.address });
        // Hybrid: když žije web-overlay (má odběratele), ukáže titulek on (hezký pruh).
        // Když overlay nežije (např. po přepnutí na HDMI na webOS Lite), nastoupí systémový toast.
        if (toastMode && Object.keys(subscriptions).length === 0) {
            if (packet.kind === "story") {
                var state = toastStoryState(packet, now);
                if (state) {
                    var ack = Buffer.from("PCA1\t" + packet.id + "\t" + state);
                    sendBuffer(receiver, ack, remote.port, remote.address, function () {});
                }
            } else if (packet.kind === "phone") {
                showPhoneToast(packet, now);
            } else if (packet.kind === "subtitle" && packet.text) {
                if (toastStory && toastStory.index < toastStory.pages.length) {
                    toastStory.until = 0; toastStory.pending = null; toastStory.retryAt = 0;
                }
                showToast(packet.text);
            }
        }
    });
    try { receiver.bind(41989, "0.0.0.0", function () {
        if (socket !== receiver) return;
        try {
            receiver.setBroadcast(true);
            ready = true;
            retryDelay = 1000;
            announce();
            if (socket === receiver) announceTimer = setInterval(announce, 2000);
        } catch (error) { if (socket === receiver) retry(error); }
    }); } catch (error) { if (socket === receiver) retry(error); }
}

service.register("listen", function (message) {
    if (!message.isSubscription) {
        message.respond({ returnValue: false, errorText: "Vyžadováno subscribe: true." });
        return;
    }
    toastStory = null;
    clearPhoneToast();
    closeToast();
    subscriptions[message.uniqueToken] = message;
    message.respond({ returnValue: true, ready: ready, networkReady: networkReady, name: receiverName });
    start();
}, function (message) {
    delete subscriptions[message.uniqueToken];
    // V toast režimu nech socket otevřený i bez UI appky (poslouchá dál přes HDMI).
    if (Object.keys(subscriptions).length === 0 && !toastMode) stop();
});

// Záložní oznámení povoluje výslovná volba v přijímači.
service.register("toastMode", function (message) {
    toastMode = !!message.payload && message.payload.on === true;
    if (toastMode) {
        start();
        startKeepAlive();
    } else {
        toastStory = null;
        clearPhoneToast();
        closeToast();
        lastToastText = "";
        stopKeepAlive();
        if (Object.keys(subscriptions).length === 0) stop();
    }
    message.respond({ returnValue: true, toastMode: toastMode, ready: ready });
});

service.register("storyAck", function (message) {
    var p = message.payload || {};
    if (!socket || !storyPeer || p.id !== storyPeer.id || ["reading", "done"].indexOf(p.state) < 0) {
        message.respond({returnValue:false}); return;
    }
    sendBuffer(socket, Buffer.from("PCA1\t" + p.id + "\t" + p.state), storyPeer.port, storyPeer.address, function (error) {
        message.respond({returnValue:!error});
    });
});
