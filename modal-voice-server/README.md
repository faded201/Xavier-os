# The voice server on Modal

CosyVoice 3 with the three selectable voices (p225, p227, p228), on a GPU that sleeps when nobody is listening.

**Not deployed yet.** Checked on 25 December 2026 without a GPU: the tests pass with a stand-in model that beeps, and
CosyVoice's packages install and load. The real model, its speed, the wake-up time and the sound come with the first
deploy.

## What it costs

Modal's prices on 24 December 2026, in US dollars. Its Starter plan has no monthly fee and includes $30 of use a month.
Modal's billing page says a payment card must be on file, and use above the $30 is charged to it.

| | |
|---|---|
| Awake (T4 GPU, 2 processor cores, 6 GB of memory) | about $0.68 an hour, so $30 is about 44 hours |
| One line after a quiet spell (a minute to wake, 5 minutes before it sleeps again) | about $0.07 |
| Asleep | nothing for the GPU |

**Set the cap before you deploy.** In Modal, open Settings, then Usage & Billing, and set the workspace budget to $30.
That budget counts all use before the included $30 comes off, and Modal stops the work when it's reached. The voices then
go quiet until the next month, and the apps use the device's own voice.

## Put it online

The account, its terms, the card and the key belong to the account's owner.

1. Set the $30 budget, as above.
2. Make up a key of 24 characters or more in a password manager. In Modal, open **Secrets**, make a custom secret named
   `voice-key`, and give it one entry: `VOICE_KEY`, with that key.
3. From this folder: `modal deploy voice_server.py`. The first time takes a while, because it fetches the model. It
   prints the address, like `https://<workspace>--voice-server.modal.run`.
4. `modal run voice_server.py` saves one sample of each voice, to listen to before any app uses them.

To switch it off: `modal app stop voice-server`. To change the key: edit the secret, deploy again, then change it in
each app.

## Connect the apps

Add these as secrets in each app's own settings. The key never goes in a page, a file or a chat.

| App | Address | Key |
|---|---|---|
| ApexFlow | `VOICE_URL` = the address | `VOICE_KEY` |
| EMBZ's Mika | `VOICE_URL` = the address + `/tts?format=wav` | `VOICE_TOKEN` |
| Xavier (Android) | the address, in Settings > Voice | the same place |
| Planned Out | its Worker needs a small voice step first, as in ApexFlow's `src/worker.js` | |

## Good to know

- **The first line after a quiet spell is slow.** ApexFlow waits 30 seconds and Mika 15, then they use the device's voice
  for that line. The server is awake for the lines after it.
- **Strangers can't run up the bill.** `front_door.py` checks the key on a small processor (under $0.01 an hour) and only
  then wakes the GPU. There is never more than one GPU.
- **Voices come from `voices/` only**, each with its credit. To add one, use `voices/tools/add_voice.py`, then deploy.
- **Samples** are made once, then kept in the Modal volume `voice-samples`.
- `cosyvoice_server.py` and `voices/` are read from this folder, or from `colab/` and `voices/` in the repo.

Voices: CSTR VCTK Corpus, CC BY 4.0. Model: Fun-CosyVoice3, Apache 2.0.
