"""Checks the voice pack and the add-a-voice tool. Needs only Python 3 and pytest: python -m pytest voices/tools"""
import hashlib
import json
import shutil
import wave
from pathlib import Path

import pytest

import add_voice

PACK = Path(__file__).resolve().parents[1]


def test_pack_is_complete():
    data = json.loads((PACK / "voices.json").read_text(encoding="utf-8"))
    ids = [v["id"] for v in data["voices"]]
    assert ids == ["p225", "p227", "p228"] and data["default"] in ids
    for v in data["voices"]:
        clip = PACK / v["clip"]
        assert hashlib.sha256(clip.read_bytes()).hexdigest() == v["sha256"]
        with wave.open(str(clip)) as w:
            assert w.getnchannels() == 1 and w.getsampwidth() == 2 and w.getframerate() >= 16000
            assert 3 <= w.getnframes() / w.getframerate() <= 10.5
        assert v["transcript"].endswith(".")
        credit = data["credits"][v["credit"]]
        assert all(credit[k] for k in ("title", "text", "by", "license", "licenseUrl", "source", "changes"))


@pytest.fixture
def pack(tmp_path):
    shutil.copy(PACK / "voices.json", tmp_path)
    return tmp_path


def add(pack, **changes):
    args = {"id": "ana", "about": "Woman, Australian accent", "clip": str(PACK / "p225.wav"), "words": "Hello there.",
            "license": "CC0-1.0", "credit": "Unmute Voice Donation Project", "source": "https://unmute.sh/voice-donation", **changes}
    add_voice.main(["--pack", str(pack)] + [x for k, v in args.items() for x in (f"--{k}", v)])
    return json.loads((pack / "voices.json").read_text(encoding="utf-8"))


def test_adds_a_voice(pack):
    data = add(pack)
    assert data["voices"][-1]["id"] == "ana" and data["credits"]["ana"]["license"] == "CC0 1.0"
    assert (pack / "ana.wav").exists() and len(data["voices"]) == 4


@pytest.mark.parametrize("bad", [{"license": "CC-BY-NC-4.0"}, {"license": "EARS"}, {"id": "p225"}, {"id": "../x"},
                                 {"words": " "}, {"source": ""}, {"clip": "missing.wav"}])
def test_refuses(pack, bad):
    before = (pack / "voices.json").read_text(encoding="utf-8")
    with pytest.raises(SystemExit, match="Not added"):
        add(pack, **bad)
    assert (pack / "voices.json").read_text(encoding="utf-8") == before
