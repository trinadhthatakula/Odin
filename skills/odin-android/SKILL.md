---
name: odin-android
description: Integrate com.trinadhthatakula Odin into Android apps or migrate older Odin shell initializers to explicit application context. Use for Kotlin or Java consumers of com.valhalla.superuser.
---

# Odin Android integration

Inspect the consuming module, version catalog, dependency resolution, registered
Application, startup providers and all Shell.Builder creation sites. Check the
resolved artifact for Builder.setContext(Context) and Initializer.onInit(Context,
Shell). Odin 1.1.0 lacks these methods. Use a verified compatible release or
an agreed local build. Avoid guessing a release number.

## New app

Use Maven Central and com.trinadhthatakula:odin at the selected version.
Check minSdk compatibility (24 for this branch). Import com.valhalla.superuser.Shell.
In the registered Application after super.onCreate(), before first shell access,
configure the default builder once. For example, when an initializer is needed,

```kotlin
Shell.setDefaultBuilder(
    Shell.Builder.create().setContext(this)
        .setInitializers(AppInitializer::class.java)
)
```

Define AppInitializer as a no-argument Shell.Initializer subclass. Override
`fun onInit(context: android.content.Context, shell: Shell): Boolean`.
Return true on success. False aborts startup. Keep work bounded and use the
provided shell. Omit setInitializers when no startup work is needed.

## Upgrade

Preserve builder flags, deadlines, commands and initializer order. Leave existing
onInit(shell) implementations alone unless context is needed. Check matching
two-argument helpers for accidental overrides and type overloaded method references.
The new overload delegates to the old one by default. Avoid running old logic twice.
Java uses AppInitializer.class and public boolean onInit(Context context, Shell shell).

The setter immediately updates process-wide utilities with applicationContext.
Only explicitly configured builders dispatch the context overload. Check independent
builders too. If context is required, fail the one-argument path explicitly or
ensure all relevant builders supply context. Review docs/MIGRATION.md when available.

Run the consuming module's build and unit tests. Check cold start, recreated shells,
single callback delivery and failure handling separately on Android. Report which
checks ran and any unverified device behavior.
