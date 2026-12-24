package com.example.modo_dex.platform

import android.app.ActivityManager
import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.view.InputDevice
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.example.modo_dex.core.PlatformEnvironment

/**
 * Detects TV, Samsung DeX / desktop mode, and hardware input capabilities using
 * official Android configuration and system service APIs.
 * Never confuses plain landscape orientation with TV or DeX.
 */
object DexEnvironmentDetector {
    private const val FEATURE_LEANBACK = "android.software.leanback"
    private const val FEATURE_LEANBACK_ONLY = "android.software.leanback_only"

    /**
     * Pure helper exposed for deterministic JVM/Robolectric unit tests.
     */
    fun buildEnvironment(
        uiModeType: Int,
        configUiMode: Int,
        hasLeanbackFeature: Boolean,
        hasTouchscreenFeature: Boolean,
        screenWidthDp: Int,
        screenHeightDp: Int,
        smallestScreenWidthDp: Int,
        orientation: Int,
        keyboardType: Int,
        navigationType: Int,
        densityDpi: Int,
        isLowRamDevice: Boolean,
        hasMousePointer: Boolean,
        hasExternalDisplay: Boolean = false,
        hasStrictTvFeature: Boolean = false,
    ): PlatformEnvironment {
        val maskedConfigMode = configUiMode and Configuration.UI_MODE_TYPE_MASK
        val isTv = uiModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            maskedConfigMode == Configuration.UI_MODE_TYPE_TELEVISION ||
            hasStrictTvFeature ||
            (hasLeanbackFeature && !hasTouchscreenFeature)

        val isDesk = !isTv && (
            uiModeType == Configuration.UI_MODE_TYPE_DESK ||
                maskedConfigMode == Configuration.UI_MODE_TYPE_DESK
            )

        // Trust explicit OS orientation first so IME resize or split-screen height shrink
        // on a portrait phone never misclassifies the device as landscape.
        val isLandscape = when (orientation) {
            Configuration.ORIENTATION_LANDSCAPE -> true
            Configuration.ORIENTATION_PORTRAIT -> false
            else -> screenWidthDp > screenHeightDp
        }

        val hasHardwareKeyboard = keyboardType == Configuration.KEYBOARD_QWERTY ||
            keyboardType == Configuration.KEYBOARD_12KEY

        val hasDpad = isTv ||
            navigationType == Configuration.NAVIGATION_DPAD ||
            navigationType == Configuration.NAVIGATION_TRACKBALL

        return PlatformEnvironment(
            isTelevision = isTv,
            isDeskMode = isDesk,
            isLandscape = isLandscape,
            widthDp = screenWidthDp,
            heightDp = screenHeightDp,
            smallestScreenWidthDp = smallestScreenWidthDp,
            hasTouchscreen = hasTouchscreenFeature,
            hasHardwareKeyboard = hasHardwareKeyboard,
            hasDpadNavigation = hasDpad,
            hasMousePointer = hasMousePointer,
            densityDpi = densityDpi,
            isLowRamDevice = isLowRamDevice,
            hasExternalDisplay = hasExternalDisplay,
        )
    }

    fun detect(
        context: Context,
        configuration: Configuration = context.resources.configuration,
    ): PlatformEnvironment {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val uiModeManager = appContext.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager

        val uiModeType = runCatching {
            uiModeManager?.currentModeType ?: Configuration.UI_MODE_TYPE_UNDEFINED
        }.getOrDefault(Configuration.UI_MODE_TYPE_UNDEFINED)

        val hasStrictTv = runCatching {
            pm.hasSystemFeature(FEATURE_LEANBACK_ONLY) ||
                pm.hasSystemFeature(PackageManager.FEATURE_TELEVISION)
        }.getOrDefault(false)

        val hasLeanback = hasStrictTv || runCatching {
            pm.hasSystemFeature(FEATURE_LEANBACK)
        }.getOrDefault(false)

        val hasTouch = runCatching {
            pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
        }.getOrDefault(true)

        val hasMouse = runCatching {
            InputDevice.getDeviceIds().any { id ->
                val device = InputDevice.getDevice(id) ?: return@any false
                !device.isVirtual &&
                    (device.sources and InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE
            }
        }.getOrDefault(false)

        val isLowRam = runCatching { am?.isLowRamDevice == true }.getOrDefault(false)

        val displayManager = appContext.getSystemService(DisplayManager::class.java)
        val hasExternalDisplay = runCatching {
            displayManager?.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)?.isNotEmpty() == true
        }.getOrDefault(false)

        return buildEnvironment(
            uiModeType = uiModeType,
            configUiMode = configuration.uiMode,
            hasLeanbackFeature = hasLeanback,
            hasTouchscreenFeature = hasTouch,
            screenWidthDp = configuration.screenWidthDp,
            screenHeightDp = configuration.screenHeightDp,
            smallestScreenWidthDp = configuration.smallestScreenWidthDp,
            orientation = configuration.orientation,
            keyboardType = configuration.keyboard,
            navigationType = configuration.navigation,
            densityDpi = configuration.densityDpi,
            isLowRamDevice = isLowRam,
            hasMousePointer = hasMouse,
            hasExternalDisplay = hasExternalDisplay,
            hasStrictTvFeature = hasStrictTv,
        )
    }
}

@Composable
fun rememberPlatformEnvironment(): PlatformEnvironment {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val displayChangeToken = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableIntStateOf(0)
    }

    androidx.compose.runtime.DisposableEffect(context) {
        val displayManager = context.applicationContext.getSystemService(DisplayManager::class.java)
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) {
                displayChangeToken.intValue++
            }

            override fun onDisplayRemoved(displayId: Int) {
                displayChangeToken.intValue++
            }

            override fun onDisplayChanged(displayId: Int) {
                displayChangeToken.intValue++
            }
        }
        runCatching { displayManager?.registerDisplayListener(listener, null) }
        onDispose {
            runCatching { displayManager?.unregisterDisplayListener(listener) }
        }
    }

    return remember(
        context,
        displayChangeToken.intValue,
        configuration.uiMode,
        configuration.screenWidthDp,
        configuration.screenHeightDp,
        configuration.smallestScreenWidthDp,
        configuration.orientation,
        configuration.keyboard,
        configuration.navigation,
        configuration.densityDpi,
    ) {
        DexEnvironmentDetector.detect(context, configuration)
    }
}
