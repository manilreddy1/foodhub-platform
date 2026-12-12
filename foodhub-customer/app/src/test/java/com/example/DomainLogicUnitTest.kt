package com.example

import com.example.data.LocalCartManager
import com.example.model.Coupon
import com.example.model.CustomizationOption
import com.example.model.MenuItem
import com.example.model.OrderStatus
import com.example.model.Restaurant
import org.junit.Assert.assertEquals
import org.junit.Test

class DomainLogicUnitTest {

    @Test
    fun cartManager_calculatesTotalsAndCouponCapCorrectly() {
        val cart = LocalCartManager()
        val restaurant = Restaurant(id = "r1", name = "Spice Hub", deliveryFee = 40.0)
        val item = MenuItem(id = "m1", restaurantId = "r1", name = "Paneer Bowl", price = 200.0)
        val extra = CustomizationOption(id = "o1", name = "Extra Cheese", price = 50.0)

        cart.addItem(restaurant, item, listOf(extra), quantity = 2)

        // (200 + 50) * 2 = 500.0
        assertEquals(500.0, cart.getSubtotal(), 0.001)
        assertEquals(25.0, cart.getTaxes(), 0.001)
        assertEquals(40.0, cart.getDeliveryFee(), 0.001)

        // 20% off capped at 75.0 -> 75.0 discount
        cart.applyCoupon(Coupon(code = "SAVE20", description = "20% off", discountPercent = 20, maxDiscount = 75.0, minOrderAmount = 300.0))
        assertEquals(75.0, cart.getDiscountAmount(), 0.001)
        assertEquals(490.0, cart.getTotalAmount(), 0.001)
    }

    @Test
    fun cartManager_switchingRestaurantClearsPreviousCart() {
        val cart = LocalCartManager()
        val r1 = Restaurant(id = "r1", name = "Spice Hub")
        val r2 = Restaurant(id = "r2", name = "Burger Bay")

        cart.addItem(r1, MenuItem(id = "m1", restaurantId = "r1", name = "Dosa", price = 120.0))
        cart.addItem(r2, MenuItem(id = "m2", restaurantId = "r2", name = "Burger", price = 180.0))

        assertEquals(1, cart.cartItems.value.size)
        assertEquals("r2", cart.activeRestaurant.value?.id)
        assertEquals(180.0, cart.getSubtotal(), 0.001)
    }

    @Test
    fun orderStatus_parsesKnownAndFallbackStatuses() {
        assertEquals(OrderStatus.READY_FOR_PICKUP, OrderStatus.fromString("ready_for_pickup"))
        assertEquals(OrderStatus.DELIVERED, OrderStatus.fromString("DELIVERED"))
        assertEquals(OrderStatus.PLACED, OrderStatus.fromString("UNKNOWN_STATUS"))
    }
}
