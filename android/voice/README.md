# ZONOS3-Mini as Xavier's on-phone voice

Drop-in code that runs Zyphra's ZONOS3-Mini on the phone, so Xavier can talk without the Colab or Modal server.
If the on-phone voice can't speak, Xavier uses your CosyVoice 3 server, then Alibaba Cloud, so it never goes silent.
This folder holds only the voice code. The Android app's own project (Gradle files, `app/`) isn't in this repo
yet, so steps 1 to 3 below are done in the app's project.

## What ZONOS3-Mini is (checked on Zyphra's own pages, 24 Dec 2026)

- **Licence:** the weights are Apache 2.0 (Hugging Face model card and Zyphra's blog). The code is MIT (GitHub README).
  Both allow use in an app you publish. Ship Zyphra's `LICENSE` and `NOTICE` with Xavier.
- **Size:** 800M parameters, 100M used per word (a mixture of experts). The phone build of the model,
  `backbone-ptq.gguf`, is 0.66 GB. The decoder `zac-keep2.gguf` is also needed, plus `spk-encoder.gguf`
  for making the voice from a clip (no file sizes are listed for those two).
- **Voice:** 43 languages. It copies a voice from up to 60 s of speech, with no transcript needed. Output is 44.1 kHz.
- **Phones:** Zyphra's C++ engine (`servers/ggml`) runs on CPU or Vulkan with no Python. Zyphra doesn't publish
  an Android build. Their only phone figure is from a browser (WebGPU) on a Pixel 9: speech starts in under 570 ms.

Sources: https://huggingface.co/Zyphra/ZONOS3-Mini, https://www.zyphra.com/our-work/zonos3-mini,
https://github.com/Zyphra/ZONOS3-Mini (servers/ggml/README.md).

## How it works on the phone

```
XavierVoice.speak(reply)
  1. Zonos3Voice -> Zonos3Engine: Zyphra's zonos3-server, run by Xavier on 127.0.0.1 with a random key
                    streams float32 44.1 kHz -> 16-bit -> VoiceMaster polish -> AudioTrack, mouth levels to the face
  2. CosyVoiceVoice (your CosyVoice 3 server), if its link and key are saved
  3. QwenVoice (Alibaba Cloud), if its key is saved
```

Android only lets an app run programs it ships as native libraries, so the engine goes in the APK as
`libzonos3server.so` and the clone tool as `libzonos3spk.so`. The model files are downloaded once on the phone.

## Files

- `build/build-android.sh`: builds the engine for arm64 phones on your PC and copies it into your app.
- `build/android-textnorm-target.patch`: a 10-line CMake change so the engine's Rust text part builds
  for the phone instead of the PC. The script applies it.
- `alibaba/`: `VoiceMaster.kt`, `AlibabaCloud.kt` (QwenVoice) and `CosyVoiceServer.kt`, the existing voices
  the new code falls back to, so the folder is complete.
- `zonos/Zonos3Files.kt`: downloads the model files from Zyphra's Hugging Face page (resumes a cut download).
- `zonos/Zonos3Engine.kt`: starts and stops the engine on the phone.
- `zonos/Zonos3Voice.kt`: speaks, same shape as `QwenVoice` and `CosyVoiceVoice` (`speak`, `stop`).
- `zonos/Zonos3Clone.kt`: makes Xavier's voice from a WAV clip or recorded samples.
- `zonos/XavierVoice.kt`: the one voice Xavier calls, with the fallbacks.
- `voices/VoicePack.kt`, `voices/VoicePicker.kt`: the voices people can choose, and the list they choose from.
- `tests/`: the checks that were run (a stand-in engine and stand-in Android classes; the paths in them point
  to the computer they ran on).

## Adding it to Xavier

1. **Build the engine** on your PC (Android Studio's NDK r27+, CMake, Ninja, git, Rust):

       rustup target add aarch64-linux-android
       ANDROID_NDK_HOME=~/Android/Sdk/ndk/<version> ./android/voice/build/build-android.sh <your app module>

   That puts `libzonos3server.so` and `libzonos3spk.so` in `app/src/main/jniLibs/arm64-v8a/`.
   Add `--vulkan` later to try the phone's GPU (then set `engine.useGpu = true`).

2. **app/build.gradle.kts**:

   ```kotlin
   android {
       defaultConfig { ndk { abiFilters += "arm64-v8a" } }
       packaging { jniLibs { useLegacyPackaging = true } }   // unpacks the engine so Android can run it
   }
   ```

3. **Copy the Kotlin files**: `zonos/` into `app/src/main/java/com/xavieros/companion/zonos/` and `alibaba/` into
   `app/src/main/java/com/xavieros/companion/alibaba/` (skip any you already have). If the app is Java only, add
   the Kotlin Android plugin (`org.jetbrains.kotlin.android`) first.

4. **Download the model** once, from a settings button, preferably on Wi-Fi (about 1 GB):

   ```kotlin
   Zonos3Files.download(context, Zonos3Files.REQUIRED + Zonos3Files.FOR_CLONING) { name, done, total -> /* progress */ }
   ```

5. **Make Xavier's voice** from 10 to 20 s of deep, calm speech by one person (yours, or someone who agreed):

   ```kotlin
   Zonos3Clone.fromWav(context, clipWav)     // or fromSamples(context, floats44k) straight from AudioRecord
   voice.restart()                           // picks up the new voice
   ```

   After that you can delete `spk-encoder.gguf`. Without a cloned voice, ZONOS3 picks a different voice each time.

6. **Speak**, in the foreground service, off the main thread:

   ```kotlin
   val voice = XavierVoice(context)          // keep one
   voice.speak(replyText) { level -> face.mouthOpen = level }
   voice.stop()                              // when the user talks over Xavier
   voice.shutdown()                          // in onDestroy
   ```

   The first reply waits while the engine loads the model. To hide that, call `voice.engine.start()` when the
   service starts.

## Letting people pick a voice

`voices/VoicePicker.kt` is a ready-made list for the settings screen: Xavier's own voice, p225, p227 and p228, each with
a sample to play, and the credits their licence asks for. The choice is saved, and the next reply uses it.

1. Copy `voices/` here into `app/src/main/java/com/xavieros/companion/voices/`.
2. Copy `voices.json` and the `.wav` files from the repo's top-level `voices/` into `app/src/main/assets/voices/`.
3. Open it from a button: `VoicePicker(this).show { voice.stop() }`

It works with both engines. CosyVoice is asked for the voice by name. ZONOS3 makes its own copy of a picked voice from
the clip the first time, which takes several seconds and needs `spk-encoder.gguf`, so keep that file. Without it, the
CosyVoice server speaks in the picked voice, and Xavier's own on-phone voice steps in only if the server can't.
Alibaba's voice doesn't change with the picker.

`tests/run-voice-picker-test.sh` checks all of this on a computer with stand-in Android classes and a stand-in engine.
It hasn't run on a phone.

## Tested here, and not

- **Built:** Zyphra's engine (zonos3-server, spk-encoder-cli) compiles from source on Linux with its pinned
  ggml 0.27.0 and Zyphra's own ggml patches. It does not build with the newest ggml: Zyphra adds a ggml operation
  in a patch, so keep their pinned submodule. The build script does.
- **Rust text part for phones:** Zyphra's text normalizer builds for Android ARM64 (aarch64-linux-android) and
  exports its C functions, so the part of the engine that isn't C++ is ready for the phone.
- **Patch:** the CMake change applies to Zyphra's current CMakeLists and makes cargo build for the chosen target.
- **Kotlin:** compiles (Kotlin 2.0 with stand-in Android classes) and passes 26 checks against a stand-in engine
  that speaks Zyphra's exact HTTP format (`tests/test-output.txt`). The checks cover the download and resume, WAV
  reading, the clip file, streaming and lip-sync, barge-in, fallback to Alibaba, and shutdown. Zyphra's real
  speaker-encoder program read the clip file that the Kotlin code writes.
- **Not tested:** a real phone, the real model and the Android build itself. The Android NDK and Hugging Face are
  blocked from where this was built. So I can't tell you yet how fast it is on your phone, or how much memory it
  needs. Expect well over 1 GB of memory, and use a recent phone with 8 GB or more.
