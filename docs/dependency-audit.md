# Dependency audit – 14 November 2026

Follow-up: R8 and resource shrinking were subsequently enabled and tested. See [optimized release verification](r8-release-verification.md) for measured APK savings and device coverage. The cleanup-only findings below describe the earlier baseline.

Scope: 85 unique binary artifacts on the release runtime classpath at commit 24b9c98 (open-source-license PR). Compared source imports/calls, the resolved dependency graph (excluding constraint-only/BOM edges), published POMs, and classes inside JAR/AAR files. This is a dependency-level audit, not a whole-program reachability analysis or proof that every class in a retained library executes.

## Result and applied cleanup

- Removed the direct release dependency on `androidx.compose.ui:ui-tooling-preview`. There are no `@Preview`, `PreviewParameter`, or `androidx.compose.ui.tooling` references in app sources. Android Studio tooling remains debug-only through `ui-tooling`.
- Replaced the direct `lifecycle-runtime-ktx` declaration with `lifecycle-runtime` at the same 2.10.0 version. App code uses Lifecycle/LifecycleEventObserver, not lifecycleScope or other extensions from this old module. The KTX compatibility artifact still arrives through Activity Compose, so this clarification does not reduce the resolved artifact count.
- After cleanup: **84 release artifacts**, down from 85. No new resolved artifacts or version changes.
- **10 of the original 85 contain no ordinary Java/Kotlin classes**: eight contain no classes at all; Kotlin stdlib-jdk7/jdk8 contain only Java module descriptors. They are compatibility/metadata artifacts, not ten independently executing features. Excluding them manually would mainly cosmetically shorten the list and bypass upstream dependency declarations.
- Keep the attribution generator conservative: it reports resolved release artifacts, including these compatibility modules. This is not a runtime-usage counter.

## What the app directly needs

| Area | Evidence in app code | Decision |
| --- | --- | --- |
| Activity Compose / Core | MainActivity: ComponentActivity, setContent, enableEdgeToEdge, permissions; ContextCompat service startup | Keep |
| Compose UI / Graphics / Material 3 | All screens, sliders, dialogs, icons, typography, drawing | Keep |
| Lifecycle / ViewModel | MainActivity.viewModel; HaulaufViewModel.viewModelScope; ExerciseEditor/ExerciseDetailScreen lifecycle observers | Keep |
| Navigation Compose | HaulaufApp NavHost, composable routes, back stack | Keep |
| DataStore Preferences | PreferencesRepository persists settings, presets and exercise changes | Keep |
| Coil Compose | AsyncImage in exercise list, editor, details and info dialog | Keep |
| Coil GIF | MediaImage configures ImageDecoderDecoder on API 28+ and GifDecoder on API 24–27 | Keep; removing it loses supported animated image decoding |
| Kotlin / coroutines | App-wide Kotlin types; flows, viewModelScope, IO/main dispatching | Keep |
| Compose preview | No source usage | Removed from release |

OkHttp/Okio are not called directly by app code. They are declared dependencies of Coil 2.5.0's `coil-base`. Accompanist Drawable Painter is brought by `coil-compose-base`. Their presence is explained by the image loader, not evidence of an app networking feature. Removing them safely would require changing/replacing the image-loading stack and testing bitmap/GIF/URI/drawable support, including older Android versions. They were not forcibly excluded.

The other AndroidX modules support the selected UI, lifecycle, navigation, persistence and image stack. Keeping a module does not mean all of its contents are needed.

## Separate optimization opportunity

Release currently sets `isMinifyEnabled = false`; resource shrinking is also not enabled. Unused code inside retained libraries is therefore not removed by R8. That is a separate, potentially more meaningful optimization than pruning compatibility module names. No R8/minification change or guessed size saving is included in this cleanup. A future change needs release-mode regression tests for training/TTS/background audio, saved settings, images/GIFs, navigation and license generation.

Reference: [Android release optimization guidance](https://developer.android.com/topic/performance/app-optimization/enable-app-optimization). [Compose tooling documentation](https://developer.android.com/develop/ui/compose/tooling) describes previews as development tools.

## Complete original inventory

“Keep via …” identifies the first app-level dependency on a shortest resolved dependency path after cleanup; it is not a claim of direct app calls to this module. Class counts exclude module-info and build-only lint.jar. Counts describe library inputs, not post-D8/R8 code.

| Original artifact | Ordinary classes | Result / dependency path |
| --- | ---: | --- |
| `androidx.activity:activity-compose:1.12.4` | 35 | Keep via `androidx.activity:activity-compose` |
| `androidx.activity:activity-ktx:1.12.4` | 0 | Compatibility/metadata, no ordinary classes; Keep via `androidx.compose.ui:ui` → `androidx.compose.ui:ui-android` → `androidx.activity:activity-ktx` |
| `androidx.activity:activity:1.12.4` | 126 | Keep via `androidx.activity:activity-compose` → `androidx.activity:activity` |
| `androidx.annotation:annotation-experimental:1.4.1` | 6 | Keep via `androidx.core:core-ktx` → `androidx.core:core` → `androidx.annotation:annotation-experimental` |
| `androidx.annotation:annotation-jvm:1.9.1` | 75 | Keep via `androidx.core:core-ktx` → `androidx.annotation:annotation` → `androidx.annotation:annotation-jvm` |
| `androidx.appcompat:appcompat-resources:1.6.1` | 37 | Keep via `io.coil-kt:coil-gif` → `io.coil-kt:coil-base` → `androidx.appcompat:appcompat-resources` |
| `androidx.arch.core:core-common:2.2.0` | 9 | Keep via `androidx.lifecycle:lifecycle-runtime` → `androidx.lifecycle:lifecycle-runtime-android` → `androidx.arch.core:core-common` |
| `androidx.arch.core:core-runtime:2.2.0` | 5 | Keep via `androidx.lifecycle:lifecycle-runtime` → `androidx.lifecycle:lifecycle-runtime-android` → `androidx.arch.core:core-runtime` |
| `androidx.autofill:autofill:1.0.0` | 1 | Keep via `androidx.compose.ui:ui` → `androidx.compose.ui:ui-android` → `androidx.autofill:autofill` |
| `androidx.collection:collection-jvm:1.5.0` | 162 | Keep via `androidx.core:core-ktx` → `androidx.core:core` → `androidx.collection:collection` → `androidx.collection:collection-jvm` |
| `androidx.collection:collection-ktx:1.5.0` | 0 | Compatibility/metadata, no ordinary classes; Keep via `androidx.navigation:navigation-compose` → `androidx.navigation:navigation-runtime-ktx` → `androidx.navigation:navigation-common-ktx` → `androidx.navigation:navigation-common` → `androidx.collection:collection-ktx` |
| `androidx.compose.animation:animation-android:1.7.0` | 244 | Keep via `androidx.navigation:navigation-compose` → `androidx.compose.animation:animation` → `androidx.compose.animation:animation-android` |
| `androidx.compose.animation:animation-core-android:1.7.0` | 222 | Keep via `androidx.compose.material3:material3` → `androidx.compose.material3:material3-android` → `androidx.compose.animation:animation-core` → `androidx.compose.animation:animation-core-android` |
| `androidx.compose.foundation:foundation-android:1.7.0` | 2127 | Keep via `androidx.compose.material3:material3` → `androidx.compose.material3:material3-android` → `androidx.compose.foundation:foundation` → `androidx.compose.foundation:foundation-android` |
| `androidx.compose.foundation:foundation-layout-android:1.7.0` | 388 | Keep via `androidx.navigation:navigation-compose` → `androidx.compose.foundation:foundation-layout` → `androidx.compose.foundation:foundation-layout-android` |
| `androidx.compose.material3:material3-android:1.3.0` | 1734 | Keep via `androidx.compose.material3:material3` → `androidx.compose.material3:material3-android` |
| `androidx.compose.material:material-icons-core-android:1.7.0` | 293 | Keep via `androidx.compose.material3:material3` → `androidx.compose.material3:material3-android` → `androidx.compose.material:material-icons-core` → `androidx.compose.material:material-icons-core-android` |
| `androidx.compose.material:material-ripple-android:1.7.0` | 46 | Keep via `androidx.compose.material3:material3` → `androidx.compose.material3:material3-android` → `androidx.compose.material:material-ripple` → `androidx.compose.material:material-ripple-android` |
| `androidx.compose.runtime:runtime-android:1.9.2` | 630 | Keep via `androidx.activity:activity-compose` → `androidx.compose.runtime:runtime` → `androidx.compose.runtime:runtime-android` |
| `androidx.compose.runtime:runtime-annotation-android:1.9.2` | 5 | Keep via `androidx.activity:activity-compose` → `androidx.compose.runtime:runtime` → `androidx.compose.runtime:runtime-android` → `androidx.compose.runtime:runtime-annotation` → `androidx.compose.runtime:runtime-annotation-android` |
| `androidx.compose.runtime:runtime-saveable-android:1.9.2` | 23 | Keep via `androidx.activity:activity-compose` → `androidx.compose.runtime:runtime-saveable` → `androidx.compose.runtime:runtime-saveable-android` |
| `androidx.compose.ui:ui-android:1.9.2` | 1636 | Keep via `androidx.compose.ui:ui` → `androidx.compose.ui:ui-android` |
| `androidx.compose.ui:ui-geometry-android:1.9.2` | 19 | Keep via `androidx.compose.ui:ui` → `androidx.compose.ui:ui-android` → `androidx.compose.ui:ui-geometry` → `androidx.compose.ui:ui-geometry-android` |
| `androidx.compose.ui:ui-graphics-android:1.9.2` | 311 | Keep via `androidx.compose.ui:ui-graphics` → `androidx.compose.ui:ui-graphics-android` |
| `androidx.compose.ui:ui-text-android:1.9.2` | 424 | Keep via `androidx.compose.ui:ui` → `androidx.compose.ui:ui-android` → `androidx.compose.ui:ui-text` → `androidx.compose.ui:ui-text-android` |
| `androidx.compose.ui:ui-tooling-preview-android:1.9.2` | 17 | Removed: unused preview tooling |
| `androidx.compose.ui:ui-unit-android:1.9.2` | 49 | Keep via `androidx.compose.ui:ui` → `androidx.compose.ui:ui-android` → `androidx.compose.ui:ui-unit` → `androidx.compose.ui:ui-unit-android` |
| `androidx.compose.ui:ui-util-android:1.9.2` | 8 | Keep via `androidx.compose.ui:ui` → `androidx.compose.ui:ui-android` → `androidx.compose.ui:ui-util` → `androidx.compose.ui:ui-util-android` |
| `androidx.concurrent:concurrent-futures:1.1.0` | 19 | Keep via `androidx.core:core-ktx` → `androidx.core:core` → `androidx.concurrent:concurrent-futures` |
| `androidx.core:core-ktx:1.17.0` | 129 | Keep via `androidx.core:core-ktx` |
| `androidx.core:core-viewtree:1.0.0` | 1 | Keep via `androidx.core:core-ktx` → `androidx.core:core` → `androidx.core:core-viewtree` |
| `androidx.core:core:1.17.0` | 936 | Keep via `androidx.core:core-ktx` → `androidx.core:core` |
| `androidx.customview:customview-poolingcontainer:1.0.0` | 3 | Keep via `androidx.compose.ui:ui` → `androidx.compose.ui:ui-android` → `androidx.customview:customview-poolingcontainer` |
| `androidx.datastore:datastore-core:1.0.0` | 49 | Keep via `androidx.datastore:datastore-preferences` → `androidx.datastore:datastore` → `androidx.datastore:datastore-core` |
| `androidx.datastore:datastore-preferences-core:1.0.0` | 384 | Keep via `androidx.datastore:datastore-preferences` → `androidx.datastore:datastore-preferences-core` |
| `androidx.datastore:datastore-preferences:1.0.0` | 8 | Keep via `androidx.datastore:datastore-preferences` |
| `androidx.datastore:datastore:1.0.0` | 14 | Keep via `androidx.datastore:datastore-preferences` → `androidx.datastore:datastore` |
| `androidx.emoji2:emoji2:1.4.0` | 112 | Keep via `androidx.compose.ui:ui` → `androidx.compose.ui:ui-android` → `androidx.emoji2:emoji2` |
| `androidx.exifinterface:exifinterface:1.3.6` | 13 | Keep via `io.coil-kt:coil-gif` → `io.coil-kt:coil-base` → `androidx.exifinterface:exifinterface` |
| `androidx.graphics:graphics-path:1.0.1` | 13 | Keep via `androidx.compose.ui:ui-graphics` → `androidx.compose.ui:ui-graphics-android` → `androidx.graphics:graphics-path` |
| `androidx.interpolator:interpolator:1.0.0` | 4 | Keep via `androidx.core:core-ktx` → `androidx.core:core` → `androidx.interpolator:interpolator` |
| `androidx.lifecycle:lifecycle-common-java8:2.10.0` | 0 | Compatibility/metadata, no ordinary classes; Keep via `androidx.compose.material3:material3` → `androidx.compose.material3:material3-android` → `androidx.lifecycle:lifecycle-common-java8` |
| `androidx.lifecycle:lifecycle-common-jvm:2.10.0` | 38 | Keep via `androidx.activity:activity-compose` → `androidx.lifecycle:lifecycle-common` → `androidx.lifecycle:lifecycle-common-jvm` |
| `androidx.lifecycle:lifecycle-livedata-core:2.10.0` | 9 | Keep via `androidx.lifecycle:lifecycle-viewmodel-compose` → `androidx.lifecycle:lifecycle-viewmodel-compose-android` → `androidx.lifecycle:lifecycle-viewmodel-savedstate` → `androidx.lifecycle:lifecycle-viewmodel-savedstate-android` → `androidx.lifecycle:lifecycle-livedata-core` |
| `androidx.lifecycle:lifecycle-process:2.10.0` | 10 | Keep via `androidx.compose.ui:ui` → `androidx.compose.ui:ui-android` → `androidx.emoji2:emoji2` → `androidx.lifecycle:lifecycle-process` |
| `androidx.lifecycle:lifecycle-runtime-android:2.10.0` | 30 | Keep via `androidx.lifecycle:lifecycle-runtime` → `androidx.lifecycle:lifecycle-runtime-android` |
| `androidx.lifecycle:lifecycle-runtime-compose-android:2.10.0` | 24 | Keep via `androidx.activity:activity-compose` → `androidx.lifecycle:lifecycle-runtime-compose` → `androidx.lifecycle:lifecycle-runtime-compose-android` |
| `androidx.lifecycle:lifecycle-runtime-ktx-android:2.10.0` | 0 | Compatibility/metadata, no ordinary classes; Keep via `androidx.activity:activity-compose` → `androidx.lifecycle:lifecycle-runtime-compose` → `androidx.lifecycle:lifecycle-runtime-compose-android` → `androidx.lifecycle:lifecycle-runtime-ktx` → `androidx.lifecycle:lifecycle-runtime-ktx-android` |
| `androidx.lifecycle:lifecycle-viewmodel-android:2.10.0` | 46 | Keep via `androidx.activity:activity-compose` → `androidx.lifecycle:lifecycle-viewmodel` → `androidx.lifecycle:lifecycle-viewmodel-android` |
| `androidx.lifecycle:lifecycle-viewmodel-compose-android:2.10.0` | 9 | Keep via `androidx.lifecycle:lifecycle-viewmodel-compose` → `androidx.lifecycle:lifecycle-viewmodel-compose-android` |
| `androidx.lifecycle:lifecycle-viewmodel-ktx:2.10.0` | 0 | Compatibility/metadata, no ordinary classes; Keep via `androidx.compose.ui:ui` → `androidx.compose.ui:ui-android` → `androidx.lifecycle:lifecycle-viewmodel-ktx` |
| `androidx.lifecycle:lifecycle-viewmodel-savedstate-android:2.10.0` | 25 | Keep via `androidx.lifecycle:lifecycle-viewmodel-compose` → `androidx.lifecycle:lifecycle-viewmodel-compose-android` → `androidx.lifecycle:lifecycle-viewmodel-savedstate` → `androidx.lifecycle:lifecycle-viewmodel-savedstate-android` |
| `androidx.navigation:navigation-common-ktx:2.7.7` | 0 | Compatibility/metadata, no ordinary classes; Keep via `androidx.navigation:navigation-compose` → `androidx.navigation:navigation-runtime-ktx` → `androidx.navigation:navigation-common-ktx` |
| `androidx.navigation:navigation-common:2.7.7` | 96 | Keep via `androidx.navigation:navigation-compose` → `androidx.navigation:navigation-runtime-ktx` → `androidx.navigation:navigation-common-ktx` → `androidx.navigation:navigation-common` |
| `androidx.navigation:navigation-compose:2.7.7` | 60 | Keep via `androidx.navigation:navigation-compose` |
| `androidx.navigation:navigation-runtime-ktx:2.7.7` | 0 | Compatibility/metadata, no ordinary classes; Keep via `androidx.navigation:navigation-compose` → `androidx.navigation:navigation-runtime-ktx` |
| `androidx.navigation:navigation-runtime:2.7.7` | 56 | Keep via `androidx.navigation:navigation-compose` → `androidx.navigation:navigation-runtime-ktx` → `androidx.navigation:navigation-runtime` |
| `androidx.navigationevent:navigationevent-android:1.0.2` | 29 | Keep via `androidx.activity:activity-compose` → `androidx.activity:activity` → `androidx.navigationevent:navigationevent` → `androidx.navigationevent:navigationevent-android` |
| `androidx.navigationevent:navigationevent-compose-android:1.0.2` | 12 | Keep via `androidx.activity:activity-compose` → `androidx.navigationevent:navigationevent-compose` → `androidx.navigationevent:navigationevent-compose-android` |
| `androidx.profileinstaller:profileinstaller:1.4.0` | 26 | Keep via `androidx.lifecycle:lifecycle-runtime` → `androidx.lifecycle:lifecycle-runtime-android` → `androidx.profileinstaller:profileinstaller` |
| `androidx.savedstate:savedstate-android:1.4.0` | 70 | Keep via `androidx.activity:activity-compose` → `androidx.savedstate:savedstate` → `androidx.savedstate:savedstate-android` |
| `androidx.savedstate:savedstate-compose-android:1.4.0` | 7 | Keep via `androidx.compose.ui:ui` → `androidx.compose.ui:ui-android` → `androidx.savedstate:savedstate-compose` → `androidx.savedstate:savedstate-compose-android` |
| `androidx.savedstate:savedstate-ktx:1.4.0` | 0 | Compatibility/metadata, no ordinary classes; Keep via `androidx.compose.ui:ui` → `androidx.compose.ui:ui-android` → `androidx.savedstate:savedstate-ktx` |
| `androidx.startup:startup-runtime:1.1.1` | 5 | Keep via `androidx.lifecycle:lifecycle-runtime` → `androidx.lifecycle:lifecycle-runtime-android` → `androidx.profileinstaller:profileinstaller` → `androidx.startup:startup-runtime` |
| `androidx.tracing:tracing:1.2.0` | 3 | Keep via `androidx.core:core-ktx` → `androidx.core:core` → `androidx.tracing:tracing` |
| `androidx.vectordrawable:vectordrawable-animated:1.1.0` | 13 | Keep via `io.coil-kt:coil-gif` → `androidx.vectordrawable:vectordrawable-animated` |
| `androidx.vectordrawable:vectordrawable:1.1.0` | 12 | Keep via `io.coil-kt:coil-gif` → `androidx.vectordrawable:vectordrawable-animated` → `androidx.vectordrawable:vectordrawable` |
| `androidx.versionedparcelable:versionedparcelable:1.1.1` | 15 | Keep via `androidx.core:core-ktx` → `androidx.core:core` → `androidx.versionedparcelable:versionedparcelable` |
| `com.google.accompanist:accompanist-drawablepainter:0.32.0` | 7 | Keep via `io.coil-kt:coil-compose` → `io.coil-kt:coil-compose-base` → `com.google.accompanist:accompanist-drawablepainter` |
| `com.google.guava:listenablefuture:1.0` | 1 | Keep via `androidx.core:core-ktx` → `androidx.core:core` → `com.google.guava:listenablefuture` |
| `com.squareup.okhttp3:okhttp:4.12.0` | 317 | Keep via `io.coil-kt:coil-gif` → `io.coil-kt:coil-base` → `com.squareup.okhttp3:okhttp` |
| `com.squareup.okio:okio-jvm:3.6.0` | 107 | Keep via `io.coil-kt:coil-gif` → `io.coil-kt:coil-base` → `com.squareup.okio:okio` → `com.squareup.okio:okio-jvm` |
| `io.coil-kt:coil-base:2.5.0` | 264 | Keep via `io.coil-kt:coil-gif` → `io.coil-kt:coil-base` |
| `io.coil-kt:coil-compose-base:2.5.0` | 49 | Keep via `io.coil-kt:coil-compose` → `io.coil-kt:coil-compose-base` |
| `io.coil-kt:coil-compose:2.5.0` | 9 | Keep via `io.coil-kt:coil-compose` |
| `io.coil-kt:coil-gif:2.5.0` | 24 | Keep via `io.coil-kt:coil-gif` |
| `io.coil-kt:coil:2.5.0` | 5 | Keep via `io.coil-kt:coil-compose` → `io.coil-kt:coil` |
| `org.jetbrains.kotlin:kotlin-stdlib-jdk7:1.9.10` | 0 | Compatibility/metadata, no ordinary classes; Keep via `io.coil-kt:coil-compose` → `org.jetbrains.kotlin:kotlin-stdlib-jdk8` → `org.jetbrains.kotlin:kotlin-stdlib-jdk7` |
| `org.jetbrains.kotlin:kotlin-stdlib-jdk8:1.9.10` | 0 | Compatibility/metadata, no ordinary classes; Keep via `io.coil-kt:coil-compose` → `org.jetbrains.kotlin:kotlin-stdlib-jdk8` |
| `org.jetbrains.kotlin:kotlin-stdlib:2.2.10` | 969 | Keep via `org.jetbrains.kotlin:kotlin-stdlib` |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0` | 7 | Keep via `androidx.lifecycle:lifecycle-runtime` → `androidx.lifecycle:lifecycle-runtime-android` → `org.jetbrains.kotlinx:kotlinx-coroutines-android` |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.9.0` | 825 | Keep via `androidx.activity:activity-compose` → `org.jetbrains.kotlinx:kotlinx-coroutines-core` → `org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm` |
| `org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:1.7.3` | 225 | Keep via `androidx.lifecycle:lifecycle-viewmodel-compose` → `androidx.lifecycle:lifecycle-viewmodel-compose-android` → `org.jetbrains.kotlinx:kotlinx-serialization-core` → `org.jetbrains.kotlinx:kotlinx-serialization-core-jvm` |
| `org.jetbrains:annotations:23.0.0` | 57 | Keep via `org.jetbrains.kotlin:kotlin-stdlib` → `org.jetbrains:annotations` |
| `org.jspecify:jspecify:1.0.0` | 4 | Keep via `androidx.core:core-ktx` → `androidx.core:core` → `org.jspecify:jspecify` |

## Validation

- Release APK build (including lintVital) successful after cleanup.
- 17 JVM unit tests passed, zero failures/errors.
- Inspected the generated release APK: offline attribution inventory contains 84 entries; the removed preview module is absent.
- Original vs cleaned APK DEX totals: 22,785,788 vs 22,772,316 bytes uncompressed; 7,856,532 vs 7,851,221 compressed. The compressed code saving is **5,311 bytes**, not a major app-size reduction. Signature/alignment overhead is excluded from this comparison.
- No code-minification change, runtime-library upgrade, UI behavior change or forced transitive exclusion.
- No new device regression run for this dependency-only cleanup; earlier device tests validated the unchanged app functionality. Changes are local on codex/dependency-audit and have not been pushed or installed.
