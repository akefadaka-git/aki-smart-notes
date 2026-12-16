# A2 Validation Plan

## Required CI checks
- Resolve pinned Gradle / AGP / Kotlin / Compose toolchain.
- Compile all configured Android modules.
- Run unit tests across modules.
- Run Android Lint.
- Assemble the debug APK.
- Print and verify exact checked-out Git SHA.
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
| A2-09 | Unit tests, lint, and debug assembly pass | Successful Actions run |
| A2-10 | Wrapper scripts/JAR checked in and checksum-verified | Pending A2 task |

A2 cannot be marked complete until A2-09 and A2-10 have evidence and SDK/application identity assumptions are reviewed.
