package com.agcst.nexus.data.model

data class EmergencyStats(
    val openAlerts: Int = 0,
    val criticalAlerts: Int = 0,
    val shelterCount: Int = 0,
    val guidesRead: Int = 0,
    val guidesTotal: Int = 0,
    val alertsPosted: Int = 0,
    val reportsReceived: Int = 0,
)
