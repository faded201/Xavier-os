"""Stand-in for spk-encoder-cli: writes a 192-number embedding that depends on the clip, so voices can be told apart."""
import hashlib, struct, sys
gguf, _, ref, out = sys.argv[1:5]
seed = hashlib.sha256(open(ref, "rb").read()).digest()
h = "{'descr': '<f4', 'fortran_order': False, 'shape': (192,), }"; h += " " * (64 - (10 + len(h) + 1) % 64) + "\n"
open(out, "wb").write(b"\x93NUMPY\x01\x00" + struct.pack("<H", len(h)) + h.encode() + struct.pack("<192f", *[seed[i % 32] / 255 for i in range(192)]))
