package com.gabryg.carmanager.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CarDao {
    @Query("SELECT * FROM veicoli ORDER BY id DESC")
    fun getVeicoli(): Flow<List<Veicolo>>

    @Insert
    suspend fun insertVeicolo(veicolo: Veicolo)

    @Update
    suspend fun updateVeicolo(veicolo: Veicolo)

    @Query("DELETE FROM veicoli WHERE id = :veicoloId")
    suspend fun deleteVeicoloById(veicoloId: Long)

    @Query("UPDATE veicoli SET kmAttuali = :nuoviKm WHERE id = :veicoloId AND kmAttuali < :nuoviKm")
    suspend fun updateKmVeicoloSeMaggiore(veicoloId: Long, nuoviKm: Int)

    @Query("SELECT * FROM scadenze WHERE completata = 0 ORDER BY dataScadenza ASC")
    fun getScadenzeAttive(): Flow<List<Scadenza>>

    @Insert
    suspend fun insertScadenza(scadenza: Scadenza)

    @Update
    suspend fun updateScadenza(scadenza: Scadenza)

    @Query("DELETE FROM scadenze WHERE id = :scadenzaId")
    suspend fun deleteScadenzaById(scadenzaId: Long)

    @Query("SELECT * FROM rifornimenti WHERE veicoloId = :veicoloId ORDER BY data DESC")
    fun getRifornimentiPerVeicolo(veicoloId: Long): Flow<List<Rifornimento>>

    @Insert
    suspend fun insertRifornimento(rifornimento: Rifornimento)

    @Update
    suspend fun updateRifornimento(rifornimento: Rifornimento)

    @Query("DELETE FROM rifornimenti WHERE id = :rifornimentoId")
    suspend fun deleteRifornimentoById(rifornimentoId: Long)

    @Query("SELECT * FROM manutenzioni WHERE veicoloId = :veicoloId ORDER BY data DESC")
    fun getManutenzioniPerVeicolo(veicoloId: Long): Flow<List<Manutenzione>>

    @Insert
    suspend fun insertManutenzione(manutenzione: Manutenzione)

    @Update
    suspend fun updateManutenzione(manutenzione: Manutenzione)

    @Query("DELETE FROM manutenzioni WHERE id = :manutenzioneId")
    suspend fun deleteManutenzioneById(manutenzioneId: Long)
}
