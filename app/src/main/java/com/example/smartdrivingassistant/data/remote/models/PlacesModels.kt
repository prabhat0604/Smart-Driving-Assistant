package com.example.smartdrivingassistant.data.remote.models

import com.google.gson.annotations.SerializedName

data class PlacesResponse(
    @SerializedName("results") val results: List<Place>
)

data class Place(
    @SerializedName("name") val name: String,
    @SerializedName("vicinity") val address: String,
    @SerializedName("geometry") val geometry: Geometry
)

data class Geometry(
    @SerializedName("location") val location: Location
)

data class Location(
    @SerializedName("lat") val lat: Double,
    @SerializedName("lng") val lng: Double
)
