package com.gabryg.carmanager.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CarDao {
    @Query("SELECT * FROM veicoli ORDER BY modello ASC")
    fun getVeicoli(): Flow<List<Veicolo>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVeicolo(veicolo: Veicolo): Long

    @Query("SELECT * FROM scadenze WHERE completata = 0 ORDER BY dataScadenza ASC")
    fun getScadenzeAttive(): Flow<List<Scadenza>>

    @Insert
    suspend fun insertScadenza(scadenza: Scadenza)

    @Query("SELECT * FROM rifornimenti WHERE veicoloId = :veicoloId ORDER BY data DESC")
    fun getRifornimentiPerVeicolo(veicoloId: Long): Flow<List<Rifornimento>>

    @Insert
    suspend fun insertRifornimento(rifornimento: Rifornimento)
}
@Query("SELECT * FROM manutenzioni WHERE veicoloId = :veicoloId ORDER BY data DESC")
    fun getManutenzioniPerVeicolo(veicoloId: Long): Flow<List<Manutenzione>>

    @Insert
    suspend fun insertManutenzione(manutenzione: Manutenzione)
@Query("DELETE FROM veicoli WHERE id = :veicoloId")
    suspend fun deleteVeicoloById(veicoloId: Long)
