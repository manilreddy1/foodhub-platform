package com.example.data

import com.example.model.CartItem
import com.example.model.Coupon
import com.example.model.CustomizationOption
import com.example.model.MenuItem
import com.example.model.Restaurant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LocalCartManager {

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _activeRestaurant = MutableStateFlow<Restaurant?>(null)
    val activeRestaurant: StateFlow<Restaurant?> = _activeRestaurant.asStateFlow()

    private val _appliedCoupon = MutableStateFlow<Coupon?>(null)
    val appliedCoupon: StateFlow<Coupon?> = _appliedCoupon.asStateFlow()

    private val _deliveryTip = MutableStateFlow(30.0)
    val deliveryTip: StateFlow<Double> = _deliveryTip.asStateFlow()

    fun addItem(
        restaurant: Restaurant,
        menuItem: MenuItem,
        customizations: List<CustomizationOption> = emptyList(),
        quantity: Int = 1,
        instructions: String = ""
    ) {
        // If adding from a different restaurant, reset cart for new restaurant
        if (_activeRestaurant.value != null && _activeRestaurant.value?.id != restaurant.id) {
            _cartItems.value = emptyList()
            _appliedCoupon.value = null
        }
        _activeRestaurant.value = restaurant

        val currentList = _cartItems.value.toMutableList()
        val existingIndex = currentList.indexOfFirst {
            it.menuItem.id == menuItem.id && it.selectedCustomizations == customizations
        }

        if (existingIndex >= 0) {
            val existing = currentList[existingIndex]
            currentList[existingIndex] = existing.copy(quantity = existing.quantity + quantity)
        } else {
            currentList.add(
                CartItem(
                    menuItem = menuItem,
                    selectedCustomizations = customizations,
                    quantity = quantity,
                    specialInstructions = instructions
                )
            )
        }
        _cartItems.value = currentList.toList()
    }

    fun updateQuantity(cartItemId: String, delta: Int) {
        val currentList = _cartItems.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == cartItemId }
        if (index >= 0) {
            val item = currentList[index]
            val newQty = item.quantity + delta
            if (newQty <= 0) {
                currentList.removeAt(index)
            } else {
                currentList[index] = item.copy(quantity = newQty)
            }
        }
        _cartItems.value = currentList.toList()
        if (currentList.isEmpty()) {
            _activeRestaurant.value = null
            _appliedCoupon.value = null
        }
    }

    fun applyCoupon(coupon: Coupon?) {
        _appliedCoupon.value = coupon
    }

    fun setDeliveryTip(tip: Double) {
        _deliveryTip.value = tip
    }

    fun clearCart() {
        _cartItems.value = emptyList()
        _activeRestaurant.value = null
        _appliedCoupon.value = null
    }

    fun getSubtotal(): Double {
        return _cartItems.value.sumOf { it.totalPrice }
    }

    fun getDiscountAmount(): Double {
        val subtotal = getSubtotal()
        val coupon = _appliedCoupon.value ?: return 0.0
        if (subtotal < coupon.minOrderAmount) return 0.0

        val calcDiscount = (subtotal * coupon.discountPercent) / 100.0
        return minOf(calcDiscount, coupon.maxDiscount)
    }

    fun getDeliveryFee(): Double {
        val baseFee = _activeRestaurant.value?.deliveryFee ?: 30.0
        return if (baseFee <= 0.0) 30.0 else baseFee
    }

    fun getTaxes(): Double {
        return getSubtotal() * 0.05 // 5% GST
    }

    fun getTotalAmount(): Double {
        val subtotal = getSubtotal()
        if (subtotal == 0.0) return 0.0
        return maxOf(0.0, subtotal + getDeliveryFee() + getTaxes() - getDiscountAmount())
    }
}
