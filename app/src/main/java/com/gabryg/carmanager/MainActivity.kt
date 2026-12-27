package com.gabryg.carmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gabryg.carmanager.data.AppDatabase
import com.gabryg.carmanager.data.Veicolo
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = AppDatabase.get(this).carDao()

        setContent {
            MaterialTheme {
                val veicoli by dao.getVeicoli().collectAsState(initial = emptyList())
                val scope = rememberCoroutineScope()

                var targa by remember { mutableStateOf("") }
                var modello by remember { mutableStateOf("") }

                Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
                    Column(
                        modifier = Modifier
                            .padding(padding)
                            .padding(16.dp)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Car Manager (Offline)", style = MaterialTheme.typography.headlineSmall)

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

                        Button(
                            onClick = {
                                if (targa.isNotBlank() && modello.isNotBlank()) {
                                    val nuovo = Veicolo(
                                        targa = targa.trim(),
                                        modello = modello.trim()
                                    )
                                    targa = ""
                                    modello = ""
                                    scope.launch { dao.insertVeicolo(nuovo) }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Salva veicolo")
                        }

                        HorizontalDivider()

                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(veicoli, key = { it.id }) { v ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("${v.modello} — ${v.targa}", style = MaterialTheme.typography.titleMedium)
                                        Text("Km: ${v.kmAttuali}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
