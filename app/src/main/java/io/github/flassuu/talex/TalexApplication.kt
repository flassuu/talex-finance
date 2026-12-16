package io.github.flassuu.talex

import android.app.Application
import android.view.View
import androidx.compose.runtime.Recomposer
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.platform.WindowRecomposerFactory
import androidx.compose.ui.platform.WindowRecomposerPolicy
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.lifecycle.findViewTreeLifecycleOwner
import dagger.hilt.android.HiltAndroidApp
import io.github.flassuu.talex.ui.motion.TalexMotionDurationScale
import kotlin.coroutines.EmptyCoroutineContext

@HiltAndroidApp
class TalexApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // SQLCipher ships a native library; load it once per process before any database opens.
        runCatching { System.loadLibrary("sqlcipher") }
        // Every Compose animation runs through the window recomposer; giving it
        // our own duration scale lets the Appearance animation-speed slider
        // scale all of them without touching individual specs.
        @OptIn(InternalComposeUiApi::class)
        WindowRecomposerPolicy.setFactory(object : WindowRecomposerFactory {
            override fun createRecomposer(rootView: View): Recomposer {
                val owner = rootView.findViewTreeLifecycleOwner()
                    ?: return Recomposer(EmptyCoroutineContext)
                return rootView.createLifecycleAwareWindowRecomposer(
                    coroutineContext = TalexMotionDurationScale(applicationContext),
                    lifecycle = owner.lifecycle,
                )
            }
        })
    }
}
