# OhanMath

**A calculator that shows the answer while you type.** Big dot-matrix numbers, a history you can tap back into, and scientific, unit and everyday tools a swipe away. Black and white, with one red for errors. No internet.

> **Status: planning.** The roadmap below is the plan. Screenshots and the first download come with Phase 1.

## Roadmap

Each phase ships as its own release, and each item is ticked off as it lands.

### Phase 1: the calculator

- [ ] Live result: the answer appears under the expression as you type, before you press `=`.
- [ ] Correct maths: operator precedence, brackets that close themselves, percent that works like a shop till (`200 + 10%` = 220).
- [ ] Display that shrinks long numbers to fit, groups digits (`1 234 567`) and never shows floating-point noise (`0.1 + 0.2` = `0.3`).
- [ ] Backspace deletes one key; hold it to clear everything.
- [ ] History tape: every result is kept on the phone. Tap one to reuse it, swipe to delete it.
- [ ] Long-press the result to copy it, or paste a number in.
- [ ] Haptic keys, readable at arm's length, with screen-reader labels.

### Phase 2: scientific and units

- [ ] Scientific panel (swipe up or turn the phone): sin, cos, tan and their inverses in degrees or radians, log, ln, powers, roots, factorial, π, e.
- [ ] Memory keys: M+, M−, MR, MC.
- [ ] Edit anywhere: move the cursor inside the expression to fix a typo.
- [ ] Unit converter: length, area, volume, mass, temperature, speed, time, data and fuel economy, both directions at once.

### Phase 3: everyday tools

- [ ] Tip and split: bill, tip and number of people.
- [ ] Discount, VAT and loan repayments.
- [ ] Date maths: days between two dates, or a date plus N days.
- [ ] Programmer mode: decimal, hex, octal and binary, with bitwise operators.
- [ ] Graph `y = f(x)` with pinch to zoom.
- [ ] Quick Settings tile that opens the calculator straight from the shade.

## Privacy

OhanMath has no internet permission, no accounts, ads or analytics. Your history stays on your phone.

## Build

You need JDK 17 or newer and the Android SDK with platform 37.1.

```bash
./gradlew :core:test            # maths engine tests, no phone needed
./gradlew :app:installDebug     # to a phone connected by USB
```

## License

[GNU General Public License v3.0](LICENSE).
