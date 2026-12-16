# A2 Validation Plan

## Required CI checks
- Resolve the pinned Gradle Wrapper distribution with SHA-256 verification.
- Validate the Gradle Wrapper JAR against official Gradle checksums.
- Resolve pinned AGP / Kotlin / Compose toolchain.
- Compile all configured Android modules.
- Run unit tests across modules.
- Run Android Lint.
- Assemble the debug APK.
- Print and verify exact checked-out Git SHA.
- Upload the debug APK and available test/lint reports.
- Publish tested SHA and task result in Actions job summary.

## Acceptance criteria

| ID | Criterion | Evidence |
|---|---|---|
| A2-01 | Repository state/access assessed | Repository assessment |
| A2-02 | Unique app namespace/application ID configured | `:app` Gradle configuration |
| A2-03 | Toolchain pinned and compatibility documented | Version catalog and toolchain document |
| A2-04 | Modular project structure created | Settings and module build files |
| A2-05 | Domain Note baseline implemented | Note model and unit test |
| A2-06 | Compose launch surface created | Activity and notes feature |
| A2-07 | Free GitHub Actions workflow added | android-validation.yml |
| A2-08 | Exact-SHA checkout guard included | Workflow SHA check |
| A2-09 | Unit tests, lint, and debug assembly pass | Run 49815685204 passed on SHA 7d4bbef928ce9e8f2d148749864a20bd9dbe7b2b using the earlier AGP 9.5.3 / Kotlin 2.4.10 baseline; the new AGP 9.4.0 / Kotlin 2.5.0 baseline requires fresh CI evidence |
| A2-10 | Wrapper scripts/JAR checked in and checksum-verified | Wrapper files added from Gradle v9.6.0; final verification is the next Actions gate |

A2 cannot be marked complete until A2-09 passes on the final pinned toolchain, A2-10 has passing CI evidence, and SDK/application identity assumptions are reviewed.
