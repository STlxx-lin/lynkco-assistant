package com.lynkco.assistant

import com.lynkco.assistant.data.PowertrainKind
import com.lynkco.assistant.data.VehicleStatus
import com.lynkco.assistant.data.formatMetricPercent
import com.lynkco.assistant.data.formatMetricWithUnit
import com.lynkco.assistant.data.fuelOrCombinedRangeKm
import com.lynkco.assistant.data.resolvePowertrainKind
import com.lynkco.assistant.network.LynkCoApiClient
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class VehicleEnergyTest {

    private fun baseStatus(
        fuel: String = "62.5",
        dte: String = "480",
        electricDte: String = "118",
        soc: String = "76",
        combinedDte: String = "620",
    ) = VehicleStatus(
        updateTimeMs = 1700000000L,
        fuelLevelPct = fuel,
        distanceToEmptyKm = dte,
        odometerKm = "12345",
        aveFuelConsumption = "5.4",
        batteryVoltage = "12.6",
        engineStatus = "0",
        interiorTemp = "24",
        tyreDriver = "250",
        tyrePassenger = "250",
        tyreDriverRear = "250",
        tyrePassengerRear = "250",
        doorLockAllClosed = true,
        parkBrakeOn = true,
        latitude = null,
        longitude = null,
        alarmsUnread = 0,
        remindsUnread = 0,
        totalUnread = 0,
        electricDistanceToEmptyKm = electricDte,
        stateOfChargePct = soc,
        combinedDistanceToEmptyKm = combinedDte,
    )

    @Test
    fun `parseVehicleStatus reads PHEV pure electric range and state of charge`() {
        val json = JSONObject(
            """
            {
              "updateTime": "1767300000",
              "basic": { "distanceToEmpty": "480", "combinedDistanceToEmpty": "598", "engineStatus": "0" },
              "runningStatus": { "fuelLevel": "62.5", "aveFuelConsumption": "5.4" },
              "electricVehicleStatus": {
                "distanceToEmptyOnBatteryOnly": "118",
                "stateOfCharge": "76",
                "averPowerConsumption": "16.8"
              }
            }
            """.trimIndent(),
        )
        val st = LynkCoApiClient.parseVehicleStatus(json, null)!!
        assertEquals("118", st.electricDistanceToEmptyKm)
        assertEquals("76", st.stateOfChargePct)
        assertEquals("598", st.combinedDistanceToEmptyKm)
        assertEquals("16.8", st.averPowerConsumption)
        assertEquals("480", st.distanceToEmptyKm)
        assertEquals(PowertrainKind.HYBRID, resolvePowertrainKind("PHEV", st))
        assertEquals("598", fuelOrCombinedRangeKm(st))
    }

    @Test
    fun `parseVehicleStatus falls back to bigdata fields and combined range falls back to dte`() {
        val json = JSONObject(
            """
            {
              "basic": { "distanceToEmpty": "450" },
              "electricVehicleStatus": { "distanceToEmptyOnBatteryOnly": null, "stateOfCharge": "-" },
              "bigdataVehicleStatus": { "distanceToEmptyOnBatteryOnly": "95.5", "meterDisplaySoc": "64" }
            }
            """.trimIndent(),
        )
        val st = LynkCoApiClient.parseVehicleStatus(json, null)!!
        assertEquals("95.5", st.electricDistanceToEmptyKm)
        assertEquals("64", st.stateOfChargePct)
        assertEquals("450", fuelOrCombinedRangeKm(st))
    }

    @Test
    fun `resolvePowertrainKind distinguishes ICE HYBRID and BEV`() {
        assertEquals(PowertrainKind.ICE, resolvePowertrainKind("ICE", baseStatus(electricDte = "", soc = "")))
        assertEquals(PowertrainKind.HYBRID, resolvePowertrainKind("PHEV", baseStatus(electricDte = "")))
        assertEquals(PowertrainKind.HYBRID, resolvePowertrainKind("HEV", baseStatus()))
        assertEquals(PowertrainKind.BEV, resolvePowertrainKind("BEV", baseStatus(fuel = "")))
        // engineType 缺失时按遥测数据兜底：有纯电续航且有油量视为混动，无油量视为纯电
        assertEquals(PowertrainKind.HYBRID, resolvePowertrainKind("", baseStatus()))
        assertEquals(PowertrainKind.BEV, resolvePowertrainKind("", baseStatus(fuel = "", dte = "520")))
        assertEquals(PowertrainKind.ICE, resolvePowertrainKind("ICE", baseStatus(electricDte = "", soc = "")))
    }

    @Test
    fun `parseVehicleStatus prefers chargeLevel and rejects out of range sentinels`() {
        val json = JSONObject(
            """
            {
              "basic": { "engineStatus": "1" },
              "climateStatus": { "interiorTemp": "-40.0" },
              "electricVehicleStatus": {
                "distanceToEmptyOnBatteryOnly": "-1",
                "chargeLevel": "82",
                "stateOfCharge": "1"
              }
            }
            """.trimIndent(),
        )
        val st = LynkCoApiClient.parseVehicleStatus(json, null)!!
        assertEquals("82", st.stateOfChargePct)
        assertEquals("", st.electricDistanceToEmptyKm)
        assertEquals("1", st.engineStatus)
        assertEquals("已熄火", com.lynkco.assistant.ui.formatEngineStatus(st.engineStatus))
        assertEquals("—", com.lynkco.assistant.ui.formatInteriorTemp(st.interiorTemp))
    }

    @Test
    fun `format helpers avoid rendering placeholder values`() {
        assertEquals("76%", formatMetricPercent("76"))
        assertEquals("76%", formatMetricPercent("76%"))
        assertEquals("—", formatMetricPercent("-"))
        assertEquals("—", formatMetricPercent(""))
        assertEquals("118 km", formatMetricWithUnit("118", "km"))
        assertEquals("16.8 kWh/100km", formatMetricWithUnit("16.8", "kWh/100km"))
        assertEquals("—", formatMetricWithUnit("null", "kWh/100km"))
    }
}
