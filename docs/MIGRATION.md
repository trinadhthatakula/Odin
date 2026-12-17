# Migrating to context-aware initialization

These APIs are on the development branch. Use a local build or a release containing
both methods. The 1.1.0 dependency in the README predates them.

## Existing apps

No change is required for an existing `override fun onInit(shell: Shell): Boolean`.
Its JVM signature remains available. Even with context configured, the new overload
delegates to the original callback unless you override it.

Before upgrading, check for a helper already named `onInit(Context, Shell)`.
In Kotlin add `override` if it should be a callback, or rename it. In Java a
matching method may start overriding automatically. Give ambiguous references
like `initializer::onInit` an explicit function type.

## Opt in

Merge the following into your existing builder configuration, preserving flags,
timeouts and initializer order. Configure once before first shell access.

```kotlin
import android.app.Application
import android.content.Context
import com.valhalla.superuser.Shell

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Shell.setDefaultBuilder(
            Shell.Builder.create()
                .setContext(this)
                .setInitializers(AppInitializer::class.java)
        )
    }
}

class AppInitializer : Shell.Initializer() {
    override fun onInit(context: Context, shell: Shell): Boolean {
        // Example policy for an app that requires a writable cache.
        return context.cacheDir.canWrite()
    }
}
```

Use the app's registered Application class. Check startup providers for earlier
shell access. Java callers use the same builder chain with `AppInitializer.class`
and override `public boolean onInit(Context context, Shell shell)`.

- The setter immediately stores `context.applicationContext` for process-wide Odin
  utilities. The latest explicit setting wins. If `context.applicationContext` is
  null, `setContext` throws `IllegalArgumentException`, so configure after
  application attachment.
- Each configured builder retains its own application context for callbacks.
  Other builders still invoke only `onInit(shell)`. A context-only override
  will be skipped there. Configure every builder that needs it, or override
  the original callback to return false if context is mandatory.
- When overriding both, call `super.onInit(context, shell)` to run the old
  callback if desired. Odin dispatches once. Returning false fails shell startup
  with `NoShellException`. Keep callbacks within the startup timeout.

Rebuild all consuming variants. Test cold startup and shell recreation on Android,
including any independent builders. Verify callback counts and failure handling.
To roll back, restore the one-argument override and remove the setter before
downgrading the dependency.
