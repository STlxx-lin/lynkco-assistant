package com.lynkco.assistant.data

/** 动力类型：燃油 / 混动（含插混、增程、油混） / 纯电。 */
enum class PowertrainKind { ICE, HYBRID, BEV }

/** 接口里常见的空值占位统一归一为空字符串，避免把 "-" / "null" 当真实数值渲染。 */
internal fun cleanMetricValue(raw: String?): String {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty() || value == "-" || value == "--" || value.equals("null", ignoreCase = true)) {
        return ""
    }
    return value
}

internal fun formatMetricPercent(raw: String): String {
    val value = cleanMetricValue(raw).removeSuffix("%").trim()
    return if (value.isEmpty()) "—" else "$value%"
}

internal fun formatMetricWithUnit(raw: String, unit: String): String {
    val value = cleanMetricValue(raw)
    return if (value.isEmpty()) "—" else "$value $unit"
}

/**
 * 优先按 favorite-vehicles 的 engineType 判定；车型未标或标错时，
 * 若车况里带纯电续航或动力电池 SOC 则视为混动/电动，避免漏掉纯电续航。
 */
internal fun resolvePowertrainKind(engineType: String, st: VehicleStatus?): PowertrainKind {
    when (engineType.trim().uppercase()) {
        "BEV", "EV", "EVR" -> return PowertrainKind.BEV
        "PHEV", "HEV", "MHEV", "FHEV", "EREV", "REEV", "REV" -> return PowertrainKind.HYBRID
    }
    val hasElectricTelemetry = st != null &&
        (cleanMetricValue(st.electricDistanceToEmptyKm).isNotEmpty() ||
            cleanMetricValue(st.stateOfChargePct).isNotEmpty())
    if (hasElectricTelemetry) {
        val hasFuel = cleanMetricValue(st.fuelLevelPct).isNotEmpty()
        return if (hasFuel) PowertrainKind.HYBRID else PowertrainKind.BEV
    }
    return PowertrainKind.ICE
}

/** 混动综合续航优先取 basic.combinedDistanceToEmpty，缺失时退回 basic.distanceToEmpty。 */
internal fun fuelOrCombinedRangeKm(st: VehicleStatus): String =
    cleanMetricValue(st.combinedDistanceToEmptyKm).ifEmpty {
        cleanMetricValue(st.distanceToEmptyKm)
    }.ifEmpty { "—" }
