# Android Toolchain and Compatibility Baseline

- Phase: A2
- Status: Proposed implementation baseline; CI validation required

## Selected versions

| Component | Version | Basis |
|---|---:|---|
| Android Gradle Plugin | 9.5.3 | Published stable patch release; supports API 37 |
| Gradle | 9.6.0 | AGP 9.5 minimum Gradle |
| JDK | 17 | AGP 9.5 required/default JDK |
| Kotlin | 2.4.10 | Version used in the current official AGP 9.5 configuration example |
| Compose compiler plugin | 2.4.10 | Must match Kotlin compiler |
| Compose BOM | 2026.12.00 | Current Android Developers setup guidance |
| compileSdk | 37.1 | Compose 1.13.1 AAR metadata requires API 37.1; supported by AGP 9.5.3 |
| targetSdk | 37 | Initial target baseline; recheck release policy |
| minSdk | 26 | Initial compatibility assumption; validate with audience and dependencies |
| Room | 2.8.5 | Stable release listed by Android Developers |
| WorkManager | 2.12.0 | Stable release listed by Android Developers |
| Activity Compose | 1.13.0 | Current setup guidance |
| Lifecycle ViewModel Compose | 2.11.1 | Current setup guidance |
| KSP | 2.3.15 | Standalone KSP2; apply only where processors are needed |

## Kotlin / AGP integration
AGP 9.x provides built-in Kotlin support. Do not also apply the legacy `org.jetbrains.kotlin.android` plugin to Android modules. Apply `org.jetbrains.kotlin.plugin.compose` to modules using Compose, at the same version as Kotlin.

KSP 2.x is independently versioned from Kotlin. It is declared centrally but should only be applied in modules that require processors. Confirm processor compatibility in CI before introducing generated Room/Hilt code.

## CI runtime
GitHub Actions provisions Ubuntu, Temurin JDK 17, Gradle 9.6.0, Android platform 37.2 package (API 37.1), build-tools 36.0.0, and platform-tools. It runs `clean test lint assembleDebug`.

## Wrapper status
The Android 17 SDK platform package is named `platforms;android-37.2` supplies the API 37.1 platform required by the selected Compose BOM. The 37.0 package is insufficient for Compose 1.13.1.\n\nThe repository does not yet contain `gradlew`, `gradlew.bat`, or `gradle-wrapper.jar`. CI currently uses the pinned Gradle installation directly. A trusted Gradle Wrapper bootstrap and checksum verification remain required before developer-ready status.

## Compatibility references
- AGP 9.5.0 compatibility/release notes: https://developer.android.com/build/releases/agp-9-5-0-release-notes
- AGP compatibility: https://developer.android.com/build/releases/about-agp
- Compose compiler: https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler
- Kotlin 2.4.10: https://kotlinlang.org/docs/whatsnew24.html
- KSP: https://kotlinlang.org/docs/ksp-overview.html
- Room: https://developer.android.com/jetpack/androidx/releases/room
- WorkManager: https://developer.android.com/jetpack/androidx/releases/work
