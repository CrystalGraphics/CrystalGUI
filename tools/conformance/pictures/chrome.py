"""One headless Chrome with several tabs, driven over its DevTools protocol with the standard library alone.

    with Chrome(tabs=8) as chrome:
        chrome.each(pages, lambda tab, page: tab.open(base + page) and tab.picture())
"""
import base64
import itertools
import json
import os
import queue
import socket
import struct
import subprocess
import tempfile
import threading
import time
from pathlib import Path


class Lost(Exception):
    """A tab or Chrome stopped answering."""


class Socket:
    """As much of a WebSocket client as DevTools needs."""

    def __init__(self, port, path):
        self.sock = socket.create_connection(("127.0.0.1", port))
        key = base64.b64encode(os.urandom(16)).decode()
        self.sock.sendall((f"GET {path} HTTP/1.1\r\nHost: 127.0.0.1:{port}\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
                           f"Sec-WebSocket-Key: {key}\r\nSec-WebSocket-Version: 13\r\n\r\n").encode())
        self.file = self.sock.makefile("rb")
        if b"101" not in self.file.readline():
            raise Lost("Chrome refused the connection")
        while self.file.readline() not in (b"\r\n", b""):
            pass
        self.sending = threading.Lock()

    def send(self, text, kind=1):
        data = text.encode() if isinstance(text, str) else text
        size = len(data)
        head = bytes([0x80 | kind])
        head += bytes([0x80 | size]) if size < 126 else (
            bytes([0x80 | 126]) + struct.pack(">H", size) if size < 65536 else bytes([0x80 | 127]) + struct.pack(">Q", size))
        mask = os.urandom(4)
        repeated = (mask * (size // 4 + 1))[:size]
        masked = (int.from_bytes(data, "little") ^ int.from_bytes(repeated, "little")).to_bytes(size, "little")
        with self.sending:
            self.sock.sendall(head + mask + masked)

    def receive(self):
        parts = []
        while True:
            head = self.file.read(2)
            if len(head) < 2:
                raise Lost("Chrome closed the connection")
            last, kind, size = head[0] & 0x80, head[0] & 0x0F, head[1] & 0x7F
            if size == 126:
                size = struct.unpack(">H", self.file.read(2))[0]
            elif size == 127:
                size = struct.unpack(">Q", self.file.read(8))[0]
            data = self.file.read(size)
            if kind == 8:
                raise Lost("Chrome closed the connection")
            if kind == 9:
                self.send(data, 10)
                continue
            if kind == 10:
                continue
            parts.append(data)
            if last:
                return b"".join(parts)


class Tab:
    """One window of the Chrome, 800 by 600 at one device pixel to a CSS pixel, on white."""

    def __init__(self, chrome, width, height):
        self.chrome = chrome
        self.target = chrome.call("Target.createTarget", {"url": "about:blank", "newWindow": True})["targetId"]
        self.session = chrome.call("Target.attachToTarget", {"targetId": self.target, "flatten": True})["sessionId"]
        self.loaded = threading.Event()
        chrome.sessions[self.session] = self
        self.call("Page.enable")
        self.call("Emulation.setDeviceMetricsOverride", {"width": width, "height": height, "deviceScaleFactor": 1, "mobile": False})
        self.call("Emulation.setDefaultBackgroundColorOverride", {"color": {"r": 255, "g": 255, "b": 255, "a": 1}})
        self.call("Emulation.setScrollbarsHidden", {"hidden": True})

    def call(self, method, params=None, seconds=30):
        return self.chrome.call(method, params, self.session, seconds)

    def event(self, method, params):
        if method == "Page.loadEventFired":
            self.loaded.set()
        elif method == "Page.javascriptDialogOpening":
            self.chrome.post("Page.handleJavaScriptDialog", {"accept": True}, self.session)

    def open(self, url, seconds=20):
        """Loads a page and waits for its load, its fonts and two frames after them."""
        self.loaded.clear()
        self.call("Page.navigate", {"url": url})
        if not self.loaded.wait(seconds):
            raise Lost("never loaded")
        self.value("document.fonts.ready.then(() => new Promise(r => requestAnimationFrame(() => requestAnimationFrame(r))))")

    def value(self, expression):
        answer = self.call("Runtime.evaluate", {"expression": expression, "awaitPromise": True, "returnByValue": True})
        if "exceptionDetails" in answer:
            raise Lost(answer["exceptionDetails"].get("text", "script failed"))
        return answer["result"].get("value")

    def picture(self):
        return base64.b64decode(self.call("Page.captureScreenshot", {"format": "png"})["data"])

    def close(self):
        self.chrome.sessions.pop(self.session, None)
        self.chrome.post("Target.closeTarget", {"targetId": self.target})


class Chrome:
    def __init__(self, browser, tabs=8, width=800, height=600):
        self.browser, self.tabs, self.size = browser, tabs, (width, height)
        self.ids, self.waiting, self.sessions = itertools.count(1), {}, {}

    def __enter__(self):
        self.profile = tempfile.TemporaryDirectory(ignore_cleanup_errors=True)
        folder = Path(self.profile.name)
        self.log = open(folder / "log.txt", "wb")
        self.process = subprocess.Popen(
            [self.browser, "--headless=new", "--no-first-run", f"--user-data-dir={folder / 'profile'}", "--force-device-scale-factor=1",
             # ClearType colours text's edges by the screen's subpixels, which no picture of ours has
             "--disable-lcd-text", "--hide-scrollbars", "--disable-background-timer-throttling", "--disable-renderer-backgrounding",
             "--disable-backgrounding-occluded-windows", "--remote-debugging-port=0", "about:blank"],
            stdout=self.log, stderr=self.log)
        port = folder / "profile" / "DevToolsActivePort"
        deadline = time.monotonic() + 30
        while not (port.is_file() and len(port.read_text().split()) == 2):
            if time.monotonic() > deadline or self.process.poll() is not None:
                self.__exit__()
                raise Lost("Chrome didn't start")
            time.sleep(0.05)
        number, path = port.read_text().split()
        self.socket = Socket(int(number), path)
        threading.Thread(target=self._read, daemon=True).start()
        return self

    def __exit__(self, *_):
        self.process.terminate()
        self.process.wait(20)
        self.log.close()
        self.profile.cleanup()

    def _read(self):
        try:
            while True:
                message = json.loads(self.socket.receive())
                if "id" in message:
                    slot = self.waiting.pop(message["id"], None)
                    if slot:
                        slot.put(message)
                else:
                    tab = self.sessions.get(message.get("sessionId"))
                    if tab:
                        tab.event(message["method"], message.get("params", {}))
        except (Lost, OSError, ValueError):
            for slot in list(self.waiting.values()):
                slot.put({"error": {"message": "Chrome is gone"}})

    def post(self, method, params=None, session=None):
        """Sends without waiting for the answer."""
        number = next(self.ids)
        message = {"id": number, "method": method, "params": params or {}}
        if session:
            message["sessionId"] = session
        self.socket.send(json.dumps(message))
        return number

    def call(self, method, params=None, session=None, seconds=30):
        number, slot = next(self.ids), queue.Queue()
        self.waiting[number] = slot
        message = {"id": number, "method": method, "params": params or {}}
        if session:
            message["sessionId"] = session
        self.socket.send(json.dumps(message))
        try:
            answer = slot.get(timeout=seconds)
        except queue.Empty:
            self.waiting.pop(number, None)
            raise Lost(f"no answer to {method}")
        if "error" in answer:
            raise Lost(answer["error"]["message"])
        return answer["result"]

    def each(self, items, visit, report=200):
        """Calls visit(tab, item) for every item, a tab a thread. An item that loses its tab gets a new one; returns those."""
        todo, lost, done = queue.Queue(), [], itertools.count(1)
        for item in items:
            todo.put(item)
        started = time.monotonic()

        def work():
            tab = None
            while True:
                try:
                    item = todo.get_nowait()
                except queue.Empty:
                    break
                try:
                    tab = tab or Tab(self, *self.size)
                    visit(tab, item)
                except (Lost, OSError) as failure:
                    lost.append((item, str(failure)))
                    if tab:
                        tab.close()
                    tab = None
                count = next(done)
                if count % report == 0:
                    print(f"  {count} of {len(items)} in {time.monotonic() - started:.0f} s", flush=True)
            if tab:
                tab.close()

        workers = [threading.Thread(target=work) for _ in range(self.tabs)]
        for worker in workers:
            worker.start()
        for worker in workers:
            worker.join()
        return lost
