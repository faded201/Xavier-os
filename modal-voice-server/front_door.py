"""The front door of the voice server: a small, cheap program that stands in front of the GPU.

It checks the key, answers what it can by itself, and wakes the GPU only to speak. A stranger who finds the address
can't start the part that costs money.

  GET  /                     -> {"ok"}, no key needed
  GET  /health, GET /voices  -> answered here, from the voice pack
  GET  /voices/<id>/sample   -> made once on the GPU, then kept and answered here
  POST /tts                  -> spoken by the GPU
"""
import hashlib
import hmac
import json
import re
from pathlib import Path

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse, Response, StreamingResponse

MIN_KEY = 24          # characters
MAX_TEXT = 1500       # characters in one line
MAX_BODY = 20_000     # bytes
PASS_ON = ("x-voice", "x-sample-rate")


def build(key: str, pack_dir, kept_dir, speak, on_kept=lambda: None) -> FastAPI:
    """speak(method, path, query, headers, body) is an async generator: first (status, headers), then bytes."""
    app = FastAPI(title="Voice server", docs_url=None, redoc_url=None, openapi_url=None)
    key = key.strip()
    pack = json.loads((Path(pack_dir) / "voices.json").read_text(encoding="utf-8"))
    voices = {v["id"]: v for v in pack["voices"]}
    kept_dir = Path(kept_dir)

    def refuse(status, why):
        return JSONResponse({"detail": why}, status)

    def stop(request: Request):
        if len(key) < MIN_KEY:
            return refuse(503, f"This voice server is locked until its key has {MIN_KEY} characters or more.")
        sent = request.headers.get("x-api-key") or request.headers.get("authorization", "").removeprefix("Bearer ")
        if not hmac.compare_digest(sent.encode(), key.encode()):
            return refuse(401, "bad token")

    async def ask(method, path, query="", headers=(), body=b""):
        """The GPU's answer: status, headers, and the rest of its bytes."""
        answer = speak(method, path, query, list(headers), body)
        status, sent = await anext(answer)
        return status, dict(sent), answer

    @app.get("/")
    def root():
        return {"ok": True, "service": "Voice server"}

    @app.get("/health")
    def health(request: Request):
        # Says that the door is open and which voices it has. It doesn't wake the GPU, so it can't say how that is.
        return stop(request) or {"ok": True, "model": "Fun-CosyVoice3-0.5B", "sample_rate": 24000,
                                 "voices": list(voices), "default_voice": pack["default"]}

    @app.get("/voices")
    def list_voices(request: Request):
        return stop(request) or {
            "voices": [{k: v.get(k, "") for k in ("id", "name", "about", "credit")} for v in voices.values()],
            "default": pack["default"], "credits": pack["credits"]}

    @app.get("/voices/{name}/sample")
    async def sample(name: str, request: Request):
        if no := stop(request):
            return no
        if name not in voices:
            return refuse(404, "no such voice")
        v = voices[name]
        mark = hashlib.sha256(json.dumps([v["sha256"], v["transcript"], pack["sampleText"]]).encode()).hexdigest()[:16]
        kept = kept_dir / f"{name}-{mark}.wav"
        if not kept.exists():
            try:
                status, _, rest = await ask("GET", f"/voices/{name}/sample")
                audio = b"".join([part async for part in rest])
            except Exception as e:
                print("The GPU couldn't make a sample:", repr(e), flush=True)
                return refuse(503, "the voice couldn't start; try again in a minute")
            if status != 200 or audio[:4] != b"RIFF":
                return refuse(502, "the sample couldn't be made")
            kept_dir.mkdir(parents=True, exist_ok=True)
            part = kept.with_suffix(".part")
            part.write_bytes(audio)
            part.replace(kept)
            on_kept()
        return Response(kept.read_bytes(), media_type="audio/wav", headers={"X-Voice": name})

    @app.post("/voices")
    def add_voice(request: Request):
        return stop(request) or refuse(403, "Add a voice to the voice pack, with its credit, then deploy again.")

    @app.post("/tts")
    async def tts(request: Request):
        if no := stop(request):
            return no
        if int(re.sub(r"\D", "", request.headers.get("content-length", "")) or 0) > MAX_BODY:
            return refuse(413, "too long")
        body = await request.body()
        try:
            asked = json.loads(body)
            text = asked["text"].strip()
        except (ValueError, KeyError, TypeError, AttributeError):
            return refuse(400, "send {\"text\": ..., \"voice\": ...}")
        if len(body) > MAX_BODY or len(text) > MAX_TEXT:
            return refuse(413, f"too long: {MAX_TEXT} characters at most")
        if not text:
            return refuse(400, "empty text")
        headers = [("content-type", "application/json"), ("accept", request.headers.get("accept", "*/*"))]
        try:
            status, sent, rest = await ask("POST", "/tts", request.url.query, headers, body)
        except Exception as e:
            print("The GPU couldn't speak:", repr(e), flush=True)
            return refuse(503, "the voice couldn't start; try again in a minute")
        return StreamingResponse(rest, status, {k: v for k, v in sent.items() if k in PASS_ON},
                                 sent.get("content-type", "application/octet-stream"))

    return app
