# Odin

Kotlin-first root shell + `RootService` IPC for Android — inspired by [topjohnwu/libsu](https://github.com/topjohnwu/libsu), reimagined around Kotlin and coroutines.

## Install

```kotlin
dependencies {
    implementation("com.trinadhthatakula:odin:1.2.0")
}
```

Requires `minSdk 24`. Published through Maven Central.

## Usage

For the context APIs introduced in 1.2.0, see the [migration guide](docs/MIGRATION.md)
and the [agent skill](#agent-skill).

```kotlin
// Inject ShellRepository (e.g. via Koin/Hilt) or construct RealShellRepository().
val shell: ShellRepository = RealShellRepository()

// Is root available? (bounded, never hangs, never throws)
if (shell.isRootGranted()) {

    // Run a command — lossless result (exit code + stdout + stderr). Never throws for
    // command/shell failure; a dead shell yields code == ShellResult.JOB_NOT_EXECUTED (-1).
    val r: ShellResult = shell.exec("id", "getprop ro.build.version.sdk")
    if (r.isSuccess) println(r.stdout) else println("code=${r.code} err=${r.stderr}")

    // Stream live output (both stdout + stderr, tagged):
    Shell.cmd("logcat -d").asFlow().collect { line: ShellLine ->
        println(if (line.isError) "E: ${line.text}" else line.text)
    }
}
```

`runCommand`/`runCommands` are deprecated — use `exec()`. See [`docs/USAGE.md`](docs/USAGE.md).

## What it provides

- A persistent root shell with a coroutine-friendly API (`suspend` command execution, `Flow` of output).
- A generic `RootService` framework (Binder/AIDL) for running privileged code in a root process.

## Isolated cancellation and fresh root checks

Odin 1.1 adds `Shell.prepareIsolatedJob()` / `submitIsolated()`, an idempotent cancellation handle,
termination acknowledgement, and `refreshRootAvailability()`. Existing persistent jobs retain their
shell-state and coroutine-cancellation semantics. See [lifecycle usage](docs/USAGE.md#isolated-jobs-and-cancellation)
for termination scope, output behavior, and root-refresh outcomes.

## Agent skill

The [Odin skill](.agents/skills/odin/SKILL.md) helps coding agents add Odin to a new
Android project or migrate an existing integration. It covers dependency compatibility,
context-aware initializers, shell cancellation, root availability, RootService IPC
and validation on Android devices.

Agents that discover project skills under `.agents/skills` can use it directly here.
To install the complete skill in another project, run this from the Odin repository
and replace the example path with your app's directory.

```sh
python3 scripts/install-integration-skill.py /path/to/app/.agents/skills
```

Omit the path to install into common user-level agent directories. If your agent
doesn't discover skills automatically, point it to `.agents/skills/odin/SKILL.md`
in the app project after installation.

Example prompts for agents that support `$odin`:

- “Use $odin to integrate Odin into this Android app using its existing dependency injection setup.”
- “Use $odin to check whether our Odin version supports context-aware initializers and migrate our builders while preserving existing callbacks.”

## Follow-ups

- **NIO file system** is intended to release as a separate artifact in the near future — `odin-nio`. [Implementation plan](docs/follow-ups/odin-nio.md)

## Community

Ask questions in [Discussions](https://github.com/trinadhthatakula/Odin/discussions)
or [file an issue](https://github.com/trinadhthatakula/Odin/issues/new/choose).
See the [contributing guide](CONTRIBUTING.md), [code of conduct](CODE_OF_CONDUCT.md)
and [private reporting instructions](.github/SECURITY.md).

## License

Odin is licensed under the **Apache License 2.0** (see [`LICENSE`](LICENSE)), with credit to [libsu](https://github.com/topjohnwu/libsu) (also Apache-2.0), which inspired its design.

## Releasing

See [`docs/PUBLISHING.md`](docs/PUBLISHING.md). Publishing is triggered by pushing to the `production` branch.
