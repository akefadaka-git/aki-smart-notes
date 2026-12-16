# Android Toolchain and Compatibility Baseline

- Phase: A2
- Status: Compatibility-aligned baseline; CI validation pending for this revision

## Selected versions

| Component | Version | Compatibility basis |
|---|---:|---|
| Android Gradle Plugin | 9.4.0 | Stable AGP 9.4 release; supports API 37 |
| Gradle Wrapper | 9.6.0 | AGP 9.4 minimum Gradle version |
| JDK | 17 | AGP 9.4 required/default JDK |
| Kotlin Gradle plugin | 2.5.0 | Fully supported with AGP through 9.4.1 and Gradle through 9.8.1 |
| Compose compiler plugin | 2.5.0 | Must match Kotlin compiler |
| Compose BOM | 2026.12.00 | Current project dependency baseline |
| compileSdk | 37.1 | Compose 1.13.1 AAR metadata requires API 37.1; platform package 37.2 supplies it |
| targetSdk | 37 | Initial target baseline; recheck release policy |
| minSdk | 26 | Initial compatibility assumption; validate with audience and dependencies |
| Room | 2.8.5 | Pinned stable dependency |
| WorkManager | 2.12.0 | Pinned stable dependency |
| Activity Compose | 1.13.0 | Pinned stable dependency |
| Lifecycle ViewModel Compose | 2.11.1 | Pinned stable dependency |
| KSP | 2.3.15 | Independently versioned KSP2; apply only where processors are needed |

## Kotlin / AGP integration

AGP 9.x provides built-in Kotlin support. Do not also apply the legacy `org.jetbrains.kotlin.android` plugin to Android modules. Apply `org.jetbrains.kotlin.plugin.compose` to modules using Compose, at the same version as Kotlin.

Kotlin 2.5.0's published compatibility range includes AGP 9.4.1 and Gradle 9.8.1; the selected AGP 9.4.0 / Gradle 9.6.0 pair is inside those bounds. AGP 9.4 requires JDK 17 and Gradle 9.6.0.

KSP 2.3.x is independently versioned from Kotlin. It is declared centrally but should only be applied in modules that require processors. Confirm processor compatibility in CI before introducing generated Room/Hilt code.

## CI runtime

GitHub Actions provisions Ubuntu, Temurin JDK 17, the checked-in Gradle Wrapper, Android platform 37.2 (API 37.1), build-tools 36.0.0, and platform-tools. It runs `./gradlew --no-daemon clean test lint assembleDebug`, then uploads the debug APK and available validation reports for 14 days. Gradle's setup action validates the checked-in Wrapper JAR against official Gradle checksums.

## Gradle Wrapper integrity

The Wrapper files are sourced from the official Gradle `v9.6.0` release. The wrapper properties pin the binary distribution URL and the official SHA-256:
`bbaeb2fef8710818cf0e261201dab964c572f92b942812df0c3620d62a529a01`.

The official release-checksum page lists Wrapper JAR SHA-256:
`497c8c2a7e5031f6aa847f88104aa80a93532ec32ee17bdb8d1d2f67a194a9c7`.
CI uses `gradle/actions/setup-gradle` with `validate-wrappers: true` to validate it on every run.

## Compatibility references

- AGP 9.4 release notes: https://developer.android.com/build/releases/agp-9-4-0-release-notes
- AGP compatibility table: https://developer.android.com/build/releases/about-agp
- Kotlin / Gradle / AGP compatibility: https://kotlinlang.org/docs/gradle-configure-project.html
- Gradle release checksums: https://gradle.org/release-checksums/
- Gradle Wrapper security: https://docs.gradle.org/current/userguide/securing_build_tool.html
- Compose compiler: https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler
- KSP: https://kotlinlang.org/docs/ksp-overview.html
