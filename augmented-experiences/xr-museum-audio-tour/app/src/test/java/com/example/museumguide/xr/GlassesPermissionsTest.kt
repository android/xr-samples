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
package com.example.museumguide.xr

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassesPermissionsTest {

    @Test
    fun phoneTourPermissionsForSdk_includesCameraAndAudioPermissions() {
        assertEquals(
            listOf(
                Manifest.permission.CAMERA,
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.BLUETOOTH_CONNECT,
            ),
            phoneTourPermissionsForSdk(Build.VERSION_CODES.S),
        )
        assertEquals(
            listOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO),
            phoneTourPermissionsForSdk(Build.VERSION_CODES.R),
        )
    }

    @Test
    fun hasPhoneTourPermissions_requiresCameraPermission() {
        val grantedWithoutCamera =
            setOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.BLUETOOTH_CONNECT)
        assertFalse(hasPhoneTourPermissions(fakeContext(grantedPermissions = grantedWithoutCamera)))

        val allGranted = grantedWithoutCamera + Manifest.permission.CAMERA
        assertTrue(hasPhoneTourPermissions(fakeContext(grantedPermissions = allGranted)))
    }

    @Test
    fun missingGlassesCameraDeviceId_detectsUngrantedProjectedDevice() {
        val hostContext = fakeContext(deviceId = Context.DEVICE_ID_DEFAULT)
        val deniedProjected = fakeContext(deviceId = 31, grantedPermissions = emptySet())
        val grantedProjected =
            fakeContext(deviceId = 31, grantedPermissions = setOf(Manifest.permission.CAMERA))

        assertNull(
            missingGlassesCameraDeviceId(
                context = hostContext,
                sdkInt = Build.VERSION_CODES.VANILLA_ICE_CREAM,
                projectedContextResolver = { deniedProjected },
            ),
        )
        assertNull(
            missingGlassesCameraDeviceId(
                context = hostContext,
                sdkInt = Build.VERSION_CODES.BAKLAVA,
                projectedContextResolver = { null },
            ),
        )
        assertNull(
            missingGlassesCameraDeviceId(
                context = hostContext,
                sdkInt = Build.VERSION_CODES.BAKLAVA,
                projectedContextResolver = { hostContext },
            ),
        )
        assertEquals(
            31,
            missingGlassesCameraDeviceId(
                context = hostContext,
                sdkInt = Build.VERSION_CODES.BAKLAVA,
                projectedContextResolver = { deniedProjected },
            ),
        )
        assertNull(
            missingGlassesCameraDeviceId(
                context = hostContext,
                sdkInt = Build.VERSION_CODES.BAKLAVA,
                projectedContextResolver = { grantedProjected },
            ),
        )
    }

    fun fakeContext(
        deviceId: Int = Context.DEVICE_ID_DEFAULT,
        grantedPermissions: Set<String> = emptySet(),
    ): Context = object : ContextWrapper(null) {
        override fun getDeviceId(): Int = deviceId

        override fun checkPermission(permission: String, pid: Int, uid: Int): Int =
            if (permission in grantedPermissions) {
                PackageManager.PERMISSION_GRANTED
            } else {
                PackageManager.PERMISSION_DENIED
            }
    }
}
