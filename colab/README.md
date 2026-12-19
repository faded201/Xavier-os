# Xavier CosyVoice 3 server (Colab)

Open in Colab: https://colab.research.google.com/github/faded201/Xavier-os/blob/Main/colab/Xavier_CosyVoice3_server.ipynb

1. In Xavier, tap **Set up voice server** (it copies a pairing code and opens this link).
2. Paste the code, then **Runtime → Run all**. Pick a T4 GPU if asked.
3. When the notebook says LIVE it posts `{url, token}` to `https://ntfy.sh/xavier-<code>`; Xavier picks it up and fills Settings → Voice.

API: `GET /health`, `POST /tts`, `POST /voices` with `Authorization: Bearer <token>`.
