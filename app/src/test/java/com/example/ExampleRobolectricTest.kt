package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ClientRecord
import com.example.data.model.DeliveryStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Coca-cola", appName)
  }

  @Test
  fun `calculate totals and rejections correctly`() {
    val clients = listOf(
      ClientRecord(
        id = 1,
        cycleId = 1,
        userAccountId = 1,
        name = "Cliente A",
        amountPaid = 150.0,
        deliveryStatus = DeliveryStatus.COMPLETED
      ),
      ClientRecord(
        id = 2,
        cycleId = 1,
        userAccountId = 1,
        name = "Cliente B",
        amountPaid = 80.50,
        deliveryStatus = DeliveryStatus.HAS_REJECTIONS,
        rejectedProduct = "1 Caja de cereal"
      )
    )

    val total = clients.sumOf { it.amountPaid }
    val completedCount = clients.count { it.deliveryStatus == DeliveryStatus.COMPLETED }
    val rejectionsCount = clients.count { it.deliveryStatus == DeliveryStatus.HAS_REJECTIONS }

    assertEquals(230.50, total, 0.001)
    assertEquals(1, completedCount)
    assertEquals(1, rejectionsCount)
    assertTrue(clients.any { it.rejectedProduct.contains("cereal") })
  }
}
