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

    @Query("SELECT * FROM scadenze WHERE completata = 0 AND veicoloId = :veicoloId ORDER BY dataScadenza ASC")
    fun getScadenzePerVeicolo(veicoloId: Long): Flow<List<Scadenza>>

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

    @Query("SELECT * FROM documenti_veicolo WHERE veicoloId = :veicoloId ORDER BY id DESC")
    fun getDocumentiPerVeicolo(veicoloId: Long): Flow<List<DocumentoVeicolo>>

    @Insert
    suspend fun insertDocumentoVeicolo(doc: DocumentoVeicolo)

    @Update
    suspend fun updateDocumentoVeicolo(doc: DocumentoVeicolo)

    @Query("DELETE FROM documenti_veicolo WHERE id = :id")
    suspend fun deleteDocumentoVeicoloById(id: Long)

    @Query("SELECT * FROM patenti ORDER BY id DESC")
    fun getTutteLePatenti(): Flow<List<DocumentoPatente>>

    @Query("SELECT * FROM patenti WHERE veicoloId = :veicoloId ORDER BY id DESC")
    fun getPatentiPerVeicolo(veicoloId: Long): Flow<List<DocumentoPatente>>

    @Insert
    suspend fun insertPatente(doc: DocumentoPatente)

    @Update
    suspend fun updatePatente(doc: DocumentoPatente)

    @Query("DELETE FROM patenti WHERE id = :id")
    suspend fun deletePatenteById(id: Long)
}
