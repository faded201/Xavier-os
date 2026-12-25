#!/bin/bash
# Puts CosyVoice 3 on the voice server's image. Modal runs it once, when the server is first deployed.
#   install.sh program    CosyVoice and the packages it needs
#   install.sh model      the model (about 4.5 GB) and the files that read out numbers and prices
set -euo pipefail

VERSION=06becc8476ae40d1cb9afe8143e7311e650a301c   # CosyVoice as of 11 December 2026
MODEL=FunAudioLLM/Fun-CosyVoice3-0.5B-2512
REPO=${REPO:-/opt/CosyVoice}
MODEL_DIR=${MODEL_DIR:-/opt/model}
PYTHON=${PYTHON:-python}

case "${1:-}" in
program)
  git clone -q https://github.com/FunAudioLLM/CosyVoice.git "$REPO"
  cd "$REPO"
  git checkout -q "$VERSION"
  git submodule update -q --init --recursive

  # Whisper goes first: its old installer needs setuptools below 81. The big install after it adds what Whisper uses.
  "$PYTHON" -m pip install -q "setuptools<81" wheel
  "$PYTHON" -m pip install -q --no-build-isolation --no-deps openai-whisper==20231117

  # Left out: packages for training, demos and other computers. The voice doesn't use them.
  grep -Ev '^(deepspeed|tensorrt|gradio|grpcio|tensorboard|fastapi-cli|onnxruntime==|--extra-index-url)' \
    requirements.txt | sed 's/ *#.*//' > needed.txt
  "$PYTHON" -m pip install -q --prefer-binary -r needed.txt python-multipart==0.0.20 "huggingface_hub<1"

  # torchaudio's own reader needs system parts that aren't here, so soundfile reads the clips.
  "$PYTHON" - <<'PY'
from pathlib import Path
p = Path("cosyvoice/utils/file_utils.py")
s = p.read_text()
old = "speech, sample_rate = torchaudio.load(wav, backend='soundfile')"
assert s.count(old) == 1, "CosyVoice has changed: check load_wav"
p.write_text(s.replace(old, "import soundfile as _sf; _a, sample_rate = _sf.read(wav, dtype='float32', "
                            "always_2d=True); speech = torch.from_numpy(_a.T.copy())"))
PY
  ;;
model)
  "$PYTHON" - "$MODEL" "$MODEL_DIR" <<'PY'
import sys
from huggingface_hub import snapshot_download
snapshot_download(sys.argv[1], local_dir=sys.argv[2], ignore_patterns=[
    "flow.decoder.estimator*", "llm.rl.pt", "speech_tokenizer_v3.batch.onnx", "asset/*"])  # 4.3 GB we don't use
PY
  # The files that turn "$250" into words. Fetched now, so that waking up never waits for another website.
  "$PYTHON" - <<'PY'
from pathlib import Path
import wetext.wetext as w
w.Normalizer()
p = Path(w.__file__)
s = p.read_text()
old = 'snapshot_download("pengzhendong/wetext")'
assert s.count(old) == 1, "wetext has changed: check its download"
p.write_text(s.replace(old, 'snapshot_download("pengzhendong/wetext", local_files_only=True)'))
PY
  ;;
*) echo "say program or model" >&2; exit 2 ;;
esac
