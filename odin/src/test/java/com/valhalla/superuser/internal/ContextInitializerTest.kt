package com.valhalla.superuser.internal

import android.content.Context
import android.content.ContextWrapper
import com.valhalla.superuser.NoShellException
import com.valhalla.superuser.Shell
import kotlin.test.*

class ContextInitializerTest {
    class App : ContextWrapper(null) {
        override fun getApplicationContext(): Context = this
    }

    class Legacy : Shell.Initializer() {
        override fun onInit(shell: Shell): Boolean {
            calls.add(null)
            return true
        }
    }

    class Both : Shell.Initializer() {
        override fun onInit(shell: Shell): Boolean = error("Unexpected legacy dispatch")
        override fun onInit(context: Context, shell: Shell): Boolean {
            calls.add(context)
            return false
        }
    }

    class ContextOnly : Shell.Initializer() {
        override fun onInit(context: Context, shell: Shell): Boolean {
            calls.add(context)
            return true
        }
    }

    class DelegatingBoth : Shell.Initializer() {
        override fun onInit(shell: Shell): Boolean {
            calls.add(null)
            return true
        }

        override fun onInit(context: Context, shell: Shell): Boolean {
            calls.add(context)
            return super.onInit(context, shell)
        }
    }

    companion object {
        private val calls = mutableListOf<Context?>()
    }

    @Test fun contextIsNormalizedAndDispatchIsBuilderLocal() {
        val previous = Utils.context
        try {
            val app = App()
            val wrapper = object : ContextWrapper(app) {
                override fun getApplicationContext(): Context = app
            }
            val builder = Shell.Builder.create().setContext(wrapper)
                .setInitializers(Legacy::class.java, Both::class.java)
            assertSame(app, Utils.getContext())
            Shell.Builder.create().setContext(App())
            assertFailsWith<NoShellException> { builder.build(ProcessBuilder("/bin/sh").start()) }
            assertEquals(listOf<Context?>(null, app), calls)
            Shell.Builder.create().setInitializers(Legacy::class.java)
                .build(ProcessBuilder("/bin/sh").start()).close()
            assertEquals(3, calls.size)
        } finally {
            Utils.context = previous
            calls.clear()
        }
    }

    @Test fun nullApplicationContextThrowsAndPreservesExistingContext() {
        val previous = Utils.context
        try {
            val app = App()
            Shell.Builder.create().setContext(app)
            assertFailsWith<IllegalArgumentException> {
                Shell.Builder.create().setContext(ContextWrapper(null))
            }
            assertSame(app, Utils.getContext())
        } finally {
            Utils.context = previous
            calls.clear()
        }
    }

    @Test fun contextOnlyInitializerRunsOnlyWhenContextConfigured() {
        val previous = Utils.context
        try {
            val app = App()
            Shell.Builder.create().setInitializers(ContextOnly::class.java)
                .build(ProcessBuilder("/bin/sh").start()).close()
            assertTrue(calls.isEmpty())

            Shell.Builder.create().setContext(app).setInitializers(ContextOnly::class.java)
                .build(ProcessBuilder("/bin/sh").start()).close()
            assertEquals(listOf<Context?>(app), calls)
        } finally {
            Utils.context = previous
            calls.clear()
        }
    }

    @Test fun superOnInitWithContextDelegatesToLegacyOnce() {
        val previous = Utils.context
        try {
            val app = App()
            Shell.Builder.create().setContext(app).setInitializers(DelegatingBoth::class.java)
                .build(ProcessBuilder("/bin/sh").start()).close()
            assertEquals(listOf<Context?>(app, null), calls)
        } finally {
            Utils.context = previous
            calls.clear()
        }
    }
}
