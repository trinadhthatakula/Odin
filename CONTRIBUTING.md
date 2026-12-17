# Contributing to Odin

Use [Discussions](https://github.com/trinadhthatakula/Odin/discussions) for setup questions and design proposals. Search existing issues before filing a bug. Follow the [security policy](.github/SECURITY.md) for private reports and the [code of conduct](CODE_OF_CONDUCT.md) in all project spaces.

## Build and test

Install JDK 21 and Android SDK Platform 37. Point ANDROID_HOME or local.properties at the SDK. Create a topic branch from current main and run the same checks as PR CI.

```sh
./gradlew :odin:testDebugUnitTest :odin:lintDebug :odin:assembleRelease :odin:apiCheck
```

Add a regression test for behavior changes. For intentional public API changes, run `./gradlew :odin:apiDump`, review the diff in odin/api/odin.api and update the [migration guide](docs/MIGRATION.md). Preview API documentation with `./gradlew :odin:dokkaGeneratePublicationHtml`.

## Submit a pull request

Target main. Explain observable behavior, compatibility and remaining risks. List Android versions and devices tested separately from JVM results. Redact logs and omit signing files. Resolve review conversations and update your branch when main advances. Release publishing is handled separately by maintainers.
