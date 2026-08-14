package com.tandem.yuvisastro

import kotlinx.serialization.Serializable

@Serializable
data class ClientChart(
    val clientName: String,
    val houses: Map<Int, List<String>>,
    val star: String = "",
    val rasi: String = "",
    val dob: String = "",
    val tob: String = "",
    val pob: String = "",
    val chartType: String = "",
    val longitude: String = "",
    val latitude: String = "",
    val dasaBalance: String = "",
    val dasaPlanet: String = "",
    val dasaYears: String = "",
    val dasaMonths: String = "",
    val dasaDays: String = "",
    val lagnam: String = "",
    // New: Storing Rasi and Star for each of the 9 planets
    val planetRasis: Map<String, String> = emptyMap(),
    val planetStars: Map<String, String> = emptyMap()
)
