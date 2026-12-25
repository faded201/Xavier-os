#!/usr/bin/env python3
"""Adds one voice to voices.json, so it shows up in every app's voice picker.

    python voices/tools/add_voice.py --id ana --about "Woman, Australian accent" --clip ana.wav \
        --words "The exact words spoken in the clip." \
        --license CC0-1.0 --credit "Unmute Voice Donation Project" --source https://unmute.sh/voice-donation

The clip: a WAV of one person, 3 to 30 seconds (10 or less sounds best), 16 kHz or higher.
The licence has to allow use in apps that make money. Use one of:
    CC0-1.0      no conditions
    CC-BY-4.0    needs the credit shown in the app, which the picker does
    permission   your own voice, or the speaker (or owner of the recording) agreed in writing
Voices marked non-commercial (NC), such as the EARS set, are refused.
Needs only Python 3, no packages.
"""
import argparse
import hashlib
import json
import re
import shutil
import sys
import wave
from pathlib import Path

LICENSES = {
    "CC0-1.0": ("CC0 1.0", "https://creativecommons.org/publicdomain/zero/1.0/"),
    "CC-BY-4.0": ("CC BY 4.0", "https://creativecommons.org/licenses/by/4.0/"),
    "permission": ("Used with permission", ""),
}


def fail(message):
    raise SystemExit("Not added: " + message)


def check_clip(path):
    try:
        with wave.open(str(path)) as w:
            rate, frames = w.getframerate(), w.getnframes()
    except (wave.Error, EOFError, OSError) as e:
        fail(f"{path} can't be read as a WAV file ({e}).")
    seconds = frames / rate
    if rate < 16000:
        fail(f"the clip is {rate} Hz. It needs 16000 Hz or more.")
    if not 3 <= seconds <= 30:
        fail(f"the clip is {seconds:.1f} s. It needs 3 to 30 s.")
    if seconds > 10.5:
        print(f"Note: the clip is {seconds:.1f} s. 10 s or less usually sounds better.")
    return round(seconds, 2)


def add(pack, args):
    book = pack / "voices.json"
    data = json.loads(book.read_text(encoding="utf-8"))
    if not re.fullmatch(r"[a-z0-9][a-z0-9_-]{0,31}", args.id):
        fail("the id can only use small letters, digits, - and _.")
    if args.license not in LICENSES:
        fail(f"licence {args.license!r} isn't one that allows use in paid apps. Use {', '.join(LICENSES)}.")
    if not args.words.strip():
        fail("the exact words in the clip are missing.")
    if args.license != "permission" and not args.source.startswith("https://"):
        fail("give the https page the recording and its licence come from.")
    if any(v["id"] == args.id for v in data["voices"]):
        fail(f"there is already a voice called {args.id}.")
    clip = Path(args.clip)
    seconds = check_clip(clip)
    dest = pack / f"{args.id}.wav"
    shutil.copyfile(clip, dest)
    name, url = LICENSES[args.license]
    data["voices"].append({
        "id": args.id, "name": args.name or args.id, "about": args.about, "clip": dest.name, "seconds": seconds,
        "sha256": hashlib.sha256(dest.read_bytes()).hexdigest(), "transcript": args.words.strip(), "credit": args.id,
    })
    data["credits"][args.id] = {
        "title": args.credit, "text": f"Voice {args.name or args.id} is based on a recording from {args.credit}.",
        "by": args.by or args.credit, "license": name, "licenseUrl": url, "source": args.source,
        "changes": args.changes or "The apps' speech is made by AI. The speaker did not say it or endorse it.",
    }
    book.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"Added {args.id} ({seconds} s). The picker now lists {len(data['voices'])} voices.")


def main(argv=None):
    p = argparse.ArgumentParser(description="Add a voice to the pack.")
    p.add_argument("--pack", type=Path, default=Path(__file__).resolve().parents[1])
    p.add_argument("--id", required=True)
    p.add_argument("--name", default="")
    p.add_argument("--about", required=True, help='for example "Man, Australian accent"')
    p.add_argument("--clip", required=True)
    p.add_argument("--words", required=True, help="the exact words spoken in the clip")
    p.add_argument("--license", required=True)
    p.add_argument("--credit", required=True, help="the dataset or person to credit")
    p.add_argument("--by", default="")
    p.add_argument("--source", default="")
    p.add_argument("--changes", default="")
    args = p.parse_args(argv)
    add(args.pack, args)


if __name__ == "__main__":
    sys.exit(main())
