"""Xavier voice server - CosyVoice 3 (Fun-CosyVoice3-0.5B) over HTTP, streaming raw PCM to the phone.

  POST /tts      {"text", "voice", "instruct", "speed", "pitch"}  ->  audio/L16 mono stream, header X-Sample-Rate
  GET  /health   -> {"ok", "model", "sample_rate", "voices"}
  POST /voices   multipart: name, transcript, file(.wav)  -> clone a new voice from a 5-20 s clip
Auth: header  Authorization: Bearer <XAVIER_TOKEN>
"""
import os
import re
import sys
import threading
from pathlib import Path

ROOT = Path(__file__).resolve().parent
COSY_REPO = Path(os.getenv("COSYVOICE_REPO", ROOT / "CosyVoice"))
sys.path.insert(0, str(COSY_REPO))
sys.path.insert(0, str(COSY_REPO / "third_party" / "Matcha-TTS"))

import numpy as np  # noqa: E402
import torch  # noqa: E402
from fastapi import FastAPI, File, Form, Header, HTTPException, UploadFile  # noqa: E402
from fastapi.responses import StreamingResponse  # noqa: E402
from pydantic import BaseModel  # noqa: E402

from cosyvoice.cli.cosyvoice import AutoModel  # noqa: E402

MODEL_DIR = os.getenv("COSYVOICE_MODEL", str(COSY_REPO / "pretrained_models" / "Fun-CosyVoice3-0.5B"))
TOKEN = os.getenv("XAVIER_TOKEN", "")
VOICES = Path(os.getenv("VOICES_DIR", ROOT / "voices"))
DEFAULT_VOICE = os.getenv("DEFAULT_VOICE", "deep")
SYS = "You are a helpful assistant."
END = "<|endofprompt|>"

VOICES.mkdir(parents=True, exist_ok=True)
use_cuda = torch.cuda.is_available()
model = AutoModel(model_dir=MODEL_DIR, load_trt=False, fp16=use_cuda)
SR = model.sample_rate
lock = threading.Lock()

app = FastAPI(title="Xavier CosyVoice 3")


def voices() -> dict:
    out = {}
    for wav in sorted(VOICES.glob("*.wav")):
        txt = wav.with_suffix(".txt")
        out[wav.stem] = (str(wav), txt.read_text(encoding="utf-8").strip() if txt.exists() else "")
    sample = COSY_REPO / "asset" / "zero_shot_prompt.wav"
    if not out and sample.exists():
        out["default"] = (str(sample), "希望你以后能够做的比我还好呦。")
    return out


def auth(header):
    if TOKEN and header != f"Bearer {TOKEN}":
        raise HTTPException(status_code=401, detail="bad token")


class TTS(BaseModel):
    text: str
    voice: str = ""
    instruct: str = ""
    speed: float = 1.0
    pitch: float = 0.0


def to_pcm(t: torch.Tensor) -> bytes:
    a = t.detach().float().cpu().numpy().reshape(-1)
    return (np.clip(a, -1.0, 1.0) * 32767.0).astype("<i2").tobytes()


def shift(audio: torch.Tensor, semitones: float) -> torch.Tensor:
    import torchaudio.functional as F
    return F.pitch_shift(audio.reshape(1, -1).float().cpu(), SR, n_steps=semitones)


@app.get("/")
def root():
    return {"ok": True, "service": "Xavier CosyVoice 3"}


@app.get("/health")
def health(authorization: str = Header(default=None)):
    auth(authorization)
    return {"ok": True, "model": Path(MODEL_DIR).name, "sample_rate": SR, "voices": list(voices().keys()),
            "default_voice": DEFAULT_VOICE, "cuda": use_cuda}


@app.post("/tts")
def tts(req: TTS, authorization: str = Header(default=None)):
    auth(authorization)
    text = req.text.strip()
    if not text:
        raise HTTPException(400, "empty text")
    vs = voices()
    if not vs:
        raise HTTPException(500, "no voices: add one with POST /voices")
    name = req.voice if req.voice in vs else (DEFAULT_VOICE if DEFAULT_VOICE in vs else next(iter(vs)))
    wav, transcript = vs[name]
    speed = float(min(max(req.speed, 0.7), 1.3))
    pitch = float(min(max(req.pitch, -6.0), 6.0))
    stream = abs(pitch) < 0.25

    def run():
        if req.instruct.strip():
            return model.inference_instruct2(text, f"{SYS} {req.instruct.strip()}{END}", wav, stream=stream, speed=speed)
        return model.inference_zero_shot(text, f"{SYS}{END}{transcript}", wav, stream=stream, speed=speed)

    def gen():
        with lock:
            if stream:
                for out in run():
                    yield to_pcm(out["tts_speech"])
            else:
                parts = [out["tts_speech"].reshape(-1) for out in run()]
                yield to_pcm(shift(torch.cat(parts), pitch))

    return StreamingResponse(gen(), media_type="audio/L16", headers={"X-Sample-Rate": str(SR)})


@app.post("/voices")
async def add_voice(name: str = Form(...), transcript: str = Form(...), file: UploadFile = File(...),
                    authorization: str = Header(default=None)):
    auth(authorization)
    if not re.fullmatch(r"[A-Za-z0-9_-]{1,32}", name):
        raise HTTPException(400, "name: letters, digits, - and _ only")
    data = await file.read()
    if len(data) > 8_000_000:
        raise HTTPException(400, "clip too large; use 5-20 seconds")
    (VOICES / f"{name}.wav").write_bytes(data)
    (VOICES / f"{name}.txt").write_text(transcript.strip(), encoding="utf-8")
    return {"ok": True, "voices": list(voices().keys())}


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=int(os.getenv("PORT", "8000")))
