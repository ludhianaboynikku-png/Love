package com.example

import com.example.model.MachineType
import com.example.model.PricingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PricingEngineTest {

    @Test
    fun commission_below_3_lakh_is_flat_6000() {
        assertEquals(6_000L, PricingEngine.calculateCommission(100_000L))
        assertEquals(6_000L, PricingEngine.calculateCommission(299_999L))
    }

    @Test
    fun commission_between_3_lakh_and_4_5_lakh_is_flat_10000() {
        assertEquals(10_000L, PricingEngine.calculateCommission(300_000L))
        assertEquals(10_000L, PricingEngine.calculateCommission(450_000L))
    }

    @Test
    fun commission_above_4_5_lakh_is_2_percent() {
        assertEquals(10_000L, PricingEngine.calculateCommission(500_000L))
        assertEquals(23_000L, PricingEngine.calculateCommission(1_150_000L))
        assertEquals(24_000L, PricingEngine.calculateCommission(1_200_000L))
    }

    @Test
    fun new_12_head_multi_base_is_14_lakh() {
        val base = PricingEngine.estimateNewMachinePrice(MachineType.MULTI, 12, 9)
        assertEquals(1_400_000L, base)
        assertEquals(28_000L, PricingEngine.calculateCommission(base))
    }

    @Test
    fun aari_clamps_to_39_heads_and_multi_clamps_to_24_heads() {
        val aari39 = PricingEngine.estimateNewMachinePrice(MachineType.AARI, 39, 9)
        val aari50 = PricingEngine.estimateNewMachinePrice(MachineType.AARI, 50, 9)
        assertEquals(aari39, aari50)

        val multi24 = PricingEngine.estimateNewMachinePrice(MachineType.MULTI, 24, 9)
        val multi40 = PricingEngine.estimateNewMachinePrice(MachineType.MULTI, 40, 9)
        assertEquals(multi24, multi40)
        assertTrue(aari39 > PricingEngine.estimateNewMachinePrice(MachineType.AARI, 1, 9))
        assertTrue(multi24 > PricingEngine.estimateNewMachinePrice(MachineType.MULTI, 1, 9))
    }
}
