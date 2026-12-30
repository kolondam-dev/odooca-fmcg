"""Gateway khusus Home. Hanya loopback, tanpa endpoint command."""
from http.server import ThreadingHTTPServer
from pathlib import Path
import ssl
import sys
import threading
from uuid import UUID

from dev02a_tls import Handler

BOOT = "/api/v1/me/bootstrap"
SNAP = "/api/v1/sync/snapshot"
HOST = "127.0.0.1:18443"


class Home(Handler):
    def do_POST(self):
        self.forward({"/web/session/authenticate", "/web/session/destroy"})

    def do_PUT(self):
        # Capability acak per run. Perubahan fase ditolak bila urutan salah.
        with self.server.lock:
            transition = (self.server.mode, self.path)
            if (self.headers.get("Host") != HOST or self.headers.get("Transfer-Encoding")
                    or self.headers.get("Content-Length", "0") != "0"
                    or transition not in self.server.transitions):
                self.send_error(403)
                return
            self.server.mode = self.server.transitions[transition]
            self.record(self.server.mode)
        self.send_response(204)
        self.end_headers()

    def record(self, event):
        with self.server.trace.open("a", encoding="ascii") as stream:
            print(event, file=stream)

    def send_response(self, code, message=None):
        if self.command == "GET" and code == 200:
            with self.server.lock:
                if self.path == BOOT:
                    self.record("bootstrap")
                    if self.server.mode == "initial":
                        self.server.mode = "cold"
                elif self.path == SNAP:
                    self.record("snapshot")
        super().send_response(code, message)

    def do_GET(self):
        if self.path == SNAP and self.headers.get("Host") == HOST:
            with self.server.lock:
                mode = self.server.mode
                if mode in ("cold", "offline", "expired", "second"):
                    self.record("fault-" + mode)
            if mode in ("cold", "offline", "second"):
                # Putus semua percobaan, termasuk retry internal OkHttp.
                self.close_connection = True
                return
            if mode == "expired":
                self.send_error(401)
                return
        super().do_GET()


def serve(port, cert, key, run, trace):
    assert str(UUID(run)) == run
    ctx = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    ctx.load_cert_chain(cert, key)
    with ThreadingHTTPServer(("127.0.0.1", 18443), Home) as server:
        server.odoo_port = int(port)
        server.lock = threading.Lock()
        server.trace = Path(trace)
        server.mode = "initial"
        server.transitions = {
            (old, f"/home/{run}/{new}"): new
            for old, new in zip(("cold", "live", "offline", "expired", "second"),
                                ("live", "offline", "expired", "second", "finish"))
        }
        server.socket = ctx.wrap_socket(server.socket, server_side=True)
        server.serve_forever()


def verify(directory, run, slot, step):
    import re
    from xml.etree import ElementTree as ET

    root = Path(directory)
    cls = "com.kolondam.odooca.field.HomeFlowTest"
    method = "assignedOutletAfterLogin"
    raw = (root / "raw").read_text().splitlines()
    for key, values in {
        "INSTRUMENTATION_STATUS: class=": [cls, cls],
        "INSTRUMENTATION_STATUS: test=": [method, method],
        "INSTRUMENTATION_STATUS_CODE: ": ["1", "0"],
        "INSTRUMENTATION_CODE: ": ["-1"],
    }.items():
        if [line[len(key):] for line in raw if line.startswith(key)] != values:
            raise ValueError("invalid instrumentation status")
    if any(line.startswith(("INSTRUMENTATION_FAILED:", "INSTRUMENTATION_ABORTED:",
                            "INSTRUMENTATION_RESULT: shortMsg=")) for line in raw):
        raise ValueError("aborted")
    suite = ET.parse(root / "junit.xml").getroot()
    expected = {"uuid": run, "phase": slot, "tests": "1", "failures": "0", "skipped": "0"}
    if (suite.tag != "testsuite" or suite.attrib != expected or len(suite) != 1
            or suite[0].tag != "testcase" or suite[0].attrib != {"classname": cls, "name": method}
            or len(suite[0]) or any(t.strip() for t in suite.itertext())):
        raise ValueError("stale, skipped or failed test")
    cold = r"bootstrap (fault-cold )+live snapshot offline"
    restored = cold + r" (fault-offline )+expired fault-expired( fault-expired)*"
    other = restored + r" second bootstrap (fault-second )+finish snapshot"
    pattern = {"cold": cold, "restored": restored, "other": other}[step]
    if not re.fullmatch(pattern, " ".join((root / "events").read_text().splitlines())):
        raise ValueError("incomplete fault sequence")
    del suite.attrib["uuid"]
    print(ET.tostring(suite, encoding="unicode"))


if __name__ == "__main__":
    if sys.argv[1] == "verify":
        verify(*sys.argv[2:])
    else:
        serve(*sys.argv[1:])
