package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.MerchantSettings
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.ui.components.RejectOrderDialog
import com.example.ui.screens.OrderCard
import com.example.ui.screens.OrderDetailScreen
import com.example.ui.theme.DelivioPartnerTheme
import com.example.util.OrderDocumentParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w400dp-h850dp-xxhdpi")
class PriorityOrdersTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun parser_handlesDeliveryOptionCaseInsensitivelyAndDefaultsToStandard() {
        val priority = OrderDocumentParser.parseOrderMap("o1", mapOf("deliveryOption" to "PRIORITY"))
        assertEquals("Priority", priority?.deliveryOptionDisplay)
        assertTrue(priority!!.isPriority)

        val standard = OrderDocumentParser.parseOrderMap("o2", mapOf("deliveryOption" to "Standard"))
        assertEquals("Standard", standard?.deliveryOptionDisplay)
        assertFalse(standard!!.isPriority)

        val saver = OrderDocumentParser.parseOrderMap("o3", mapOf("deliveryOption" to "SaVeR"))
        assertEquals("Saver", saver?.deliveryOptionDisplay)
        assertFalse(saver!!.isPriority)

        val missing = OrderDocumentParser.parseOrderMap("o4", emptyMap())
        assertEquals("Standard", missing?.deliveryOptionDisplay)
        assertFalse(missing!!.isPriority)

        val wrongType = OrderDocumentParser.parseOrderMap("o5", mapOf("deliveryOption" to 12345))
        assertEquals("Standard", wrongType?.deliveryOptionDisplay)
        assertFalse(wrongType!!.isPriority)

        val mapType = OrderDocumentParser.parseOrderMap("o6", mapOf("deliveryOption" to mapOf("bad" to true)))
        assertEquals("Standard", mapType?.deliveryOptionDisplay)
    }

    @Test
    fun parser_parsesRiderFieldsAndStepDefensivelyWithoutCrashing() {
        val order = OrderDocumentParser.parseOrderDataSafe("ord_p1", "m1") {
            mapOf(
                "orderNumber" to "9001",
                "status" to "Preparing",
                "deliveryOption" to "priority",
                "riderId" to "rider_42",
                "riderName" to "Juan Dela Cruz",
                "riderPhone" to "09171234567",
                "riderVehicle" to "Motorcycle",
                "riderVehiclePlate" to "ABC-1234",
                "riderPhotoUrl" to "https://example.com/rider.jpg",
                "riderStep" to "TO_MERCHANT",
                "riderRequest" to "not_a_map",
                "dispatch" to 99,
                "delivery" to listOf("bad"),
                "riderLocation" to "invalid"
            )
        }

        assertNotNull(order)
        assertTrue(order!!.isPriority)
        assertTrue(order.hasAssignedRider)
        assertEquals("rider_42", order.riderId)
        assertEquals("Juan Dela Cruz", order.effectiveRiderName)
        assertEquals("09171234567", order.effectiveRiderPhone)
        assertEquals("Motorcycle", order.effectiveRiderVehicle)
        assertEquals("ABC-1234", order.effectiveRiderPlate)
        assertEquals("https://example.com/rider.jpg", order.effectiveRiderPhotoUrl)
        assertEquals("to_merchant", order.riderStep)
        assertEquals("Rider is on the way to your shop", order.riderStepDisplayText())

        val arrived = order.copy(riderStep = "at_merchant")
        assertEquals("Rider has arrived", arrived.riderStepDisplayText())

        val badStep = OrderDocumentParser.parseOrderDataSafe("ord_p2", "m1") {
            mapOf(
                "riderId" to "r9",
                "riderStep" to 404,
                "rider" to listOf(1, 2, 3),
                "deliveryOption" to null
            )
        }
        assertNotNull(badStep)
        assertEquals("Standard", badStep!!.deliveryOptionDisplay)
        assertEquals("Rider assigned", badStep.riderStepDisplayText())
    }

    @Test
    fun orderCard_showsPriorityChipOnlyForPriorityAndUpdatesRiderLive() {
        var currentOrder by mutableStateOf(
            Order(
                id = "ord_10",
                orderNumber = "#1010",
                status = OrderStatus.PLACED_ORDER,
                deliveryOption = "Priority",
                fulfillment = "delivery",
                customerName = "Ana",
                subtotal = 200.0
            )
        )

        composeRule.setContent {
            DelivioPartnerTheme {
                OrderCard(
                    order = currentOrder,
                    onClick = {},
                    onAccept = {},
                    onReject = {},
                    onSetReady = {},
                    onPrintReceipt = {}
                )
            }
        }

        // Priority shows PRIORITY chip
        composeRule.onNodeWithTag("delivery_option_chip_priority", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("PRIORITY", useUnmergedTree = true).assertIsDisplayed()

        // Standard hides chip
        composeRule.runOnIdle {
            currentOrder = currentOrder.copy(deliveryOption = "Standard")
        }
        composeRule.onAllNodesWithTag("delivery_option_chip_priority", useUnmergedTree = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("Standard", useUnmergedTree = true).assertCountEquals(0)

        // Saver hides chip
        composeRule.runOnIdle {
            currentOrder = currentOrder.copy(deliveryOption = "Saver")
        }
        composeRule.onAllNodesWithTag("delivery_option_chip_priority", useUnmergedTree = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("Saver", useUnmergedTree = true).assertCountEquals(0)

        // Preparing with live rider assignment -> Rider assigned card with to_merchant text
        composeRule.runOnIdle {
            currentOrder = currentOrder.copy(
                deliveryOption = "Priority",
                status = OrderStatus.PREPARING,
                riderId = "r1",
                riderName = "Marco Santos",
                riderPhone = "09170001111",
                riderVehicle = "Motorcycle",
                riderPlate = "XYZ-789",
                riderStep = "to_merchant"
            )
        }
        composeRule.onNodeWithTag("rider_assigned_card_ord_10", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Rider assigned", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Rider is on the way to your shop", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Marco Santos", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Motorcycle • XYZ-789", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("orders_call_rider_btn_ord_10", useUnmergedTree = true).assertIsDisplayed()

        // Live rider step updates to at_merchant -> "Rider has arrived"
        composeRule.runOnIdle {
            currentOrder = currentOrder.copy(riderStep = "at_merchant")
        }
        composeRule.onNodeWithText("Rider has arrived", useUnmergedTree = true).assertIsDisplayed()

        // Ready with rider assigned -> handover message + order number
        composeRule.runOnIdle {
            currentOrder = currentOrder.copy(status = OrderStatus.READY)
        }
        composeRule.onNodeWithTag("rider_waiting_handover_banner_ord_10", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Rider is waiting. Hand over the order", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun orderDetailScreen_showsReadyHandoverAndCancelConfirmationWithRider() {
        var cancelled = false
        val order = Order(
            id = "ord_22",
            orderNumber = "#2244",
            status = OrderStatus.READY,
            deliveryOption = "Priority",
            fulfillment = "delivery",
            customerName = "Ben",
            riderId = "r2",
            riderName = "Lito Reyes",
            riderPhone = "09185556666",
            riderVehicle = "Motorcycle",
            riderPlate = "MNO-456",
            riderStep = "at_merchant"
        )

        composeRule.setContent {
            DelivioPartnerTheme {
                OrderDetailScreen(
                    order = order,
                    settings = MerchantSettings(),
                    onBack = {},
                    onAccept = {},
                    onReject = {},
                    onCancel = { cancelled = true },
                    onSetReady = {},
                    onPrintReceipt = {}
                )
            }
        }

        composeRule.onNodeWithText("PRIORITY").assertIsDisplayed()
        composeRule.onNodeWithText("Rider is waiting. Hand over the order").assertIsDisplayed()
        composeRule.onNodeWithText("#2244").assertIsDisplayed()
        composeRule.onNodeWithText("Rider has arrived").assertIsDisplayed()
        composeRule.onNodeWithTag("call_rider_btn").assertIsDisplayed()

        // Cancel triggers confirmation warning "A rider is already on the way"
        composeRule.onNodeWithTag("detail_cancel_order_btn").performClick()
        composeRule.onAllNodesWithText("A rider is already on the way").assertCountEquals(1)
        assertFalse(cancelled)
        composeRule.onNodeWithTag("detail_confirm_cancel_order_btn").performClick()
        assertTrue(cancelled)
    }

    @Test
    fun rejectOrderDialog_warnsWhenRiderAssigned() {
        var rejectedReason = ""
        val orderWithRider = Order(
            id = "ord_33",
            orderNumber = "#3300",
            status = OrderStatus.PLACED_ORDER,
            deliveryOption = "Priority",
            riderId = "r3",
            riderName = "Carlos",
            riderPhone = "09191112222",
            riderStep = "to_merchant"
        )

        composeRule.setContent {
            DelivioPartnerTheme {
                RejectOrderDialog(
                    order = orderWithRider,
                    onConfirm = { rejectedReason = it },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("reject_rider_warning_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_reject_order_btn").performClick()
        assertTrue(rejectedReason.isNotBlank())
    }
}
