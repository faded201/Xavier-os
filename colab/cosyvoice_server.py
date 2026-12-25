"""Xavier voice server - CosyVoice 3 (Fun-CosyVoice3-0.5B) over HTTP, streaming raw PCM to the phone.

  POST /tts      {"text", "voice", "instruct", "speed", "pitch", "format"}  ->  audio/L16 mono stream, header X-Sample-Rate
                 with "format": "wav" (or ?format=wav, or header Accept: audio/wav) -> one WAV file
                 header X-Voice on the answer names the voice that spoke
  GET  /health   -> {"ok", "model", "sample_rate", "voices"}
  GET  /voices   -> every voice with its name, description and credit, for a voice picker
  GET  /voices/<id>/sample  -> a short WAV in that voice, made once and then kept
  POST /voices   multipart: name, transcript, file(.wav)  -> clone a new voice from a 5-20 s clip
Voices are the .wav files in VOICES_DIR, each with its exact words in voices.json (the voice pack) or in a .txt
file of the same name.
Auth: header  Authorization: Bearer <XAVIER_TOKEN>  (or X-API-Key: <XAVIER_TOKEN>)
"""
import hashlib
import hmac
import io
import json
import os
import re
import sys
import threading
import wave
from pathlib import Path

ROOT = Path(__file__).resolve().parent
COSY_REPO = Path(os.getenv("COSYVOICE_REPO", ROOT / "CosyVoice"))
sys.path.insert(0, str(COSY_REPO))
sys.path.insert(0, str(COSY_REPO / "third_party" / "Matcha-TTS"))

import numpy as np  # noqa: E402
import torch  # noqa: E402
from fastapi import FastAPI, File, Form, Header, HTTPException, UploadFile  # noqa: E402
from fastapi.responses import Response, StreamingResponse  # noqa: E402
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
remembered = {}  # clip -> the name the model keeps it under

app = FastAPI(title="Xavier CosyVoice 3")


def pack() -> dict:
    """The voice pack's list (voices.json), or an empty one."""
    try:
        data = json.loads((VOICES / "voices.json").read_text(encoding="utf-8"))
        return data if isinstance(data, dict) else {}
    except (OSError, ValueError):
        return {}


def voices() -> dict:
    out = {}
    listed = {v["clip"]: v for v in pack().get("voices", [])}
    for wav in sorted(VOICES.glob("*.wav")):
        txt = wav.with_suffix(".txt")
        if wav.name in listed:
            out[listed[wav.name]["id"]] = (str(wav), listed[wav.name]["transcript"])
        else:
            out[wav.stem] = (str(wav), txt.read_text(encoding="utf-8").strip() if txt.exists() else "")
    sample = COSY_REPO / "asset" / "zero_shot_prompt.wav"
    if not out and sample.exists():
        out["default"] = (str(sample), "希望你以后能够做的比我还好呦。")
    return out


def default_voice(vs: dict) -> str:
    """DEFAULT_VOICE if it is there, then the pack's own default, then the first voice."""
    for name in (DEFAULT_VOICE, pack().get("default", "")):
        if name in vs:
            return name
    return next(iter(vs))


def auth(header, key=None):
    sent = key or (header or "").removeprefix("Bearer ")
    if TOKEN and not hmac.compare_digest(sent.encode(), TOKEN.encode()):
        raise HTTPException(status_code=401, detail="bad token")


class TTS(BaseModel):
    text: str
    voice: str = ""
    instruct: str = ""
    speed: float = 1.0
    pitch: float = 0.0
    format: str = "pcm"


def to_pcm(t: torch.Tensor) -> bytes:
    a = t.detach().float().cpu().numpy().reshape(-1)
    return (np.clip(a, -1.0, 1.0) * 32767.0).astype("<i2").tobytes()


def shift(audio: torch.Tensor, semitones: float) -> torch.Tensor:
    import torchaudio.functional as F
    return F.pitch_shift(audio.reshape(1, -1).float().cpu(), SR, n_steps=semitones)


@app.get("/")
def root():
    return {"ok": True, "service": "Xavier CosyVoice 3"}


def to_wav(pcm: bytes) -> bytes:
    buf = io.BytesIO()
    with wave.open(buf, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm)
    return buf.getvalue()


def speak(text: str, clip: tuple, instruct: str = "", speed: float = 1.0, stream: bool = True):
    wav, transcript = clip
    if instruct.strip():
        return model.inference_instruct2(text, f"{SYS} {instruct.strip()}{END}", wav, stream=stream, speed=speed)
    prompt = f"{SYS}{END}{transcript}"
    if not hasattr(model, "add_zero_shot_spk"):
        return model.inference_zero_shot(text, prompt, wav, stream=stream, speed=speed)
    # Studying a clip takes a moment, so the model does it once and keeps the result until the clip or its words change.
    seen = (Path(wav).stat().st_mtime_ns, transcript)
    if remembered.get(wav) != seen:
        model.add_zero_shot_spk(prompt, wav, wav)
        remembered[wav] = seen
    return model.inference_zero_shot(text, prompt, wav, zero_shot_spk_id=wav, stream=stream, speed=speed)


@app.get("/health")
def health(authorization: str = Header(default=None), x_api_key: str = Header(default=None)):
    auth(authorization, x_api_key)
    vs = voices()
    return {"ok": True, "model": Path(MODEL_DIR).name, "sample_rate": SR, "voices": list(vs.keys()),
            "default_voice": default_voice(vs) if vs else "", "cuda": use_cuda}


@app.get("/voices")
def list_voices(authorization: str = Header(default=None), x_api_key: str = Header(default=None)):
    auth(authorization, x_api_key)
    vs, data = voices(), pack()
    listed = {v["id"]: v for v in data.get("voices", [])}
    out = [{"id": k, "name": listed.get(k, {}).get("name", k), "about": listed.get(k, {}).get("about", ""),
            "credit": listed.get(k, {}).get("credit", "")} for k in vs]
    return {"voices": out, "default": default_voice(vs) if vs else "", "credits": data.get("credits", {})}


@app.get("/voices/{name}/sample")
def sample(name: str, authorization: str = Header(default=None), x_api_key: str = Header(default=None)):
    auth(authorization, x_api_key)
    vs = voices()
    if name not in vs:
        raise HTTPException(404, "no such voice")
    text = pack().get("sampleText") or "Hello. This is how I sound in your app."
    clip, transcript = vs[name]
    key = hashlib.sha256(Path(clip).read_bytes() + f"\n{transcript}\n{text}".encode()).hexdigest()[:24]
    kept = VOICES / ".samples" / f"{key}.wav"
    if not kept.exists():
        with lock:
            if not kept.exists():
                audio = to_wav(b"".join(to_pcm(o["tts_speech"]) for o in speak(text, vs[name], stream=False)))
                kept.parent.mkdir(exist_ok=True)
                part = kept.with_suffix(".part")
                part.write_bytes(audio)
                part.replace(kept)
    return Response(kept.read_bytes(), media_type="audio/wav", headers={"X-Voice": name})


@app.post("/tts")
def tts(req: TTS, format: str = "", authorization: str = Header(default=None),
        x_api_key: str = Header(default=None), accept: str = Header(default="")):
    auth(authorization, x_api_key)
    text = req.text.strip()
    if not text:
        raise HTTPException(400, "empty text")
    vs = voices()
    if not vs:
        raise HTTPException(500, "no voices: add one with POST /voices")
    # A voice this server doesn't have (an old choice, say) gets the default, so the app never goes silent.
    name = req.voice if req.voice in vs else default_voice(vs)
    speed = float(min(max(req.speed, 0.7), 1.3))
    pitch = float(min(max(req.pitch, -6.0), 6.0))
    whole = "wav" in (req.format, format) or accept.split(";")[0].strip() == "audio/wav"
    stream = abs(pitch) < 0.25 and not whole

    def gen():
        with lock:
            if stream:
                for out in speak(text, vs[name], req.instruct, speed):
                    yield to_pcm(out["tts_speech"])
                return
            parts = [out["tts_speech"].reshape(-1) for out in speak(text, vs[name], req.instruct, speed, False)]
            audio = torch.cat(parts)
            yield to_pcm(audio if abs(pitch) < 0.25 else shift(audio, pitch))

    headers = {"X-Sample-Rate": str(SR), "X-Voice": name}
    if whole:
        return Response(to_wav(b"".join(gen())), media_type="audio/wav", headers=headers)
    return StreamingResponse(gen(), media_type="audio/L16", headers=headers)


@app.post("/voices")
async def add_voice(name: str = Form(...), transcript: str = Form(...), file: UploadFile = File(...),
                    authorization: str = Header(default=None), x_api_key: str = Header(default=None)):
    auth(authorization, x_api_key)
    if not re.fullmatch(r"[A-Za-z0-9_-]{1,32}", name):
        raise HTTPException(400, "name: letters, digits, - and _ only")
    if any(v["id"] == name or v["clip"] == f"{name}.wav" for v in pack().get("voices", [])):
        raise HTTPException(409, "that name belongs to the voice pack; pick another")
    data = await file.read()
    if len(data) > 8_000_000:
        raise HTTPException(400, "clip too large; use 5-20 seconds")
    (VOICES / f"{name}.wav").write_bytes(data)
    (VOICES / f"{name}.txt").write_text(transcript.strip(), encoding="utf-8")
    return {"ok": True, "voices": list(voices().keys())}


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=int(os.getenv("PORT", "8000")))
