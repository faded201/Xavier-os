"""Serves a folder with HTTP Range support (like Hugging Face's CDN) on the port given."""
import os, sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
root, port = sys.argv[1], int(sys.argv[2])
class H(BaseHTTPRequestHandler):
    def log_message(self, *a): pass
    def do_GET(self):
        p = os.path.join(root, os.path.basename(self.path))
        if not os.path.isfile(p): self.send_response(404); self.end_headers(); return
        data = open(p, "rb").read(); start = 0
        rg = self.headers.get("Range")
        if rg: start = int(rg.split("=")[1].split("-")[0]); self.send_response(206)
        else: self.send_response(200)
        self.send_header("Content-Length", str(len(data) - start)); self.end_headers(); self.wfile.write(data[start:])
ThreadingHTTPServer(("127.0.0.1", port), H).serve_forever()
