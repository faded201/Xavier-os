"""The voice server on Modal: CosyVoice 3 with the selectable voices, asleep unless somebody is listening.

    modal deploy voice_server.py          puts it online and prints its address
    modal run voice_server.py             makes one sample of each voice and saves it here, so you can listen
    modal app stop voice-server           switches it off

Two parts. The door (front_door.py) is a small, cheap program that checks the key. The speaker holds the model on a GPU
and starts only when the door asks it to. README.md has the setup, the prices and the spending cap.
"""
from pathlib import Path

import modal

ON_MODAL = "/opt/voice-server"
GPU = "T4"             # the cheapest one that holds the model
SLEEP_AFTER = 5 * 60   # seconds without a line before the GPU goes to sleep


def nearby(*places: str) -> str:
    """The first of these that exists beside this file. On Modal they are already in the image."""
    here = Path(__file__).resolve().parent
    if not modal.is_local():
        return str(here / places[0])
    for p in places:
        if (here / p).exists():
            return str((here / p).resolve())
    raise SystemExit(f"{places[0]} is missing. Keep it in the same folder as voice_server.py.")


speaker_image = (
    modal.Image.debian_slim(python_version="3.10")
    .apt_install("git", "build-essential", "libsndfile1", "ffmpeg")
    .env({"REPO": "/opt/CosyVoice", "MODEL_DIR": "/opt/model"})
    .add_local_file(nearby("install.sh"), "/opt/install.sh", copy=True)
    .run_commands("bash /opt/install.sh program", "bash /opt/install.sh model")
    .env({"COSYVOICE_REPO": "/opt/CosyVoice", "COSYVOICE_MODEL": "/opt/model", "VOICES_DIR": f"{ON_MODAL}/voices",
          "HF_HUB_OFFLINE": "1"})
    .add_local_dir(nearby("voices", "../voices"), f"{ON_MODAL}/voices", copy=True,
                   ignore=["tools/**", "web/**", "*.md"])
    .add_local_file(nearby("cosyvoice_server.py", "../colab/cosyvoice_server.py"), f"{ON_MODAL}/cosyvoice_server.py")
    .add_local_file(nearby("run_app.py"), f"{ON_MODAL}/run_app.py")
)
door_image = (
    modal.Image.debian_slim(python_version="3.12")
    .pip_install("fastapi==0.115.6")
    .add_local_file(nearby("front_door.py"), f"{ON_MODAL}/front_door.py")
    .add_local_file(nearby("voices/voices.json", "../voices/voices.json"), f"{ON_MODAL}/voices/voices.json")
)

app = modal.App("voice-server")
kept = modal.Volume.from_name("voice-samples", create_if_missing=True)
# Made in Modal's dashboard. Its value never belongs in this file.
the_key = modal.Secret.from_name("voice-key", required_keys=["VOICE_KEY"])


@app.cls(image=speaker_image, gpu=GPU, cpu=2.0, memory=6144, max_containers=1, scaledown_window=SLEEP_AFTER,
         timeout=300, startup_timeout=900)
class Speaker:
    @modal.enter()
    def wake(self):
        import sys
        sys.path.insert(0, ON_MODAL)
        import cosyvoice_server  # loads the model
        self.app = cosyvoice_server.app

    @modal.method()
    async def answer(self, method: str, path: str, query: str, headers: list, body: bytes):
        from run_app import run_app
        async for piece in run_app(self.app, method, path, query, headers, body):
            yield piece


@app.function(image=door_image, secrets=[the_key], volumes={"/kept": kept}, cpu=0.125, memory=256, max_containers=1,
              scaledown_window=SLEEP_AFTER, timeout=600)
@modal.concurrent(max_inputs=50)
@modal.asgi_app(label="voice-server")
def door():
    import os
    import sys
    sys.path.insert(0, ON_MODAL)
    import front_door
    return front_door.build(os.environ["VOICE_KEY"], f"{ON_MODAL}/voices", "/kept/samples",
                            Speaker().answer.remote_gen.aio, kept.commit)


@app.local_entrypoint()
def samples():
    import json
    for v in json.loads(Path(nearby("voices/voices.json", "../voices/voices.json")).read_text())["voices"]:
        status, *audio = Speaker().answer.remote_gen("GET", f"/voices/{v['id']}/sample", "", [], b"")
        if status[0] != 200:
            raise SystemExit(f"{v['id']}: the server answered {status[0]}")
        Path(f"sample-{v['id']}.wav").write_bytes(b"".join(audio))
        print(f"sample-{v['id']}.wav")
