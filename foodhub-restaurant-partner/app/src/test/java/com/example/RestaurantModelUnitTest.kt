package com.example

import com.example.data.model.Restaurant
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RestaurantModelUnitTest {

    @Test
    fun isApproved_respectsApprovalStatusAndFlag() {
        assertFalse(Restaurant(id = "r1", status = "PENDING", approvalStatus = "PENDING", approved = false).isApproved)
        assertTrue(Restaurant(id = "r2", status = "PENDING", approvalStatus = "APPROVED", approved = false).isApproved)
        assertTrue(Restaurant(id = "r3", status = "OPEN", approvalStatus = "PENDING", approved = true).isApproved)
    }
}
