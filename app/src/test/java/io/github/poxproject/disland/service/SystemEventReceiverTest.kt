/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.service

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.PowerManager
import io.github.poxproject.disland.data.DislandNotificationRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Test

class SystemEventReceiverTest {

    @Test
    fun testPowerDisconnectedRemovesBatteryNotificationWhenNormal() {
        val repo = mockk<DislandNotificationRepository>(relaxed = true)
        val receiver = SystemEventReceiver(repo)
        
        val context = mockk<Context>()
        val pm = mockk<PowerManager>(relaxed = true)
        every { pm.isPowerSaveMode } returns false
        every { context.getSystemService(Context.POWER_SERVICE) } returns pm

        val intent = mockk<Intent>()
        every { intent.action } returns Intent.ACTION_POWER_DISCONNECTED
        every { intent.hasExtra(BatteryManager.EXTRA_LEVEL) } returns true
        every { intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) } returns 80
        every { intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1) } returns 100
        
        receiver.onReceive(context, intent)
        
        verify { repo.removeNotification("system_battery") }
    }

    @Test
    fun testBatteryLowPostsLowBatteryNotification() {
        val repo = mockk<DislandNotificationRepository>(relaxed = true)
        val receiver = SystemEventReceiver(repo)
        
        val context = mockk<Context>()
        val pm = mockk<PowerManager>(relaxed = true)
        every { pm.isPowerSaveMode } returns false
        every { context.getSystemService(Context.POWER_SERVICE) } returns pm

        val intent = mockk<Intent>()
        every { intent.action } returns Intent.ACTION_BATTERY_LOW
        every { intent.hasExtra(BatteryManager.EXTRA_LEVEL) } returns true
        every { intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) } returns 15
        every { intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1) } returns 100
        
        receiver.onReceive(context, intent)
        
        verify {
            repo.postNotification(
                match { it.key == "system_battery" && it.title == "Low Battery" && it.text == "15%" },
                autoExpand = true
            )
        }
    }

    @Test
    fun testUnknownBatteryLevelNeverRaisesAnAlert() {
        val repo = mockk<DislandNotificationRepository>(relaxed = true)
        val context = mockk<Context>()
        every { context.getSystemService(Context.POWER_SERVICE) } returns mockk<PowerManager>(relaxed = true)
        every { context.registerReceiver(null, any()) } returns null
        val intent = mockk<Intent>()
        every { intent.action } returns Intent.ACTION_BATTERY_LOW
        every { intent.hasExtra(any()) } returns false
        every { intent.getIntExtra(any(), -1) } returns -1

        SystemEventReceiver(repo).onReceive(context, intent)

        verify(exactly = 0) { repo.postNotification(any(), any()) }
    }
}
