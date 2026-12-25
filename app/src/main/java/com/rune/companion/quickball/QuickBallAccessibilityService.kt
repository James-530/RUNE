package com.rune.companion.quickball

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import androidx.annotation.RequiresApi

/**
 * Optional service limited to the global actions and screenshots used by Quick Ball.
 * It never reads window content, gestures, keys, or accessibility events.
 */
class QuickBallAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun requestScreenshot(onResult: (Bitmap?, Int) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            onResult(null, -1)
            return
        }
        takeScreenshotApi30(onResult)
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun takeScreenshotApi30(onResult: (Bitmap?, Int) -> Unit) {
        takeScreenshot(
            Display.DEFAULT_DISPLAY,
            mainExecutor,
            object : TakeScreenshotCallback {
                override fun onSuccess(screenshot: ScreenshotResult) {
                    val buffer = screenshot.hardwareBuffer
                    val bitmap = try {
                        Bitmap.wrapHardwareBuffer(buffer, screenshot.colorSpace)
                            ?.copy(Bitmap.Config.ARGB_8888, false)
                    } finally {
                        buffer.close()
                    }
                    onResult(bitmap, if (bitmap == null) -1 else 0)
                }

                override fun onFailure(errorCode: Int) {
                    onResult(null, errorCode)
                }
            },
        )
    }

    companion object {
        @Volatile
        private var instance: QuickBallAccessibilityService? = null

        fun isConnected(): Boolean = instance != null

        fun isEnabled(context: Context): Boolean {
            val component = ComponentName(context, QuickBallAccessibilityService::class.java)
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabled)
            while (splitter.hasNext()) {
                val enabledComponent = ComponentName.unflattenFromString(splitter.next())
                if (enabledComponent == component) return true
            }
            return false
        }

        fun performGlobalAction(action: Int): Boolean =
            instance?.performGlobalAction(action) ?: false

        fun requestScreenshot(onResult: (Bitmap?, Int) -> Unit): Boolean {
            val service = instance ?: return false
            service.requestScreenshot(onResult)
            return true
        }
    }
}
