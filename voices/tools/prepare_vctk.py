"""How the three VCTK clips in this folder were made from the files Kyutai publishes.

    python prepare_vctk.py <folder with p225_023_enhanced.wav, ...> <output folder>

CosyVoice 3 copies a voice from a short clip plus the exact words in it, and works best with about 10 s or less.
So each clip is cut to the words listed in voices.json, at a pause, then levelled the way CosyVoice's own demo
does it: peak at 0.8, with 0.2 s of silence at the end.
"""
import sys
from pathlib import Path

import numpy as np
import soundfile as sf

CUTS = {"p225": (0.70, 10.22), "p227": (0.82, 8.92), "p228": (0.82, 9.03)}  # seconds in the original

src, out = Path(sys.argv[1]), Path(sys.argv[2])
for voice, (start, end) in CUTS.items():
    audio, rate = sf.read(src / f"{voice}_023_enhanced.wav", dtype="float32")
    audio = audio[int(start * rate):int(end * rate)].copy()
    fade = int(0.01 * rate)
    audio[:fade] *= np.linspace(0, 1, fade)
    audio[-fade:] *= np.linspace(1, 0, fade)
    audio *= 0.8 / np.abs(audio).max()
    audio = np.concatenate([audio, np.zeros(int(0.2 * rate), dtype=audio.dtype)])
    sf.write(out / f"{voice}.wav", audio, rate, subtype="PCM_16")
    print(voice, f"{len(audio) / rate:.2f} s at {rate} Hz")
