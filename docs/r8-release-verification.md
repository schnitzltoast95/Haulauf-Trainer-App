# Optimized release verification — 14 November 2026

Release builds now enable R8 and resource shrinking using the existing optimized Android defaults. No additional keep rules or dependency upgrades were needed. Settings also uses the same left-hand back arrow as the other screens.

## APK size

Both APKs were aligned and signed with the same existing release key. Baseline: dependency-cleanup commit `c1a6140`; optimized: that baseline plus R8/resource shrinking and the settings back arrow.

| Artifact | Bytes | Decimal MB |
| --- | ---: | ---: |
| Before | 9,330,840 | 9.33 |
| Optimized | 2,701,169 | 2.70 |
| Reduction | 6,629,671 | 71.05% |

These are APK file sizes, not installed storage or memory usage. The signed APK and matching production `mapping.txt` are archived locally under `release-artifacts/r8-optimized/`, outside the source checkout.

## Verification

- Release assembly, including release lint checks, succeeded. All 17 existing JVM unit tests passed (zero failures/errors).
- A separate, non-debuggable, minified and resource-shrunk release package was installed on the connected Android 16 device. Only its application ID and signing configuration differed from production for test isolation.
- Training completed twice; pause/resume and background operation worked. The foreground service existed during training and stopped after completion. The user confirmed announcements and signal sounds were normal.
- Saved training and voice selection survived app restart. The training editor also restored its preset and values after background process termination; the process ID changed.
- Statistics recorded the two completed sessions and 16 calls. Weekly challenge and badge overview/collection rendered.
- Historical illustrations rendered. An imported two-frame GIF persisted after restart and visibly animated (alternating yellow/blue pixels across captured frames).
- English/German settings navigation and offline license list/detail worked. The final APK retains the generated attribution inventory for 84 resolved release artifacts.
- The exact signed production APK was installed as an update to the normal app. Launch, settings display and the new left back arrow were checked. The isolated test app and imported test fixture were removed afterward.

Device evidence and build logs are local under `test-runs/r8/`. Tests cover the workflows above, not every possible device or input. Android 24–27's separate GIF decoder path was not exercised on this Android 16 device.
