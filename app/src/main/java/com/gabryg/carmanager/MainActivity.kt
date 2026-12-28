package com.gabryg.carmanager

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.MimeTypeMap
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.gabryg.carmanager.data.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

private enum class AppTab(val label: String) {
    VEHICLES("Veicoli"),
    EVENTS("Eventi"),
    DOCS("Documenti"),
    LICENSES("Patenti")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = AppDatabase.get(applicationContext).carDao()

        setContent {
            MaterialTheme {
                CarManagerRoot(
                    dao = dao,
                    onRun = { block -> lifecycleScope.launch { block() } }
                )
            }
        }
    }
}

@Composable
private fun CarManagerRoot(
    dao: CarDao,
    onRun: suspend (suspend () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val veicoli by dao.getVeicoli().collectAsState(initial = emptyList())

    var selectedVeicoloId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(veicoli) {
        if (veicoli.isEmpty()) selectedVeicoloId = null
        else if (selectedVeicoloId == null || veicoli.none { it.id == selectedVeicoloId }) {
            selectedVeicoloId = veicoli.first().id
        }
    }

    val activeVehicle = veicoli.firstOrNull { it.id == selectedVeicoloId }
    val activeId = activeVehicle?.id

    var currentTab by remember { mutableStateOf(AppTab.VEHICLES) }
    var filterLicensesByVehicle by remember { mutableStateOf(true) }

    val scadenze by remember(activeId) {
        if (activeId != null) dao.getScadenzePerVeicolo(activeId) else flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val rifornimenti by remember(activeId) {
        if (activeId != null) dao.getRifornimentiPerVeicolo(activeId) else flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val manutenzioni by remember(activeId) {
        if (activeId != null) dao.getManutenzioniPerVeicolo(activeId) else flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val documenti by remember(activeId) {
        if (activeId != null) dao.getDocumentiPerVeicolo(activeId) else flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val patenti by remember(activeId, filterLicensesByVehicle) {
        if (filterLicensesByVehicle && activeId != null) dao.getPatentiPerVeicolo(activeId)
        else dao.getTutteLePatenti()
    }.collectAsState(initial = emptyList())

    Scaffold(
        topBar = {
            TopVehicleBar(
                veicoli = veicoli,
                activeVehicle = activeVehicle,
                onSelectVehicle = { selectedVeicoloId = it }
            )
        },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        label = { Text(tab.label, maxLines = 1) },
                        icon = {}
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            when (currentTab) {
                AppTab.VEHICLES -> VehiclesSection(
                    veicoli = veicoli,
                    selectedId = activeId,
                    onSelect = { selectedVeicoloId = it },
                    onSave = { v -> onRun { dao.insertVeicolo(v) } },
                    onUpdate = { v -> onRun { dao.updateVeicolo(v) } },
                    onDelete = { id -> onRun { dao.deleteVeicoloById(id) } }
                )

                AppTab.EVENTS -> EventsSection(
                    activeVehicle = activeVehicle,
                    scadenze = scadenze,
                    rifornimenti = rifornimenti,
                    manutenzioni = manutenzioni,
                    onAddScadenza = { s -> onRun { dao.insertScadenza(s) } },
                    onDeleteScadenza = { id -> onRun { dao.deleteScadenzaById(id) } },
                    onAddRifornimento = { r ->
                        onRun {
                            dao.insertRifornimento(r)
                            if (r.km > 0) dao.updateKmVeicoloSeMaggiore(r.veicoloId, r.km)
                        }
                    },
                    onDeleteRifornimento = { id -> onRun { dao.deleteRifornimentoById(id) } },
                    onAddManutenzione = { m ->
                        onRun {
                            dao.insertManutenzione(m)
                            if (m.km > 0) dao.updateKmVeicoloSeMaggiore(m.veicoloId, m.km)
                        }
                    },
                    onDeleteManutenzione = { id -> onRun { dao.deleteManutenzioneById(id) } }
                )

                AppTab.DOCS -> VehicleDocumentsSection(
                    context = context,
                    activeVehicle = activeVehicle,
                    documenti = documenti,
                    onSave = { doc -> onRun { dao.insertDocumentoVeicolo(doc) } },
                    onUpdate = { doc -> onRun { dao.updateDocumentoVeicolo(doc) } },
                    onDelete = { doc ->
                        onRun {
                            deleteFileQuietly(doc.filePath)
                            dao.deleteDocumentoVeicoloById(doc.id)
                        }
                    }
                )

                AppTab.LICENSES -> LicensesSection(
                    context = context,
                    activeVehicle = activeVehicle,
                    filterByVehicle = filterLicensesByVehicle,
                    onToggleFilter = { filterLicensesByVehicle = it },
                    patenti = patenti,
                    onSave = { doc -> onRun { dao.insertPatente(doc) } },
                    onUpdate = { doc -> onRun { dao.updatePatente(doc) } },
                    onDelete = { doc ->
                        onRun {
                            deleteFileQuietly(doc.filePath)
                            dao.deletePatenteById(doc.id)
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopVehicleBar(
    veicoli: List<Veicolo>,
    activeVehicle: Veicolo?,
    onSelectVehicle: (Long) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    TopAppBar(
        title = {
            Text(
                text = activeVehicle?.let { "${it.targa} · ${it.modello}" } ?: "Nessun veicolo",
                maxLines = 1
            )
        },
        actions = {
            Box {
                TextButton(onClick = { if (veicoli.isNotEmpty()) expanded = true }) {
                    Text("Cambia")
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    veicoli.forEach { v ->
                        DropdownMenuItem(
                            text = { Text("${v.targa} — ${v.modello}") },
                            onClick = {
                                onSelectVehicle(v.id)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun VehiclesSection(
    veicoli: List<Veicolo>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    onSave: (Veicolo) -> Unit,
    onUpdate: (Veicolo) -> Unit,
    onDelete: (Long) -> Unit
) {
    var targa by remember { mutableStateOf("") }
    var modello by remember { mutableStateOf("") }
    var km by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Veicolo?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(targa, { targa = it.uppercase() }, label = { Text("Targa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(modello, { modello = it }, label = { Text("Modello") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(km, { km = it.filter(Char::isDigit) }, label = { Text("Km attuali") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                if (targa.isNotBlank() && modello.isNotBlank()) {
                    val v = Veicolo(
                        id = editing?.id ?: 0,
                        targa = targa.trim().uppercase(),
                        modello = modello.trim(),
                        kmAttuali = km.toIntOrNull() ?: 0
                    )
                    if (editing != null) onUpdate(v) else onSave(v)
                    targa = ""; modello = ""; km = ""; editing = null
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (editing != null) "Aggiorna veicolo" else "Salva veicolo") }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(veicoli, key = { it.id }) { v ->
                val active = v.id == selectedId
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    border = if (active) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${v.targa} — ${v.modello}", style = MaterialTheme.typography.titleMedium)
                        Text("Km: ${v.kmAttuali}")
                        Row {
                            Button(onClick = { onSelect(v.id) }, enabled = !active) {
                                Text(if (active) "Selezionato" else "Seleziona")
                            }
                            TextButton(onClick = { editing = v; targa = v.targa; modello = v.modello; km = v.kmAttuali.toString() }) {
                                Text("Modifica")
                            }
                            TextButton(onClick = { onDelete(v.id) }) { Text("Elimina") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventsSection(
    activeVehicle: Veicolo?,
    scadenze: List<Scadenza>,
    rifornimenti: List<Rifornimento>,
    manutenzioni: List<Manutenzione>,
    onAddScadenza: (Scadenza) -> Unit,
    onDeleteScadenza: (Long) -> Unit,
    onAddRifornimento: (Rifornimento) -> Unit,
    onDeleteRifornimento: (Long) -> Unit,
    onAddManutenzione: (Manutenzione) -> Unit,
    onDeleteManutenzione: (Long) -> Unit
) {
    val vehicleId = activeVehicle?.id
    var kind by remember { mutableStateOf("Tagliando") }
    var data by remember { mutableStateOf("2026-12-28") }
    var titolo by remember { mutableStateOf("") }
    var euro by remember { mutableStateOf("") }
    var litri by remember { mutableStateOf("") }
    var km by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Eventi del veicolo selezionato", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Tagliando", "Carburante", "Bollo/Scadenza").forEach { option ->
                FilterChip(selected = kind == option, onClick = { kind = option }, label = { Text(option) })
            }
        }
        OutlinedTextField(data, { data = it }, label = { Text("Data (AAAA-MM-GG)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (kind != "Carburante") {
            OutlinedTextField(titolo, { titolo = it }, label = { Text("Descrizione (es. Tagliando, Bollo)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        if (kind == "Carburante") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(litri, { litri = it }, label = { Text("Litri") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(euro, { euro = it }, label = { Text("Euro tot.") }, singleLine = true, modifier = Modifier.weight(1f))
            }
        } else {
            OutlinedTextField(euro, { euro = it }, label = { Text("Importo €") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        OutlinedTextField(km, { km = it.filter(Char::isDigit) }, label = { Text("Km") }, singleLine = true, modifier = Modifier.fillMaxWidth())

        Button(
            enabled = vehicleId != null,
            onClick = {
                val id = vehicleId ?: return@Button
                val kmVal = km.toIntOrNull() ?: 0
                val euroVal = euro.replace(',', '.').toDoubleOrNull() ?: 0.0
                when (kind) {
                    "Carburante" -> onAddRifornimento(
                        Rifornimento(
                            veicoloId = id,
                            data = data.trim(),
                            litri = litri.replace(',', '.').toDoubleOrNull() ?: 0.0,
                            importoEuro = euroVal,
                            km = kmVal
                        )
                    )
                    "Bollo/Scadenza" -> onAddScadenza(
                        Scadenza(
                            veicoloId = id,
                            tipo = titolo.ifBlank { "Bollo/Scadenza" }.trim(),
                            dataScadenza = data.trim(),
                            note = if (euroVal > 0) "Importo: $euroVal €" else null
                        )
                    )
                    else -> onAddManutenzione(
                        Manutenzione(
                            veicoloId = id,
                            data = data.trim(),
                            intervento = titolo.ifBlank { "Tagliando" }.trim(),
                            costoEuro = euroVal,
                            km = kmVal,
                            note = null
                        )
                    )
                }
                titolo = ""; euro = ""; litri = ""; km = ""
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Salva evento") }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(manutenzioni, key = { "m_${it.id}" }) { m ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Manutenzione: ${m.intervento}", style = MaterialTheme.typography.titleSmall)
                            Text("${m.data} · ${m.costoEuro} € · ${m.km} km")
                        }
                        TextButton(onClick = { onDeleteManutenzione(m.id) }) { Text("Elimina") }
                    }
                }
            }
            items(rifornimenti, key = { "r_${it.id}" }) { r ->
                val ppl = if (r.litri > 0.0) r.importoEuro / r.litri else 0.0
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Carburante: ${r.litri} L · ${r.importoEuro} €", style = MaterialTheme.typography.titleSmall)
                            Text("${r.data} · ${String.format("%.3f", ppl)} €/L · ${r.km} km")
                        }
                        TextButton(onClick = { onDeleteRifornimento(r.id) }) { Text("Elimina") }
                    }
                }
            }
            items(scadenze, key = { "s_${it.id}" }) { s ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Scadenza: ${s.tipo}", style = MaterialTheme.typography.titleSmall)
                            Text("Entro ${s.dataScadenza}")
                        }
                        TextButton(onClick = { onDeleteScadenza(s.id) }) { Text("Elimina") }
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleDocumentsSection(
    context: Context,
    activeVehicle: Veicolo?,
    documenti: List<DocumentoVeicolo>,
    onSave: (DocumentoVeicolo) -> Unit,
    onUpdate: (DocumentoVeicolo) -> Unit,
    onDelete: (DocumentoVeicolo) -> Unit
) {
    val vehicleId = activeVehicle?.id
    var titolo by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf("Fattura lavorazione") }
    var editing by remember { mutableStateOf<DocumentoVeicolo?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && vehicleId != null) {
            copyToAppStorage(context, uri, "docs/$vehicleId")?.let { (path, mime) ->
                onSave(
                    DocumentoVeicolo(
                        veicoloId = vehicleId,
                        titolo = titolo.ifBlank { "Fattura" }.trim(),
                        tipo = tipo.trim(),
                        dataDocumento = "2026-12-28",
                        filePath = path,
                        mimeType = mime
                    )
                )
                titolo = ""
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Documenti veicolo (fatture e lavorazioni)", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(titolo, { titolo = it }, label = { Text("Titolo fattura / lavoro") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(tipo, { tipo = it }, label = { Text("Tipo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = vehicleId != null,
                onClick = { picker.launch(arrayOf("image/*", "application/pdf")) },
                modifier = Modifier.weight(1f)
            ) { Text("Carica da Galleria / File") }
            editing?.let { current ->
                Button(onClick = {
                    onUpdate(current.copy(titolo = titolo.trim(), tipo = tipo.trim()))
                    editing = null; titolo = ""
                }) { Text("Salva modifica") }
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(documenti, key = { it.id }) { doc ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${doc.titolo} (${doc.tipo})", style = MaterialTheme.typography.titleSmall)
                        Row {
                            TextButton(onClick = { openFileWithProvider(context, doc.filePath, doc.mimeType) }) { Text("Apri") }
                            TextButton(onClick = { editing = doc; titolo = doc.titolo; tipo = doc.tipo }) { Text("Modifica") }
                            TextButton(onClick = { onDelete(doc) }) { Text("Elimina") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LicensesSection(
    context: Context,
    activeVehicle: Veicolo?,
    filterByVehicle: Boolean,
    onToggleFilter: (Boolean) -> Unit,
    patenti: List<DocumentoPatente>,
    onSave: (DocumentoPatente) -> Unit,
    onUpdate: (DocumentoPatente) -> Unit,
    onDelete: (DocumentoPatente) -> Unit
) {
    var intestatario by remember { mutableStateOf("") }
    var tipoDoc by remember { mutableStateOf("Patente") }
    var scadenza by remember { mutableStateOf("") }
    var linkToVehicle by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<DocumentoPatente?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val vId = if (linkToVehicle) activeVehicle?.id else null
            copyToAppStorage(context, uri, "patenti")?.let { (path, mime) ->
                onSave(
                    DocumentoPatente(
                        veicoloId = vId,
                        intestatario = intestatario.ifBlank { "Proprietario" }.trim(),
                        tipoDocumento = tipoDoc.trim(),
                        scadenza = scadenza.trim(),
                        filePath = path,
                        mimeType = mime
                    )
                )
                intestatario = ""; scadenza = ""
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Patenti e documenti personali", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = filterByVehicle,
                onClick = { onToggleFilter(!filterByVehicle) },
                label = { Text(if (filterByVehicle) "Filtro: veicolo attivo" else "Tutte le patenti") }
            )
            FilterChip(
                selected = linkToVehicle,
                onClick = { linkToVehicle = !linkToVehicle },
                label = { Text("Collega a veicolo") }
            )
        }
        OutlinedTextField(intestatario, { intestatario = it }, label = { Text("Intestatario") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(tipoDoc, { tipoDoc = it }, label = { Text("Documento (Patente, Carta identità)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(scadenza, { scadenza = it }, label = { Text("Scadenza (opzionale)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { picker.launch(arrayOf("image/*", "application/pdf")) }, modifier = Modifier.weight(1f)) {
                Text("Carica immagine / PDF")
            }
            editing?.let { current ->
                Button(onClick = {
                    onUpdate(current.copy(intestatario = intestatario.trim(), tipoDocumento = tipoDoc.trim(), scadenza = scadenza.trim()))
                    editing = null; intestatario = ""; scadenza = ""
                }) { Text("Salva modifica") }
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(patenti, key = { it.id }) { p ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${p.tipoDocumento} — ${p.intestatario}", style = MaterialTheme.typography.titleSmall)
                        if (p.scadenza.isNotBlank()) Text("Scadenza: ${p.scadenza}")
                        Row {
                            TextButton(onClick = { openFileWithProvider(context, p.filePath, p.mimeType) }) { Text("Apri") }
                            TextButton(onClick = { editing = p; intestatario = p.intestatario; tipoDoc = p.tipoDocumento; scadenza = p.scadenza }) { Text("Modifica") }
                            TextButton(onClick = { onDelete(p) }) { Text("Elimina") }
                        }
                    }
                }
            }
        }
    }
}

private fun copyToAppStorage(context: Context, uri: Uri, subDir: String): Pair<String, String>? {
    val resolver = context.contentResolver
    val mime = resolver.getType(uri) ?: "image/*"
    val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)?.let { ".$it" } ?: ".jpg"
    val dir = File(context.filesDir, subDir).apply { mkdirs() }
    val outFile = File(dir, "file_${System.currentTimeMillis()}$ext")
    resolver.openInputStream(uri)?.use { input ->
        FileOutputStream(outFile).use { output -> input.copyTo(output) }
    } ?: return null
    return outFile.absolutePath to mime
}

private fun openFileWithProvider(context: Context, path: String, mime: String) {
    val file = File(path)
    if (!file.exists()) return
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Apri documento"))
}

private fun deleteFileQuietly(path: String) {
    runCatching { File(path).takeIf { it.exists() }?.delete() }
}
