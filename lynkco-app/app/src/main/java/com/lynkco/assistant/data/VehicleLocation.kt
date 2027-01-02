package com.lynkco.assistant.data

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoPoint(val latitude: Double, val longitude: Double)

/**
 * 按官方 PositionEntity.getLatitudeFixeds / getLongitudeFixeds 口径处理车辆上报坐标：
 * 1. 经纬度绝对值 > 1000 视为毫角秒整型，除以 3600000 还原为度；
 * 2. marsCoordinates == true 时已是 GCJ-02（火星坐标系），直接返回；
 *    marsCoordinates == false（或缺省）时是 WGS-84（GPS 原始坐标），转成 GCJ-02 再用于国内地图；
 * 3. 空值、NaN、(0,0) 或超范围坐标返回 null。
 */
fun resolveVehicleGeoPoint(latitude: Double?, longitude: Double?, marsCoordinates: Boolean): GeoPoint? {
    if (latitude == null || longitude == null) return null
    if (latitude.isNaN() || longitude.isNaN()) return null
    var lat = latitude
    var lng = longitude
    if (abs(lat) > 1000.0) lat /= 3_600_000.0
    if (abs(lng) > 1000.0) lng /= 3_600_000.0
    if (lat == 0.0 && lng == 0.0) return null
    if (abs(lat) > 90.0 || abs(lng) > 180.0) return null
    if (marsCoordinates || !isInChinaBounds(lat, lng)) {
        return GeoPoint(lat, lng)
    }
    return wgs84ToGcj02(lat, lng)
}

internal fun isInChinaBounds(lat: Double, lng: Double): Boolean =
    lng in 72.004..137.8347 && lat in 0.8293..55.8271

/** 公开标准 WGS-84 -> GCJ-02 偏移算法，与官方高德 CoordinateConverter 结果误差在米级。 */
internal fun wgs84ToGcj02(lat: Double, lng: Double): GeoPoint {
    val a = 6378245.0
    val ee = 0.00669342162296594323
    val dLat = transformLat(lng - 105.0, lat - 35.0)
    val dLng = transformLng(lng - 105.0, lat - 35.0)
    val radLat = lat / 180.0 * Math.PI
    var magic = sin(radLat)
    magic = 1 - ee * magic * magic
    val sqrtMagic = sqrt(magic)
    val newLat = lat + (dLat * 180.0) / ((a * (1 - ee)) / (magic * sqrtMagic) * Math.PI)
    val newLng = lng + (dLng * 180.0) / (a / sqrtMagic * cos(radLat) * Math.PI)
    return GeoPoint(newLat, newLng)
}

private fun transformLat(x: Double, y: Double): Double {
    var ret = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * sqrt(abs(x))
    ret += (20.0 * sin(6.0 * x * Math.PI) + 20.0 * sin(2.0 * x * Math.PI)) * 2.0 / 3.0
    ret += (20.0 * sin(y * Math.PI) + 40.0 * sin(y / 3.0 * Math.PI)) * 2.0 / 3.0
    ret += (160.0 * sin(y / 12.0 * Math.PI) + 320 * sin(y * Math.PI / 30.0)) * 2.0 / 3.0
    return ret
}

private fun transformLng(x: Double, y: Double): Double {
    var ret = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * sqrt(abs(x))
    ret += (20.0 * sin(6.0 * x * Math.PI) + 20.0 * sin(2.0 * x * Math.PI)) * 2.0 / 3.0
    ret += (20.0 * sin(x * Math.PI) + 40.0 * sin(x / 3.0 * Math.PI)) * 2.0 / 3.0
    ret += (150.0 * sin(x / 12.0 * Math.PI) + 300.0 * sin(x / 30.0 * Math.PI)) * 2.0 / 3.0
    return ret
}
