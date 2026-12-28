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
