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
    val completata: Boolean = false,
    val note: String? = null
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
    val km: Int = 0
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
    val costoEuro: Double,
    val km: Int = 0,
    val note: String? = null
)

@Entity(
    tableName = "documenti_veicolo",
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
data class DocumentoVeicolo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val veicoloId: Long,
    val titolo: String,
    val tipo: String, // es. Fattura tagliando, Ricevuta
    val dataDocumento: String,
    val filePath: String,
    val mimeType: String
)

@Entity(
    tableName = "patenti",
    foreignKeys = [
        ForeignKey(
            entity = Veicolo::class,
            parentColumns = ["id"],
            childColumns = ["veicoloId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("veicoloId")]
)
data class DocumentoPatente(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val veicoloId: Long? = null, // null = documento personale generale del proprietario
    val intestatario: String,
    val tipoDocumento: String, // es. Patente, Carta d'identità
    val scadenza: String = "",
    val filePath: String,
    val mimeType: String
)
