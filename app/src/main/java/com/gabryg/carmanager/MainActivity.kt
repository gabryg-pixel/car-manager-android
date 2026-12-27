package com.gabryg.carmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.lifecycle.lifecycleScope
import com.gabryg.carmanager.data.AppDatabase
import com.gabryg.carmanager.data.Manutenzione
import com.gabryg.carmanager.data.Rifornimento
import com.gabryg.carmanager.data.Scadenza
import com.gabryg.carmanager.data.Veicolo
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = AppDatabase.get(applicationContext).carDao()

        setContent {
            MaterialTheme {
                CarManagerApp(
                    onAddVeicolo = { veicolo ->
                        lifecycleScope.launch { dao.insertVeicolo(veicolo) }
                    },
                    onUpdateVeicolo = { veicolo ->
                        lifecycleScope.launch { dao.updateVeicolo(veicolo) }
                    },
                    onDeleteVeicolo = { veicoloId ->
                        lifecycleScope.launch { dao.deleteVeicoloById(veicoloId) }
                    },
                    onAddScadenza = { scadenza ->
                        lifecycleScope.launch { dao.insertScadenza(scadenza) }
                    },
                    onUpdateScadenza = { scadenza ->
                        lifecycleScope.launch { dao.updateScadenza(scadenza) }
                    },
                    onDeleteScadenza = { scadenzaId ->
                        lifecycleScope.launch { dao.deleteScadenzaById(scadenzaId) }
                    },
                    onAddRifornimento = { rifornimento ->
                        lifecycleScope.launch {
                            dao.insertRifornimento(rifornimento)
                            if (rifornimento.km > 0) {
                                dao.updateKmVeicoloSeMaggiore(rifornimento.veicoloId, rifornimento.km)
                            }
                        }
                    },
                    onUpdateRifornimento = { rifornimento ->
                        lifecycleScope.launch {
                            dao.updateRifornimento(rifornimento)
                            if (rifornimento.km > 0) {
                                dao.updateKmVeicoloSeMaggiore(rifornimento.veicoloId, rifornimento.km)
                            }
                        }
                    },
                    onDeleteRifornimento = { rifornimentoId ->
                        lifecycleScope.launch { dao.deleteRifornimentoById(rifornimentoId) }
                    },
                    onAddManutenzione = { manutenzione ->
                        lifecycleScope.launch {
                            dao.insertManutenzione(manutenzione)
                            if (manutenzione.km > 0) {
                                dao.updateKmVeicoloSeMaggiore(manutenzione.veicoloId, manutenzione.km)
                            }
                        }
                    },
                    onUpdateManutenzione = { manutenzione ->
                        lifecycleScope.launch {
                            dao.updateManutenzione(manutenzione)
                            if (manutenzione.km > 0) {
                                dao.updateKmVeicoloSeMaggiore(manutenzione.veicoloId, manutenzione.km)
                            }
                        }
                    },
                    onDeleteManutenzione = { manutenzioneId ->
                        lifecycleScope.launch { dao.deleteManutenzioneById(manutenzioneId) }
                    }
                )
            }
        }
    }
}

private enum class Tab(val label: String) {
    VEHICLES("Veicoli"),
    DEADLINES("Scadenze"),
    FUEL("Rifornimenti"),
    MAINTENANCE("Manutenzioni")
}

@Composable
private fun CarManagerApp(
    onAddVeicolo: (Veicolo) -> Unit,
    onUpdateVeicolo: (Veicolo) -> Unit,
    onDeleteVeicolo: (Long) -> Unit,
    onAddScadenza: (Scadenza) -> Unit,
    onUpdateScadenza: (Scadenza) -> Unit,
    onDeleteScadenza: (Long) -> Unit,
    onAddRifornimento: (Rifornimento) -> Unit,
    onUpdateRifornimento: (Rifornimento) -> Unit,
    onDeleteRifornimento: (Long) -> Unit,
    onAddManutenzione: (Manutenzione) -> Unit,
    onUpdateManutenzione: (Manutenzione) -> Unit,
    onDeleteManutenzione: (Long) -> Unit
) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).carDao() }

    val veicoli by dao.getVeicoli().collectAsState(initial = emptyList())
    val scadenze by dao.getScadenzeAttive().collectAsState(initial = emptyList())

    var selectedVeicoloId by remember(veicoli) {
        mutableStateOf(veicoli.firstOrNull()?.id ?: 0L)
    }

    val rifornimenti by remember(selectedVeicoloId) {
        dao.getRifornimentiPerVeicolo(selectedVeicoloId)
    }.collectAsState(initial = emptyList())

    val manutenzioni by remember(selectedVeicoloId) {
        dao.getManutenzioniPerVeicolo(selectedVeicoloId)
    }.collectAsState(initial = emptyList())

    var currentTab by remember { mutableStateOf(Tab.VEHICLES) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        label = { Text(tab.label, maxLines = 1) },
                        icon = {}
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            when (currentTab) {
                Tab.VEHICLES -> VehiclesTab(
                    veicoli = veicoli,
                    onSave = { targa, modello, km ->
                        onAddVeicolo(
                            Veicolo(
                                targa = targa.trim().uppercase(),
                                modello = modello.trim(),
                                kmAttuali = km.toIntOrNull() ?: 0
                            )
                        )
                    },
                    onUpdate = onUpdateVeicolo,
                    onDelete = onDeleteVeicolo
                )

                Tab.DEADLINES -> DeadlinesTab(
                    veicoli = veicoli,
                    selectedVeicoloId = selectedVeicoloId,
                    onSelectVeicolo = { selectedVeicoloId = it },
                    scadenze = scadenze,
                    onSave = { veicoloId, tipo, dataScadenza, note ->
                        onAddScadenza(
                            Scadenza(
                                veicoloId = veicoloId,
                                tipo = tipo.trim(),
                                dataScadenza = dataScadenza.trim(),
                                note = note.trim().ifBlank { null }
                            )
                        )
                    },
                    onUpdate = onUpdateScadenza,
                    onDelete = onDeleteScadenza
                )

                Tab.FUEL -> FuelTab(
                    veicoli = veicoli,
                    selectedVeicoloId = selectedVeicoloId,
                    onSelectVeicolo = { selectedVeicoloId = it },
                    rifornimenti = rifornimenti,
                    onSave = { veicoloId, data, litri, euroTotale, km ->
                        val litriVal = litri.replace(',', '.').toDoubleOrNull() ?: 0.0
                        val euroVal = euroTotale.replace(',', '.').toDoubleOrNull() ?: 0.0
                        val kmVal = km.toIntOrNull() ?: 0
                        onAddRifornimento(
                            Rifornimento(
                                veicoloId = veicoloId,
                                data = data.trim(),
                                litri = litriVal,
                                importoEuro = euroVal,
                                km = kmVal
                            )
                        )
                    },
                    onUpdate = onUpdateRifornimento,
                    onDelete = onDeleteRifornimento
                )

                Tab.MAINTENANCE -> MaintenanceTab(
                    veicoli = veicoli,
                    selectedVeicoloId = selectedVeicoloId,
                    onSelectVeicolo = { selectedVeicoloId = it },
                    manutenzioni = manutenzioni,
                    onSave = { veicoloId, data, intervento, costo, km, note ->
                        val costoVal = costo.replace(',', '.').toDoubleOrNull() ?: 0.0
                        val kmVal = km.toIntOrNull() ?: 0
                        onAddManutenzione(
                            Manutenzione(
                                veicoloId = veicoloId,
                                data = data.trim(),
                                intervento = intervento.trim(),
                                costoEuro = costoVal,
                                km = kmVal,
                                note = note.trim().ifBlank { null }
                            )
                        )
                    },
                    onUpdate = onUpdateManutenzione,
                    onDelete = onDeleteManutenzione
                )
            }
        }
    }
}

@Composable
private fun VehiclesTab(
    veicoli: List<Veicolo>,
    onSave: (String, String, String) -> Unit,
    onUpdate: (Veicolo) -> Unit,
    onDelete: (Long) -> Unit
) {
    var targa by remember { mutableStateOf("") }
    var modello by remember { mutableStateOf("") }
    var km by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<Veicolo?>(null) }
    var vehicleToDelete by remember { mutableStateOf<Veicolo?>(null) }

    fun resetForm() {
        targa = ""
        modello = ""
        km = ""
        editingItem = null
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Veicoli", style = MaterialTheme.typography.headlineSmall)

        OutlinedTextField(
            value = targa,
            onValueChange = { targa = it.uppercase() },
            label = { Text("Targa") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = modello,
            onValueChange = { modello = it },
            label = { Text("Modello") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = km,
            onValueChange = { km = it.filter { ch -> ch.isDigit() } },
            label = { Text("Km attuali") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    if (targa.isNotBlank() && modello.isNotBlank()) {
                        val currentEditing = editingItem
                        if (currentEditing != null) {
                            onUpdate(
                                currentEditing.copy(
                                    targa = targa.trim().uppercase(),
                                    modello = modello.trim(),
                                    kmAttuali = km.toIntOrNull() ?: 0
                                )
                            )
                        } else {
                            onSave(targa, modello, km)
                        }
                        resetForm()
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (editingItem != null) "Aggiorna veicolo" else "Salva veicolo")
            }
            if (editingItem != null) {
                OutlinedButton(onClick = { resetForm() }) {
                    Text("Annulla")
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(veicoli, key = { it.id }) { v ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${v.targa} — ${v.modello}", style = MaterialTheme.typography.titleMedium)
                        Text("Km: ${v.kmAttuali}")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                editingItem = v
                                targa = v.targa
                                modello = v.modello
                                km = v.kmAttuali.toString()
                            }) {
                                Text("Modifica")
                            }
                            TextButton(onClick = { vehicleToDelete = v }) {
                                Text("Elimina")
                            }
                        }
                    }
                }
            }
        }
    }

    vehicleToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { vehicleToDelete = null },
            title = { Text("Eliminare veicolo?") },
            text = {
                Text("Verranno eliminati ${target.targa} (${target.modello}) e anche le relative scadenze, rifornimenti e manutenzioni.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(target.id)
                        if (editingItem?.id == target.id) resetForm()
                        vehicleToDelete = null
                    }
                ) {
                    Text("Elimina")
                }
            },
            dismissButton = {
                TextButton(onClick = { vehicleToDelete = null }) {
                    Text("Annulla")
                }
            }
        )
    }
}

@Composable
private fun VehicleDropdown(
    veicoli: List<Veicolo>,
    selectedId: Long,
    onSelect: (Long) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val current = veicoli.firstOrNull { it.id == selectedId } ?: veicoli.firstOrNull()

    Box {
        OutlinedButton(
            onClick = { if (veicoli.isNotEmpty()) expanded = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (current != null) "Veicolo: ${current.targa} (${current.modello})"
                else "Nessun veicolo — aggiungine uno in Veicoli"
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            veicoli.forEach { v ->
                DropdownMenuItem(
                    text = { Text("${v.targa} — ${v.modello}") },
                    onClick = {
                        onSelect(v.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun DeadlinesTab(
    veicoli: List<Veicolo>,
    selectedVeicoloId: Long,
    onSelectVeicolo: (Long) -> Unit,
    scadenze: List<Scadenza>,
    onSave: (Long, String, String, String) -> Unit,
    onUpdate: (Scadenza) -> Unit,
    onDelete: (Long) -> Unit
) {
    var tipo by remember { mutableStateOf("") }
    var dataScadenza by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<Scadenza?>(null) }
    var itemToDelete by remember { mutableStateOf<Scadenza?>(null) }
    val activeVehicleId = veicoli.firstOrNull { it.id == selectedVeicoloId }?.id ?: veicoli.firstOrNull()?.id

    fun resetForm() {
        tipo = ""
        dataScadenza = ""
        note = ""
        editingItem = null
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Scadenze", style = MaterialTheme.typography.headlineSmall)
        VehicleDropdown(veicoli = veicoli, selectedId = selectedVeicoloId, onSelect = onSelectVeicolo)

        OutlinedTextField(
            value = tipo,
            onValueChange = { tipo = it },
            label = { Text("Tipo (es. Assicurazione, Bollo, Revisione)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = dataScadenza,
            onValueChange = { dataScadenza = it },
            label = { Text("Data (es. 2027-06-15)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note (opzionale)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val currentEditing = editingItem
                    if (currentEditing != null) {
                        if (tipo.isNotBlank() && dataScadenza.isNotBlank()) {
                            onUpdate(
                                currentEditing.copy(
                                    tipo = tipo.trim(),
                                    dataScadenza = dataScadenza.trim(),
                                    note = note.trim().ifBlank { null }
                                )
                            )
                            resetForm()
                        }
                    } else {
                        val id = activeVehicleId
                        if (id != null && tipo.isNotBlank() && dataScadenza.isNotBlank()) {
                            onSave(id, tipo, dataScadenza, note)
                            resetForm()
                        }
                    }
                },
                enabled = activeVehicleId != null || editingItem != null,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (editingItem != null) "Aggiorna scadenza" else "Salva scadenza")
            }
            if (editingItem != null) {
                OutlinedButton(onClick = { resetForm() }) {
                    Text("Annulla")
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(scadenze, key = { it.id }) { s ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${s.tipo} — ${s.dataScadenza}", style = MaterialTheme.typography.titleMedium)
                        s.note?.let { Text(it) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                editingItem = s
                                tipo = s.tipo
                                dataScadenza = s.dataScadenza
                                note = s.note.orEmpty()
                            }) {
                                Text("Modifica")
                            }
                            TextButton(onClick = { itemToDelete = s }) {
                                Text("Elimina")
                            }
                        }
                    }
                }
            }
        }
    }

    itemToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Eliminare scadenza?") },
            text = { Text("Vuoi eliminare \"${target.tipo}\" del ${target.dataScadenza}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(target.id)
                        if (editingItem?.id == target.id) resetForm()
                        itemToDelete = null
                    }
                ) {
                    Text("Elimina")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Annulla")
                }
            }
        )
    }
}

@Composable
private fun FuelTab(
    veicoli: List<Veicolo>,
    selectedVeicoloId: Long,
    onSelectVeicolo: (Long) -> Unit,
    rifornimenti: List<Rifornimento>,
    onSave: (Long, String, String, String, String) -> Unit,
    onUpdate: (Rifornimento) -> Unit,
    onDelete: (Long) -> Unit
) {
    var data by remember { mutableStateOf("") }
    var litri by remember { mutableStateOf("") }
    var euroTotale by remember { mutableStateOf("") }
    var km by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<Rifornimento?>(null) }
    var itemToDelete by remember { mutableStateOf<Rifornimento?>(null) }
    val activeVehicleId = veicoli.firstOrNull { it.id == selectedVeicoloId }?.id ?: veicoli.firstOrNull()?.id

    val litriNum = litri.replace(',', '.').toDoubleOrNull() ?: 0.0
    val euroNum = euroTotale.replace(',', '.').toDoubleOrNull() ?: 0.0
    val euroPerLitroLive = if (litriNum > 0.0 && euroNum > 0.0) euroNum / litriNum else null

    fun resetForm() {
        data = ""
        litri = ""
        euroTotale = ""
        km = ""
        editingItem = null
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Rifornimenti", style = MaterialTheme.typography.headlineSmall)
        VehicleDropdown(veicoli = veicoli, selectedId = selectedVeicoloId, onSelect = onSelectVeicolo)

        OutlinedTextField(
            value = data,
            onValueChange = { data = it },
            label = { Text("Data (es. 2026-12-27)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = litri,
                onValueChange = { litri = it },
                label = { Text("Litri") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = euroTotale,
                onValueChange = { euroTotale = it },
                label = { Text("Euro totale") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = if (euroPerLitroLive != null) {
                "Euro x litro: ${String.format("%.3f", euroPerLitroLive)} €/L"
            } else {
                "Euro x litro: —"
            },
            style = MaterialTheme.typography.bodyMedium
        )

        OutlinedTextField(
            value = km,
            onValueChange = { km = it.filter { ch -> ch.isDigit() } },
            label = { Text("Km al rifornimento") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val currentEditing = editingItem
                    if (currentEditing != null) {
                        if (data.isNotBlank() && litri.isNotBlank() && euroTotale.isNotBlank()) {
                            onUpdate(
                                currentEditing.copy(
                                    data = data.trim(),
                                    litri = litri.replace(',', '.').toDoubleOrNull() ?: 0.0,
                                    importoEuro = euroTotale.replace(',', '.').toDoubleOrNull() ?: 0.0,
                                    km = km.toIntOrNull() ?: 0
                                )
                            )
                            resetForm()
                        }
                    } else {
                        val id = activeVehicleId
                        if (id != null && data.isNotBlank() && litri.isNotBlank() && euroTotale.isNotBlank()) {
                            onSave(id, data, litri, euroTotale, km)
                            resetForm()
                        }
                    }
                },
                enabled = activeVehicleId != null || editingItem != null,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (editingItem != null) "Aggiorna rifornimento" else "Salva rifornimento")
            }
            if (editingItem != null) {
                OutlinedButton(onClick = { resetForm() }) {
                    Text("Annulla")
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(rifornimenti, key = { it.id }) { r ->
                val prezzoLitro = if (r.litri > 0.0) r.importoEuro / r.litri else 0.0
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "${r.data} — ${r.litri} L / ${String.format("%.2f", r.importoEuro)} € totali",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text("Euro x litro: ${String.format("%.3f", prezzoLitro)} €/L  •  Km: ${r.km}")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                editingItem = r
                                data = r.data
                                litri = if (r.litri == 0.0) "" else r.litri.toString()
                                euroTotale = if (r.importoEuro == 0.0) "" else r.importoEuro.toString()
                                km = if (r.km == 0) "" else r.km.toString()
                            }) {
                                Text("Modifica")
                            }
                            TextButton(onClick = { itemToDelete = r }) {
                                Text("Elimina")
                            }
                        }
                    }
                }
            }
        }
    }

    itemToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Eliminare rifornimento?") },
            text = { Text("Vuoi eliminare il rifornimento del ${target.data}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(target.id)
                        if (editingItem?.id == target.id) resetForm()
                        itemToDelete = null
                    }
                ) {
                    Text("Elimina")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Annulla")
                }
            }
        )
    }
}

@Composable
private fun MaintenanceTab(
    veicoli: List<Veicolo>,
    selectedVeicoloId: Long,
    onSelectVeicolo: (Long) -> Unit,
    manutenzioni: List<Manutenzione>,
    onSave: (Long, String, String, String, String, String) -> Unit,
    onUpdate: (Manutenzione) -> Unit,
    onDelete: (Long) -> Unit
) {
    var data by remember { mutableStateOf("") }
    var intervento by remember { mutableStateOf("") }
    var costo by remember { mutableStateOf("") }
    var km by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<Manutenzione?>(null) }
    var itemToDelete by remember { mutableStateOf<Manutenzione?>(null) }

    val activeVehicleId = veicoli.firstOrNull { it.id == selectedVeicoloId }?.id ?: veicoli.firstOrNull()?.id

    fun resetForm() {
        data = ""
        intervento = ""
        costo = ""
        km = ""
        note = ""
        editingItem = null
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Manutenzioni", style = MaterialTheme.typography.headlineSmall)
        VehicleDropdown(veicoli = veicoli, selectedId = selectedVeicoloId, onSelect = onSelectVeicolo)

        OutlinedTextField(
            value = data,
            onValueChange = { data = it },
            label = { Text("Data (es. 2026-12-27)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = intervento,
            onValueChange = { intervento = it },
            label = { Text("Intervento (es. Tagliando olio, Freni)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = costo,
                onValueChange = { costo = it },
                label = { Text("Costo €") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = km,
                onValueChange = { km = it.filter { ch -> ch.isDigit() } },
                label = { Text("Km") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note (opzionale)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val currentEditing = editingItem
                    if (currentEditing != null) {
                        if (data.isNotBlank() && intervento.isNotBlank()) {
                            onUpdate(
                                currentEditing.copy(
                                    data = data.trim(),
                                    intervento = intervento.trim(),
                                    costoEuro = costo.replace(',', '.').toDoubleOrNull() ?: 0.0,
                                    km = km.toIntOrNull() ?: 0,
                                    note = note.trim().ifBlank { null }
                                )
                            )
                            resetForm()
                        }
                    } else {
                        val id = activeVehicleId
                        if (id != null && data.isNotBlank() && intervento.isNotBlank()) {
                            onSave(id, data, intervento, costo, km, note)
                            resetForm()
                        }
                    }
                },
                enabled = activeVehicleId != null || editingItem != null,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (editingItem != null) "Aggiorna manutenzione" else "Salva manutenzione")
            }

            if (editingItem != null) {
                OutlinedButton(onClick = { resetForm() }) {
                    Text("Annulla")
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(manutenzioni, key = { it.id }) { m ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "${m.data} — ${m.intervento}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text("Costo: ${m.costoEuro} €  •  Km: ${m.km}")
                        m.note?.let { Text(it) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                editingItem = m
                                data = m.data
                                intervento = m.intervento
                                costo = if (m.costoEuro == 0.0) "" else m.costoEuro.toString()
                                km = if (m.km == 0) "" else m.km.toString()
                                note = m.note.orEmpty()
                            }) {
                                Text("Modifica")
                            }
                            TextButton(onClick = { itemToDelete = m }) {
                                Text("Elimina")
                            }
                        }
                    }
                }
            }
        }
    }

    itemToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Eliminare manutenzione?") },
            text = { Text("Vuoi eliminare \"${target.intervento}\" del ${target.data}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(target.id)
                        if (editingItem?.id == target.id) resetForm()
                        itemToDelete = null
                    }
                ) {
                    Text("Elimina")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Annulla")
                }
            }
        )
    }
}
