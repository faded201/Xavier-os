"""Stand-in for spk-encoder-cli: runs the REAL host-built spk-encoder-cli first, which reads the clip before it loads
the model, so a clip it can't read fails here exactly as on the phone. Then writes a 192-number embedding."""
import struct, subprocess, sys
gguf, _, ref, out = sys.argv[1:5]
r = subprocess.run(["/home/user/build-host/spk-encoder-cli", gguf, "--audio", ref, out, "--cpu"], capture_output=True, text=True)
msg = r.stderr + r.stdout
open("/tmp/real_spk_output.txt", "w").write(msg)
if any(k in msg for k in ("PCM NPY must be", "reference must contain", "cannot decode reference")):
    print("real spk-encoder-cli refused the clip: " + msg); sys.exit(1)
h = "{'descr': '<f4', 'fortran_order': False, 'shape': (192,), }"; h += " " * (64 - (10 + len(h) + 1) % 64) + "\n"
open(out, "wb").write(b"\x93NUMPY\x01\x00" + struct.pack("<H", len(h)) + h.encode() + struct.pack("<192f", *[0.01 * i for i in range(192)]))
