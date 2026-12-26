package com.flipos.launcher.util

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi

/**
 * The camera flash as a flashlight, for phones without a flashlight app.
 * Needs Android 6+ and no permission. Android turns the light off if the
 * launcher's process ends, or while the camera is in use.
 */
object Torch {

    /** Whether the light is on, whoever switched it on. Known once [listen] has been called. */
    var isOn = false
        private set

    private var cameraId: String? = null

    /** The callback registered with Android (untyped: its class doesn't exist on Android 5). */
    private var callback: Any? = null

    fun isAvailable(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)

    /** Calls [onChange] on the main thread, now and whenever the light changes, until [stopListening]. */
    fun listen(context: Context, onChange: () -> Unit) {
        if (!isAvailable(context) || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        stopListening(context)
        val manager = manager(context) ?: return
        val id = flashCamera(manager) ?: return
        val listener = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(changedId: String, enabled: Boolean) {
                if (changedId != id) return
                isOn = enabled
                onChange()
            }
        }
        callback = listener
        manager.registerTorchCallback(listener, Handler(Looper.getMainLooper()))
    }

    fun stopListening(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        (callback as? CameraManager.TorchCallback)?.let { manager(context)?.unregisterTorchCallback(it) }
        callback = null
    }

    /** Switches the light; false if the phone refused (camera in use, battery too low). */
    fun toggle(context: Context): Boolean {
        if (!isAvailable(context) || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return false
        return try {
            val manager = manager(context) ?: return false
            manager.setTorchMode(flashCamera(manager) ?: return false, !isOn)
            true
        } catch (e: Exception) {
            false
        }
    }

    /** The application's manager: the light is tied to it, not to a screen that closes. */
    private fun manager(context: Context): CameraManager? =
        context.applicationContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    @RequiresApi(Build.VERSION_CODES.M)
    private fun flashCamera(manager: CameraManager): String? = cameraId ?: try {
        manager.cameraIdList.firstOrNull {
            manager.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }.also { cameraId = it }
    } catch (e: Exception) {
        null
    }
}
