package com.gabryg.carmanager.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "veicoli")
data class Veicolo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val targa: String,
    val modello: String,
    val anno: Int? = null,
    val kmAttuali: Int = 0
)

@Entity(
    tableName = "scadenze",
    foreignKeys = [
        ForeignKey(
            entity = Veicolo::class,
            parentColumns = ["id"],
            childColumns = ["veicoloId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("veicoloId")]
)
data class Scadenza(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val veicoloId: Long,
    val tipo: String,
    val dataScadenza: String,
    val note: String? = null,
    val completata: Boolean = false
)

@Entity(
    tableName = "rifornimenti",
    foreignKeys = [
        ForeignKey(
            entity = Veicolo::class,
            parentColumns = ["id"],
            childColumns = ["veicoloId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("veicoloId")]
)
data class Rifornimento(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val veicoloId: Long,
    val data: String,
    val litri: Double,
    val importoEuro: Double,
    val km: Int
)
@Entity(
    tableName = "manutenzioni",
    foreignKeys = [
        ForeignKey(
            entity = Veicolo::class,
            parentColumns = ["id"],
            childColumns = ["veicoloId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("veicoloId")]
)
data class Manutenzione(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val veicoloId: Long,
    val data: String,
    val intervento: String,
    val costoEuro: Double = 0.0,
    val km: Int = 0,
    val note: String? = null
)
