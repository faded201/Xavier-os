"""Stand-in for zonos3-server: same arguments, key check, routes and float32 44.1 kHz streaming. A sine, not speech."""
import json, math, os, struct, sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
args = sys.argv[1:]
model = args[0]
port = int(args[args.index("--port") + 1]); host = args[args.index("--host") + 1]
assert os.path.isfile(model), "backbone missing"
assert os.path.isfile(os.path.join(os.path.dirname(model), "zac-keep2.gguf")), "decoder missing"
token = os.environ["ZONOS3_ACCESS_TOKEN"]
KEYS = set(json.load(open(os.path.join(os.path.dirname(__file__), "generate_keys.json"))))
LOG = os.environ.get("FAKE_LOG", "/tmp/fake_zonos3_requests.jsonl")
print("zonos3: backend = CPU args=" + " ".join(args), flush=True)
class H(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    def log_message(self, *a): pass
    def ok_auth(self):
        if self.headers.get("Authorization") != "Bearer " + token:
            self.send_response(401); self.send_header("Content-Length", "0"); self.end_headers(); return False
        return True
    def do_GET(self):
        if not self.ok_auth(): return
        b = b'{"sample_rate":44100}'
        self.send_response(200); self.send_header("Content-Length", str(len(b))); self.end_headers(); self.wfile.write(b)
    def do_POST(self):
        if not self.ok_auth(): return
        n = self.headers.get("Content-Length")
        if n: raw = self.rfile.read(int(n))
        else:  # chunked
            raw = b""
            while True:
                size = int(self.rfile.readline().strip(), 16)
                if size == 0: self.rfile.readline(); break
                raw += self.rfile.read(size); self.rfile.readline()
        req = json.loads(raw)
        open(LOG, "a").write(json.dumps(req) + "\n")
        bad = set(req) - KEYS
        if bad or self.path != "/v2/generate" or req.get("text") == "FAIL":
            b = json.dumps({"detail": f"unknown fields {sorted(bad)}" if bad else "fail"}).encode()
            self.send_response(422 if bad else 400); self.send_header("Content-Length", str(len(b))); self.end_headers(); self.wfile.write(b); return
        if req.get("speaker_embedding_base64"):
            import base64; e = base64.b64decode(req["speaker_embedding_base64"]); assert e[:6] == b"\x93NUMPY"
        self.send_response(200); self.send_header("Transfer-Encoding", "chunked"); self.end_headers()
        total = 44100  # 1 s
        samples = struct.pack("<%df" % total, *[0.5 * math.sin(2 * math.pi * 220 * i / 44100) for i in range(total)])
        i = 0; sizes = [1, 3, 4094, 7, 8000]  # odd sizes split floats across chunks
        k = 0
        while i < len(samples):
            c = samples[i:i + sizes[k % len(sizes)]]; i += len(c); k += 1
            self.wfile.write(b"%x\r\n" % len(c) + c + b"\r\n")
        self.wfile.write(b"0\r\n\r\n")
ThreadingHTTPServer((host, port), H).serve_forever()
