package com.jyotish.sakha.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.jyotish.sakha.core.model.Gender
import com.jyotish.sakha.core.model.PlanetPosition

@Entity(
    tableName = "charts",
    indices = [
        Index(value = ["createdAt"]),
        Index(value = ["name"]),
        Index(value = ["location"])
    ]
)
@TypeConverters(Converters::class)
data class ChartEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val dateTime: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val location: String,
    val julianDay: Double,
    val ayanamsa: Double,
    val ayanamsaName: String,
    val ascendant: Double,
    val midheaven: Double,

    @ColumnInfo(name = "planetPositionsJson")
    val planetPositions: List<PlanetPosition>,

    @ColumnInfo(name = "houseCuspsJson")
    val houseCusps: List<Double>,

    val houseSystem: String,
    @ColumnInfo(defaultValue = "OTHER")
    val gender: String = Gender.OTHER.name,
    val createdAt: Long = System.currentTimeMillis()
)
