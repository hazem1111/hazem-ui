package com.glassui.app

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ManifestTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun appNeverRequestsInternet() {
        val info = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        assertFalse("android.permission.INTERNET" in info.requestedPermissions.orEmpty())
    }

    @Test
    fun mainScreenOpens() {
        ActivityScenario.launch(MainActivity::class.java).use { }
    }
}
