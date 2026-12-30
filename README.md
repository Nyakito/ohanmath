# OhanMath

**A calculator that shows the answer while you type.** Big dot-matrix numbers, a history you can tap back into, and scientific keys, a unit converter and everyday tools one tap away. Black and white, with one red for errors. No internet.

<p align="center">
  <a href="https://github.com/Nyakito/ohanmath/releases/latest/download/OhanMath.apk"><b>Download OhanMath (APK)</b></a> · <a href="https://github.com/Nyakito/ohanmath/releases/latest">What's new</a>
</p>

<p align="center">
  <img src="docs/screenshots/live.png" width="23%" alt="The answer appears while you type" />
  <img src="docs/screenshots/result.png" width="23%" alt="A result in big dot-matrix digits" />
  <img src="docs/screenshots/history.png" width="23%" alt="The history tape" />
  <img src="docs/screenshots/error.png" width="23%" alt="An error, in plain words" />
</p>
<p align="center">
  <img src="docs/screenshots/scientific.png" width="23%" alt="The scientific keys" />
  <img src="docs/screenshots/edit.png" width="23%" alt="Fixing a digit in the middle of a sum" />
  <img src="docs/screenshots/units.png" width="23%" alt="The unit converter" />
  <img src="docs/screenshots/tip.png" width="23%" alt="Tip and split a bill" />
</p>
<p align="center">
  <img src="docs/screenshots/loan.png" width="23%" alt="Loan repayments" />
  <img src="docs/screenshots/dates.png" width="23%" alt="Days between two dates" />
  <img src="docs/screenshots/programmer.png" width="23%" alt="Programmer mode with bitwise operators" />
  <img src="docs/screenshots/graph.png" width="23%" alt="A graph of sin x" />
</p>

**Status: all three phases are out.** [Download the latest release](https://github.com/Nyakito/ohanmath/releases/latest).

## How to use it

- Type a sum. The answer appears in grey underneath; press `=` to keep it.
- **Hold the result** to copy it. **Hold the sum** to paste a number in.
- **Delete** removes one key; **hold it** to clear everything.
- The clock button opens your **history**. Tap a sum to use its answer again, or swipe it away.
- **Tap anywhere in the sum** to put the red cursor there; keys and delete then work at the cursor.
- **f(x)** opens the scientific keys. **INV** turns sin, cos, tan into their inverses, ln into eˣ, log into 10ˣ and x² into x³. **DEG** switches to radians.
- **M+ / M−** add the number on screen to memory or take it away, **MR** puts it in the sum, **MC** clears it. **Ans** is the last answer.
- The ruler opens **Units**. Pick a kind and two units, type into either side, and **Use** sends the answer back to the calculator.
- The sliders button opens **Settings**: pick the app's name (OhanMath, Calculator, Calc or Maths), set degrees or radians, and clear the history or memory.

## Roadmap

Each phase ships as its own release, and each item is ticked off as it lands.

### Phase 1: the calculator

- [x] Live result: the answer appears under the expression as you type, before you press `=`.
- [x] Correct maths: operator precedence, brackets that close themselves, percent that works like a shop till (`200 + 10%` = 220).
- [x] Display that shrinks long numbers to fit, groups digits the way your phone does (`1,234,567`) and never shows floating-point noise (`0.1 + 0.2` = `0.3`).
- [x] Backspace deletes one key; hold it to clear everything.
- [x] History tape: every result is kept on the phone. Tap one to reuse it, swipe to delete it.
- [x] Long-press the result to copy it, or paste a number in.
- [x] Haptic keys, readable at arm's length, with screen-reader labels.

### Phase 2: scientific and units

- [x] Scientific keys (the f(x) button): sin, cos, tan and their inverses in degrees or radians, log, ln, powers, roots, factorial, π, e.
- [x] Memory keys: M+, M−, MR, MC.
- [x] Edit anywhere: move the cursor inside the expression to fix a typo.
- [x] Unit converter: length, area, volume, mass, temperature, speed, time, data and fuel economy, both directions at once.

### Phase 3: everyday tools

- [x] Tip and split: bill, tip and number of people.
- [x] Discount, VAT and loan repayments.
- [x] Date maths: days between two dates, or a date plus N days.
- [x] Programmer mode: decimal, hex, octal and binary, with bitwise operators.
- [x] Graph `y = f(x)` with pinch to zoom.
- [x] Quick Settings tile that opens the calculator straight from the shade.

## Install

You need an Android phone running **Android 10 or newer**.

1. On your phone, tap **[Download OhanMath.apk](https://github.com/Nyakito/ohanmath/releases/latest/download/OhanMath.apk)**. It's always the newest version.
2. Open it, allow installs from your browser or file manager when Android asks, and tap **Install**.
3. To update, install the new APK over the old one. Your history is kept.

## Privacy

OhanMath has no internet permission, no accounts, ads or analytics. Your history stays on your phone.

## Build

You need JDK 17 or newer and the Android SDK with platform 37.1.

```bash
./gradlew :core:test            # maths engine tests, no phone needed
./gradlew :app:installDebug     # to a phone connected by USB
./gradlew :app:assembleRelease  # app/build/outputs/apk/release/app-release.apk
```

The maths lives in `core/` as plain Kotlin (`Calc` parses and evaluates with exact decimals, `Entry` is what each key does, `Format` writes numbers, `Tools` and `Graph` back the everyday tools), so it is tested without a phone. The screens are Jetpack Compose in `app/`, drawn with the Ohan UI kit in `ui/Kit.kt`.

To sign a release with your own key, put `store=`, `alias=` and `password=` in `signing/signing.properties` (ignored by git).

## License

[GNU General Public License v3.0](LICENSE).
