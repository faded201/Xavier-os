# Xavier CosyVoice 3 server (Colab)

Open in Colab: https://colab.research.google.com/github/faded201/Xavier-os/blob/Main/colab/Xavier_CosyVoice3_server.ipynb

1. In Xavier, tap **Set up voice server** (it copies a pairing code and opens this link).
2. Paste the code, then **Runtime → Run all**. Pick a T4 GPU if asked.
3. When the notebook says LIVE it posts `{url, token}` to `https://ntfy.sh/xavier-<code>`; Xavier picks it up and fills Settings → Voice.

API, all with `Authorization: Bearer <token>`:

- `POST /tts` `{"text", "voice", "format"}` speaks. `voice` is a name from the list, and `format: "wav"` gives a whole file.
- `GET /voices` lists the voices with their credits, and `GET /voices/<id>/sample` plays a short sample.
- `POST /voices` adds your own voice, and `GET /health` says whether the server is up.

The notebook also loads the selectable voices from `../voices/` (p225, p227 and p228). If you have made your own voice
called `deep`, it stays the default. Otherwise the default is p227, the man's voice.

Tests: `python -m pytest colab/test_cosyvoice_server.py` (a stand-in model, no GPU).
