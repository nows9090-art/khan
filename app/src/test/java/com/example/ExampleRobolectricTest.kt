package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.database.AppikdiaDatabase
import com.example.database.ProtectedApplication
import com.example.database.ProtectionRule
import com.example.domain.ProtectionMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read persian app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("اپیکدیا", appName)
    }

    @Test
    fun `room database persists protected apps and delay rules`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppikdiaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            db.protectedApplicationDao().upsert(
                ProtectedApplication(
                    packageName = "com.instagram.android",
                    appName = "Instagram",
                    isProtected = true,
                    isSuggestedSocial = true,
                ),
            )
            db.protectionRuleDao().upsert(
                ProtectionRule(
                    packageName = "com.instagram.android",
                    protectionMode = ProtectionMode.SMART_DELAY,
                    delaySeconds = 30,
                ),
            )

            val savedApp = db.protectedApplicationDao().getByPackage("com.instagram.android")
            val savedRule = db.protectionRuleDao().getByPackage("com.instagram.android")
            assertNotNull(savedApp)
            assertNotNull(savedRule)
            assertEquals(30, savedRule?.delaySeconds)
            assertEquals(1, db.protectedApplicationDao().observeAll().first().size)
        } finally {
            db.close()
        }
    }
}
