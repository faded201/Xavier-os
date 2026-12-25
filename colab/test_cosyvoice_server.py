"""Tests for cosyvoice_server.py with stand-ins for torch and CosyVoice, so they need no GPU and no download.

    pip install fastapi httpx python-multipart numpy pytest && python -m pytest colab/test_cosyvoice_server.py

The stand-in model beeps, at a different pitch for each voice clip. The tests show that the right clip, words and
format reach the model and the app. They say nothing about how a voice sounds.
"""
import importlib.util
import io
import json
import shutil
import sys
import types
import wave
from pathlib import Path

import numpy as np
import pytest
from fastapi.testclient import TestClient

HERE = Path(__file__).resolve().parent
PACK = HERE.parent / "voices"
KEY = {"Authorization": "Bearer secret-token"}


class Tensor(np.ndarray):
    def detach(self): return self
    def float(self): return self
    def cpu(self): return self
    def numpy(self): return np.asarray(self)


def tensor(a):
    return np.asarray(a, dtype=np.float32).view(Tensor)


class Model:
    sample_rate = 24000

    def __init__(self):
        self.calls = []
        self.studied = []

    def _say(self, kind, text, prompt, wav, stream, speed):
        self.calls.append(dict(kind=kind, text=text, prompt=prompt, wav=Path(wav).name, stream=stream, speed=speed))
        hz = 200 + 40 * (sum(Path(wav).name.encode()) % 10)
        tone = tensor(0.3 * np.sin(2 * np.pi * hz * np.arange(4800) / 24000)).reshape(1, -1)
        yield {"tts_speech": tone[:, :2400]}
        yield {"tts_speech": tone[:, 2400:]}

    def add_zero_shot_spk(self, prompt, wav, spk_id):
        self.studied.append((prompt, Path(wav).name, spk_id))
        return True

    def inference_zero_shot(self, text, prompt, wav, zero_shot_spk_id="", stream=False, speed=1.0):
        assert (prompt, Path(wav).name, zero_shot_spk_id) in self.studied
        return self._say("zero_shot", text, prompt, wav, stream, speed)

    def inference_instruct2(self, text, prompt, wav, stream=False, speed=1.0):
        return self._say("instruct", text, prompt, wav, stream, speed)


@pytest.fixture
def server(tmp_path, monkeypatch):
    model = Model()
    torch = types.ModuleType("torch")
    torch.Tensor, torch.cat = Tensor, lambda parts: np.concatenate(parts).view(Tensor)
    torch.cuda = types.SimpleNamespace(is_available=lambda: False)
    cosy = types.ModuleType("cosyvoice.cli.cosyvoice")
    cosy.AutoModel = lambda **kw: model
    for name, mod in {"torch": torch, "cosyvoice": types.ModuleType("cosyvoice"),
                      "cosyvoice.cli": types.ModuleType("cosyvoice.cli"), "cosyvoice.cli.cosyvoice": cosy}.items():
        monkeypatch.setitem(sys.modules, name, mod)
    for f in [PACK / "voices.json", *PACK.glob("*.wav")]:
        shutil.copy(f, tmp_path)
    monkeypatch.setenv("VOICES_DIR", str(tmp_path))
    monkeypatch.setenv("XAVIER_TOKEN", "secret-token")
    monkeypatch.delenv("DEFAULT_VOICE", raising=False)
    spec = importlib.util.spec_from_file_location("srv", HERE / "cosyvoice_server.py")
    srv = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(srv)
    return types.SimpleNamespace(client=TestClient(srv.app), model=model, dir=tmp_path)


def test_every_address_needs_the_key(server):
    c = server.client
    for r in (c.get("/health"), c.get("/voices"), c.get("/voices/p225/sample"), c.post("/tts", json={"text": "Hi"}),
              c.get("/voices", headers={"Authorization": "Bearer wrong"})):
        assert r.status_code == 401
    assert c.get("/voices", headers={"X-API-Key": "secret-token"}).status_code == 200


def test_lists_the_pack_with_credits(server):
    body = server.client.get("/voices", headers=KEY).json()
    assert [v["id"] for v in body["voices"]] == ["p225", "p227", "p228"]
    assert body["default"] == "p227"
    assert body["credits"]["vctk"]["license"] == "CC BY 4.0"
    assert server.client.get("/health", headers=KEY).json()["voices"] == ["p225", "p227", "p228"]


@pytest.mark.parametrize("voice", ["p225", "p227", "p228"])
def test_the_chosen_voice_speaks_with_its_own_words(server, voice):
    r = server.client.post("/tts", json={"text": "Kia ora", "voice": voice}, headers=KEY)
    assert r.status_code == 200 and r.headers["x-voice"] == voice and r.headers["x-sample-rate"] == "24000"
    assert len(r.content) == 9600
    words = next(v["transcript"] for v in json.loads((PACK / "voices.json").read_text())["voices"] if v["id"] == voice)
    call = server.model.calls[-1]
    assert call["wav"] == f"{voice}.wav" and call["prompt"] == "You are a helpful assistant.<|endofprompt|>" + words
    assert call["stream"] is True


def test_a_clip_is_studied_once_until_it_changes(server):
    say = lambda: server.client.post("/tts", json={"text": "Hi", "voice": "deep"}, headers=KEY).status_code
    shutil.copy(PACK / "p228.wav", server.dir / "deep.wav")
    (server.dir / "deep.txt").write_text("My own words.")
    assert (say(), say()) == (200, 200) and len(server.model.studied) == 1
    (server.dir / "deep.txt").write_text("Other words.")
    assert say() == 200 and len(server.model.studied) == 2


def test_unknown_or_missing_voice_gets_the_default(server):
    for body in ({"text": "Hi"}, {"text": "Hi", "voice": "gone"}, {"text": "Hi", "voice": "../../etc/passwd"}):
        assert server.client.post("/tts", json=body, headers=KEY).headers["x-voice"] == "p227"


def test_a_voice_you_already_made_stays_the_default(server):
    shutil.copy(PACK / "p228.wav", server.dir / "deep.wav")
    (server.dir / "deep.txt").write_text("My own words.")
    assert server.client.post("/tts", json={"text": "Hi"}, headers=KEY).headers["x-voice"] == "deep"
    assert server.model.calls[-1]["prompt"].endswith("My own words.")
    assert "deep" in [v["id"] for v in server.client.get("/voices", headers=KEY).json()["voices"]]


def test_wav_format_three_ways(server):
    for kw in (dict(params={"format": "wav"}, json={"text": "Hi", "voice": "p225"}, headers=KEY),
               dict(json={"text": "Hi", "voice": "p225", "format": "wav"}, headers=KEY),
               dict(json={"text": "Hi", "voice": "p225"}, headers={**KEY, "Accept": "audio/wav"})):
        r = server.client.post("/tts", **kw)
        assert r.headers["content-type"] == "audio/wav"
        with wave.open(io.BytesIO(r.content)) as w:
            assert (w.getframerate(), w.getnchannels(), w.getsampwidth(), w.getnframes()) == (24000, 1, 2, 4800)


def test_sample_is_made_once(server):
    first = server.client.get("/voices/p228/sample", headers=KEY)
    again = server.client.get("/voices/p228/sample", headers=KEY)
    assert first.status_code == 200 and first.content == again.content and first.content[:4] == b"RIFF"
    assert len(server.model.calls) == 1
    assert server.client.get("/voices/nobody/sample", headers=KEY).status_code == 404


def test_adding_a_voice_cannot_replace_the_pack(server):
    clip = (PACK / "p225.wav").read_bytes()
    send = lambda name: server.client.post("/voices", headers=KEY, data={"name": name, "transcript": "Words."},
                                           files={"file": ("a.wav", clip, "audio/wav")})
    assert send("p227").status_code == 409
    assert send("mine").json()["voices"] == ["mine", "p225", "p227", "p228"]


def test_no_pack_works_as_before(server):
    for f in server.dir.iterdir():
        f.unlink()
    shutil.copy(PACK / "p225.wav", server.dir / "one.wav")
    assert server.client.post("/tts", json={"text": "Hi", "voice": "p227"}, headers=KEY).headers["x-voice"] == "one"


def test_the_notebook_holds_this_server():
    cells = json.loads((HERE / "Xavier_CosyVoice3_server.ipynb").read_text(encoding="utf-8"))["cells"]
    source = next("".join(c["source"]) for c in cells if "".join(c["source"]).startswith("%%writefile"))
    assert source.split("\n", 1)[1] == (HERE / "cosyvoice_server.py").read_text(encoding="utf-8")
