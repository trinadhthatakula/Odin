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
}
