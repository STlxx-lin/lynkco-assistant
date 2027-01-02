package com.lynkco.assistant

import com.lynkco.assistant.data.resolveVehicleGeoPoint
import com.lynkco.assistant.network.LynkCoApiClient
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleLocationTest {

    @Test
    fun `wgs84 coordinates with marsCoordinates false are converted to gcj02`() {
        val rawLat = 27.7755458
        val rawLng = 120.6493819
        val point = resolveVehicleGeoPoint(rawLat, rawLng, marsCoordinates = false)!!
        val dLat = point.latitude - rawLat
        val dLng = point.longitude - rawLng
        // 国内 WGS-84 纠偏幅度一般在数百米（约 0.001~0.008 度）
        assertTrue(dLat in -0.008..0.008 && dLat != 0.0)
        assertTrue(dLng in -0.008..0.008 && dLng != 0.0)
        assertTrue(point.latitude != rawLat || point.longitude != rawLng)
    }

    @Test
    fun `marsCoordinates true keeps already converted coordinates unchanged`() {
        val point = resolveVehicleGeoPoint(27.7761, 120.6525, marsCoordinates = true)!!
        assertEquals(27.7761, point.latitude, 0.0)
        assertEquals(120.6525, point.longitude, 0.0)
    }

    @Test
    fun `coordinates outside China are not offset`() {
        val point = resolveVehicleGeoPoint(35.6812, 139.7671, marsCoordinates = false)!!
        assertEquals(35.6812, point.latitude, 0.0)
        assertEquals(139.7671, point.longitude, 0.0)
    }

    @Test
    fun `milli-arcsecond integer coordinates over 1000 are divided by 3600000`() {
        val point = resolveVehicleGeoPoint(27.7755458 * 3_600_000.0, 120.6493819 * 3_600_000.0, marsCoordinates = true)!!
        assertEquals(27.7755458, point.latitude, 1e-6)
        assertEquals(120.6493819, point.longitude, 1e-6)
    }

    @Test
    fun `invalid coordinates return null`() {
        assertNull(resolveVehicleGeoPoint(null, 120.0, false))
        assertNull(resolveVehicleGeoPoint(27.0, null, false))
        assertNull(resolveVehicleGeoPoint(Double.NaN, 120.0, false))
        assertNull(resolveVehicleGeoPoint(0.0, 0.0, false))
        assertNull(resolveVehicleGeoPoint(999.0, 999.0, true))
    }

    @Test
    fun `parseVehicleStatus reads marsCoordinates and posCanBeTrusted flags`() {
        val json = JSONObject(
            """
            {
              "basic": {
                "position": {
                  "latitude": 27.7755458,
                  "longitude": 120.6493819,
                  "marsCoordinates": "false",
                  "posCanBeTrusted": "true"
                }
              }
            }
            """.trimIndent(),
        )
        val st = LynkCoApiClient.parseVehicleStatus(json, null)!!
        assertEquals(false, st.marsCoordinates)
        assertEquals(true, st.posCanBeTrusted)
        val point = resolveVehicleGeoPoint(st.latitude, st.longitude, st.marsCoordinates)
        assertNotNull(point)
        assertTrue(point!!.latitude != st.latitude)
    }
}
