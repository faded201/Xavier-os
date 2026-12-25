"""Tests for the Modal voice server, with the beeping stand-in model. No GPU, no Modal account, no download.

    pip install modal fastapi httpx python-multipart numpy pytest && python -m pytest modal-voice-server

They show that the door keeps strangers out, that the GPU is woken only to speak, and that the right voice comes back.
They can't show how a voice sounds, or how it goes on a real GPU.
"""
import asyncio
import json
import os
import subprocess
import sys
import types
from pathlib import Path

import pytest
from fastapi.testclient import TestClient

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE), str(HERE.parent / "colab")]
import front_door  # noqa: E402
from run_app import run_app  # noqa: E402
from test_cosyvoice_server import server  # noqa: E402,F401 - the real server program with a model that beeps

PACK = HERE.parent / "voices"
KEY = "a-long-enough-made-up-test-key"
AUTH = {"Authorization": f"Bearer {KEY}"}


@pytest.fixture
def door(server, tmp_path_factory, monkeypatch):  # noqa: F811
    # On Modal the speaker holds no key of its own: only the door can reach it.
    monkeypatch.setitem(server.client.app.router.routes[-1].endpoint.__globals__, "TOKEN", "")
    woken, kept, saves = [], tmp_path_factory.mktemp("kept"), []

    async def speak(method, path, query, headers, body):
        woken.append((method, path))
        async for piece in run_app(server.client.app, method, path, query, headers, body):
            yield piece

    make = lambda key=KEY, say=speak: TestClient(front_door.build(key, PACK, kept, say, lambda: saves.append(1)))
    return types.SimpleNamespace(client=make(), make=make, woken=woken, saves=saves, model=server.model)


def test_a_stranger_never_wakes_the_gpu(door):
    c = door.client
    assert c.get("/").status_code == 200
    for h in ({}, {"Authorization": "Bearer wrong"}, {"X-API-Key": ""}, {"Authorization": "Bearer "}):
        for r in (c.get("/health", headers=h), c.get("/voices", headers=h), c.get("/voices/p225/sample", headers=h),
                  c.post("/tts", json={"text": "Hi"}, headers=h), c.post("/voices", headers=h)):
            assert r.status_code == 401
    assert c.get("/docs").status_code == 404 and c.get("/openapi.json").status_code == 404
    assert door.woken == []


@pytest.mark.parametrize("key", ["", "   ", "short"])
def test_a_missing_or_short_key_locks_everyone_out(door, key):
    c = door.make(key)
    for h in ({}, {"Authorization": f"Bearer {key.strip()}"}):
        assert c.post("/tts", json={"text": "Hi"}, headers=h).status_code == 503
        assert c.get("/voices", headers=h).status_code == 503
    assert door.woken == []


def test_the_list_and_health_leave_the_gpu_asleep(door):
    body = door.client.get("/voices", headers=AUTH).json()
    assert [v["id"] for v in body["voices"]] == ["p225", "p227", "p228"] and body["default"] == "p227"
    assert body["credits"]["vctk"]["license"] == "CC BY 4.0"
    assert door.client.get("/health", headers={"X-API-Key": KEY}).json()["sample_rate"] == 24000
    assert door.woken == []


@pytest.mark.parametrize("voice", ["p225", "p227", "p228"])
def test_the_chosen_voice_speaks(door, voice):
    r = door.client.post("/tts", json={"text": "Kia ora", "voice": voice}, headers=AUTH)
    assert r.status_code == 200 and r.headers["x-voice"] == voice and r.headers["x-sample-rate"] == "24000"
    assert r.headers["content-type"] == "audio/L16" and len(r.content) == 9600
    assert door.model.calls[-1]["wav"] == f"{voice}.wav"


def test_a_whole_wav_both_ways(door):
    for r in (door.client.post("/tts?format=wav", json={"text": "Hi", "voice": "p225"}, headers=AUTH),
              door.client.post("/tts", json={"text": "Hi", "voice": "p225"}, headers={**AUTH, "Accept": "audio/wav"})):
        assert r.headers["content-type"] == "audio/wav" and r.content[:4] == b"RIFF"


def test_a_sample_is_made_once_and_kept(door):
    first = door.client.get("/voices/p228/sample", headers=AUTH)
    again = door.make().get("/voices/p228/sample", headers=AUTH)
    assert first.status_code == 200 and first.content == again.content and first.content[:4] == b"RIFF"
    assert len(door.woken) == 1 and door.saves == [1]
    assert door.client.get("/voices/nobody/sample", headers=AUTH).status_code == 404


def test_bad_lines_are_turned_away_before_the_gpu(door):
    post = lambda **kw: door.client.post("/tts", headers=AUTH, **kw).status_code
    assert post(content=b"not json") == post(json={}) == post(json={"text": 5}) == post(json=[]) == 400
    assert post(json={"text": "   "}) == 400
    assert post(json={"text": "a" * 1501}) == 413 and post(content=b"x" * 30_000) == 413
    assert door.client.post("/voices", headers=AUTH).status_code == 403
    assert door.woken == []


def test_a_speaker_that_cannot_start_is_said_plainly(door):
    async def broken(*_):
        raise RuntimeError("no GPU free")
        yield
    c = door.make(say=broken)
    assert c.post("/tts", json={"text": "Hi"}, headers=AUTH).status_code == 503
    assert c.get("/voices/p225/sample", headers=AUTH).status_code == 503


def test_audio_comes_out_as_it_is_made():
    """The first piece arrives while the rest is still being spoken."""
    async def go():
        more = asyncio.Event()

        async def app(scope, receive, send):
            await send({"type": "http.response.start", "status": 200, "headers": []})
            await send({"type": "http.response.body", "body": b"one", "more_body": True})
            await more.wait()
            await send({"type": "http.response.body", "body": b"two"})
        parts = run_app(app, "POST", "/tts")
        assert await anext(parts) == (200, []) and await anext(parts) == b"one"
        more.set()
        assert [p async for p in parts] == [b"two"]
    asyncio.run(asyncio.wait_for(go(), 5))


def test_modal_accepts_the_setup(tmp_path):
    """Reads voice_server.py the way Modal does: here, from a folder of its own, and on Modal where no files are near."""
    see = ("import voice_server as v, modal; c = v.Speaker; "
           "print(v.app.name, v.GPU, v.SLEEP_AFTER, v.door.__class__.__name__)")
    run = lambda **kw: subprocess.run([sys.executable, "-c", kw.pop("code")], capture_output=True, text=True, **kw)
    assert run(code=see, cwd=HERE).stdout.split() == ["voice-server", "T4", "300", "Function"]
    alone = tmp_path / "alone"
    alone.mkdir()
    (alone / "voice_server.py").write_text((HERE / "voice_server.py").read_text())
    r = run(code=see, cwd=alone)
    assert r.returncode != 0 and "is missing" in r.stderr
    r = run(code="import modal; modal.is_local = lambda: False; " + see, cwd=alone)
    assert r.returncode == 0, r.stderr


def test_no_key_is_written_down():
    text = (HERE / "voice_server.py").read_text()
    assert 'required_keys=["VOICE_KEY"]' in text and "from_dict" not in text and "max_containers=1" in text
