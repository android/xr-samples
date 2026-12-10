/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.example.museumguide

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.museumguide.navigation.MainNavigation
import com.example.museumguide.ui.theme.MuseumGuideTheme
import com.example.museumguide.xr.PHONE_TOUR_PERMISSIONS
import com.example.museumguide.xr.hasPhoneTourPermissions
import com.example.museumguide.xr.launchGlassesTour

class MainActivity : ComponentActivity() {
    private var hostTourPermissionRequestTrigger by mutableIntStateOf(0)

    var pendingTourErrorRes by mutableStateOf<Int?>(null)
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        consumeTourPermissionIntent(intent)
        enableEdgeToEdge()
        setContent {
            MuseumGuideTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    HostTourPermissionsEffect(hostTourPermissionRequestTrigger)
                    MainNavigation()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeTourPermissionIntent(intent)
    }

    fun clearPendingTourError() {
        pendingTourErrorRes = null
    }

    /**
     * Requests the glasses' camera permission from this phone activity before launching the glasses
     * tour, so the dialog shows on the phone instead of blocking the glasses.
     * https://developer.android.com/develop/xr/jetpack-xr-sdk/request-hardware-permissions
     */
    fun requestGlassesCameraAndLaunchTour(projectedDeviceId: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            if (!launchGlassesTour(this)) pendingTourErrorRes = R.string.glasses_launch_failed
            return
        }
        requestPermissions(
            arrayOf(Manifest.permission.CAMERA),
            GLASSES_CAMERA_PERMISSION_REQUEST_CODE,
            projectedDeviceId,
        )
    }

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != GLASSES_CAMERA_PERMISSION_REQUEST_CODE) return
        val isGranted =
            grantResults.getOrNull(permissions.indexOf(Manifest.permission.CAMERA)) ==
                PackageManager.PERMISSION_GRANTED
        if (isGranted) {
            if (!launchGlassesTour(this)) pendingTourErrorRes = R.string.glasses_launch_failed
        } else {
            pendingTourErrorRes = R.string.glasses_camera_permission_denied
        }
    }

    fun consumeTourPermissionIntent(incomingIntent: Intent?) {
        if (incomingIntent?.getBooleanExtra(EXTRA_REQUEST_PHONE_TOUR_PERMISSIONS, false) == true) {
            incomingIntent.removeExtra(EXTRA_REQUEST_PHONE_TOUR_PERMISSIONS)
            hostTourPermissionRequestTrigger++
        }
    }

    companion object {
        const val EXTRA_REQUEST_PHONE_TOUR_PERMISSIONS =
            "com.example.museumguide.EXTRA_REQUEST_PHONE_TOUR_PERMISSIONS"
        const val GLASSES_CAMERA_PERMISSION_REQUEST_CODE = 1003
    }
}

/** Requests the phone tour permissions each time [trigger] goes up. */
@Composable
fun HostTourPermissionsEffect(trigger: Int) {
    val context = LocalContext.current
    val launcher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) {}
    LaunchedEffect(trigger) {
        if (trigger > 0 && !hasPhoneTourPermissions(context)) {
            launcher.launch(PHONE_TOUR_PERMISSIONS.toTypedArray())
        }
    }
}
