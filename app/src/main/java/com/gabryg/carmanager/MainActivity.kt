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
                    onDeleteVeicolo = { veicoloId ->
                        lifecycleScope.launch { dao.deleteVeicoloById(veicoloId) }
                    },
                    onAddScadenza = { scadenza ->
                        lifecycleScope.launch { dao.insertScadenza(scadenza) }
                    },
                    onAddRifornimento = { rifornimento ->
                        lifecycleScope.launch { dao.insertRifornimento(rifornimento) }
                    },
                    onAddManutenzione = { manutenzione ->
                        lifecycleScope.launch { dao.insertManutenzione(manutenzione) }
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
    onDeleteVeicolo: (Long) -> Unit,
    onAddScadenza: (Scadenza) -> Unit,
    onAddRifornimento: (Rifornimento) -> Unit,
    onAddManutenzione: (Manutenzione) -> Unit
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
                    }
                )

                Tab.FUEL -> FuelTab(
                    veicoli = veicoli,
                    selectedVeicoloId = selectedVeicoloId,
                    onSelectVeicolo = { selectedVeicoloId = it },
                    rifornimenti = rifornimenti,
                    onSave = { veicoloId, data, litri, euro, km ->
                        val litriVal = litri.replace(',', '.').toDoubleOrNull() ?: 0.0
                        val euroVal = euro.replace(',', '.').toDoubleOrNull() ?: 0.0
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
                    }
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
                    }
                )
            }
        }
    }
}

@Composable
private fun VehiclesTab(
    veicoli: List<Veicolo>,
    onSave: (String, String, String) -> Unit,
    onDelete: (Long) -> Unit
) {
    var targa by remember { mutableStateOf("") }
    var modello by remember { mutableStateOf("") }
    var km by remember { mutableStateOf("") }
    var vehicleToDelete by remember { mutableStateOf<Veicolo?>(null) }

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

        Button(
            onClick = {
                if (targa.isNotBlank() && modello.isNotBlank()) {
                    onSave(targa, modello, km)
                    targa = ""
                    modello = ""
                    km = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Salva veicolo")
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(veicoli, key = { it.id }) { v ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${v.targa} — ${v.modello}", style = MaterialTheme.typography.titleMedium)
                            Text("Km: ${v.kmAttuali}")
                        }
                        TextButton(onClick = { vehicleToDelete = v }) {
                            Text("Elimina")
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
    onSave: (Long, String, String, String) -> Unit
) {
    var tipo by remember { mutableStateOf("") }
    var dataScadenza by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val activeVehicleId = veicoli.firstOrNull { it.id == selectedVeicoloId }?.id ?: veicoli.firstOrNull()?.id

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

        Button(
            onClick = {
                val id = activeVehicleId
                if (id != null && tipo.isNotBlank() && dataScadenza.isNotBlank()) {
                    onSave(id, tipo, dataScadenza, note)
                    tipo = ""
                    dataScadenza = ""
                    note = ""
                }
            },
            enabled = activeVehicleId != null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Salva scadenza")
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(scadenze, key = { it.id }) { s ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${s.tipo} — ${s.dataScadenza}", style = MaterialTheme.typography.titleMedium)
                        s.note?.let { Text(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FuelTab(
    veicoli: List<Veicolo>,
    selectedVeicoloId: Long,
    onSelectVeicolo: (Long) -> Unit,
    rifornimenti: List<Rifornimento>,
    onSave: (Long, String, String, String, String) -> Unit
) {
    var data by remember { mutableStateOf("") }
    var litri by remember { mutableStateOf("") }
    var euro by remember { mutableStateOf("") }
    var km by remember { mutableStateOf("") }
    val activeVehicleId = veicoli.firstOrNull { it.id == selectedVeicoloId }?.id ?: veicoli.firstOrNull()?.id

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
                value = euro,
                onValueChange = { euro = it },
                label = { Text("Euro") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = km,
            onValueChange = { km = it.filter { ch -> ch.isDigit() } },
            label = { Text("Km al rifornimento") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                val id = activeVehicleId
                if (id != null && data.isNotBlank() && litri.isNotBlank() && euro.isNotBlank()) {
                    onSave(id, data, litri, euro, km)
                    data = ""
                    litri = ""
                    euro = ""
                    km = ""
                }
            },
            enabled = activeVehicleId != null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Salva rifornimento")
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(rifornimenti, key = { it.id }) { r ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "${r.data} — ${r.litri} L / ${r.importoEuro} €",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text("Km: ${r.km}")
                    }
                }
            }
        }
    }
}

@Composable
private fun MaintenanceTab(
    veicoli: List<Veicolo>,
    selectedVeicoloId: Long,
    onSelectVeicolo: (Long) -> Unit,
    manutenzioni: List<Manutenzione>,
    onSave: (Long, String, String, String, String, String) -> Unit
) {
    var data by remember { mutableStateOf("") }
    var intervento by remember { mutableStateOf("") }
    var costo by remember { mutableStateOf("") }
    var km by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val activeVehicleId = veicoli.firstOrNull { it.id == selectedVeicoloId }?.id ?: veicoli.firstOrNull()?.id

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

        Button(
            onClick = {
                val id = activeVehicleId
                if (id != null && data.isNotBlank() && intervento.isNotBlank()) {
                    onSave(id, data, intervento, costo, km, note)
                    data = ""
                    intervento = ""
                    costo = ""
                    km = ""
                    note = ""
                }
            },
            enabled = activeVehicleId != null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Salva manutenzione")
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
                    }
                }
            }
        }
    }
}
