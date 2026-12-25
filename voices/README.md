# Voices people can choose

One list of voices that every app shares. `voices.json` holds each voice's name, clip, exact words and credit, and the
server, the web picker and the Android picker all read it.

| Voice | Who | Clip |
|---|---|---|
| p225 | Woman, Southern England accent | 9.7 s |
| p227 | Man, Cumbrian accent | 8.3 s |
| p228 | Woman, Southern England accent | 8.4 s |

## Credit (must be shown in each app)

> Voices p225, p227 and p228 are based on recordings from the CSTR VCTK Corpus (version 0.92) by Junichi Yamagishi,
> Christophe Veaux and Kirsten MacDonald, Centre for Speech Technology Research, University of Edinburgh.
> CC BY 4.0 (https://creativecommons.org/licenses/by/4.0/). https://datashare.ed.ac.uk/handle/10283/3443
> Cleaned with ai-coustics and shared by Kyutai, then trimmed and levelled. The apps' speech is made by AI. The
> speakers did not say it or endorse it.

Both pickers show this under the list. The licence allows paid apps, as long as the credit stays.

## Where the words come from

All three read VCTK's sentence 23, from the Rainbow Passage. The exact text was taken from a published VCTK table for
p225 and the Rainbow Passage itself, then lined up word by word with each clip. p227 and p228 are cut at a pause after
"yellow band", because CosyVoice works best with about 10 seconds or less. `tools/prepare_vctk.py` shows the cuts.

## Using the picker

- **Web:** copy `voices.json`, the clips and `web/voice-picker.js` to the site, then add
  `<voice-picker src="/voices/voices.json" storage-key="my-app-voice"></voice-picker>`. The notes at the top of the file
  list the settings. Send the chosen id as `voice` to your own server, which passes it to the voice server. Never put
  the voice server's key in a web page.
- **Android:** see `../android/voice/README.md`.
- **Server:** `../colab/`. It loads this list by itself.

## Adding a voice

    python voices/tools/add_voice.py --id ana --about "Woman, Australian accent" --clip ana.wav \
        --words "The exact words in the clip." --license CC0-1.0 \
        --credit "Unmute Voice Donation Project" --source https://unmute.sh/voice-donation

It checks the clip and refuses licences that don't allow paid apps, such as the non-commercial EARS set.
Good places to look: the `voice-donations` (CC0) and `vctk` (CC BY 4.0) folders of Kyutai's voice library.
