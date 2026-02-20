package com.example.trainium2

import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.trainium2.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

// Modelo de datos
data class PesoRegistro(val id: Int, val peso: Double, val fecha: String)

@Composable
fun RegistroScreen(idUsuario: Int, onBack: () -> Unit) {
    var registros by remember { mutableStateOf(listOf<PesoRegistro>()) }
    var pesoCampo by remember { mutableStateOf("") }
    var editandoId by remember { mutableStateOf<Int?>(null) }
    var editandoPeso by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Fecha de hoy para validaciones
    val fechaHoy = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    // Comprobar si ya existe registro de hoy
    val yaExisteHoy = registros.any { it.fecha == fechaHoy }

    // Animaciones visuales
    var visible by remember { mutableStateOf(false) }
    val alphaAnim by animateFloatAsState(if (visible) 1f else 0f, tween(600))
    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    val glowAlpha by infiniteTransition.animateFloat(0.1f, 0.3f, infiniteRepeatable(tween(2000), RepeatMode.Reverse))

    fun cargarDatos() {
        cargando = true
        visible = false
        scope.launch(Dispatchers.IO) {
            try {
                val conn = DatabaseAdmin.connection()
                val tmp = mutableListOf<PesoRegistro>()
                if (conn != null) {
                    val rs = conn.prepareStatement("SELECT ID, PESO, FECHA FROM peso_usuario WHERE ID_USUARIO = ? ORDER BY FECHA DESC")
                        .apply { setInt(1, idUsuario) }.executeQuery()
                    while (rs.next()) tmp.add(PesoRegistro(rs.getInt("ID"), rs.getDouble("PESO"), rs.getString("FECHA") ?: ""))
                    conn.close()
                }
                withContext(Dispatchers.Main) {
                    registros = tmp
                    cargando = false
                    delay(100)
                    visible = true
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    LaunchedEffect(Unit) { cargarDatos() }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(BlueDark, BlueMid, BlueDeep)))) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {

            // ── Header ──
            Row(Modifier.fillMaxWidth().alpha(alphaAnim), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← Volver", color = BlueAccent, fontWeight = FontWeight.Bold) }
                Column(Modifier.weight(1f)) {
                    Text("Progreso", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(if (yaExisteHoy) "Registro de hoy completado" else "Añade tu peso de hoy", fontSize = 12.sp, color = Color.White.copy(0.35f))
                }
                IconButton(onClick = { cargarDatos() }) { Icon(Icons.Default.Refresh, null, tint = BlueAccent) }
            }

            Spacer(Modifier.height(16.dp))

            // ── Input Card (Solo si no existe registro hoy) ──
            if (!yaExisteHoy) {
                Card(
                    modifier = Modifier.fillMaxWidth().alpha(alphaAnim).shadow(12.dp, RoundedCornerShape(20.dp), ambientColor = BlueAccent.copy(glowAlpha)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF162347))
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = pesoCampo, onValueChange = { pesoCampo = it },
                            modifier = Modifier.weight(1f), label = { Text("Peso actual (kg)") },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                        )
                        Spacer(Modifier.width(12.dp))
                        FloatingActionButton(
                            onClick = {
                                val pesoVal = pesoCampo.replace(",", ".").toDoubleOrNull()
                                if (pesoVal == null) return@FloatingActionButton
                                scope.launch(Dispatchers.IO) {
                                    val conn = DatabaseAdmin.connection()
                                    if (conn != null) {
                                        conn.prepareStatement("INSERT INTO peso_usuario (ID_USUARIO, PESO, FECHA) VALUES (?, ?, ?)")
                                            .apply { setInt(1, idUsuario); setDouble(2, pesoVal); setString(3, fechaHoy); executeUpdate() }
                                        conn.close()
                                        withContext(Dispatchers.Main) { pesoCampo = ""; cargarDatos() }
                                    }
                                }
                            },
                            containerColor = BlueAccent, modifier = Modifier.size(50.dp)
                        ) { Icon(Icons.Default.Add, null, tint = Color.White) }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            if (cargando) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally), color = BlueAccent)
            } else {
                Text("HISTORIAL", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(0.3f), letterSpacing = 3.sp)
                Spacer(Modifier.height(12.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(registros) { index, reg ->
                        val esHoy = reg.fecha == fechaHoy // Condición clave

                        Card(
                            modifier = Modifier.fillMaxWidth().alpha(alphaAnim),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = if (esHoy) Color(0xFF1E2D52) else Color(0xFF162347))
                        ) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(8.dp).background(if (esHoy) BlueAccent else Color.White.copy(0.2f), CircleShape))
                                Spacer(Modifier.width(16.dp))

                                Column(Modifier.weight(1f)) {
                                    if (editandoId == reg.id) {
                                        OutlinedTextField(
                                            value = editandoPeso, onValueChange = { editandoPeso = it },
                                            modifier = Modifier.width(90.dp), singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White)
                                        )
                                    } else {
                                        Text("${reg.peso} kg", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 18.sp)
                                        Text(if (esHoy) "Hoy" else reg.fecha, fontSize = 12.sp, color = Color.White.copy(0.4f))
                                    }
                                }

                                // Botones condicionales: Solo para el registro de HOY
                                if (esHoy) {
                                    if (editandoId == reg.id) {
                                        IconButton(onClick = {
                                            val np = editandoPeso.replace(",", ".").toDoubleOrNull() ?: return@IconButton
                                            scope.launch(Dispatchers.IO) {
                                                val conn = DatabaseAdmin.connection()
                                                if (conn != null) {
                                                    conn.prepareStatement("UPDATE peso_usuario SET PESO = ? WHERE ID = ?")
                                                        .apply { setDouble(1, np); setInt(2, reg.id); executeUpdate() }
                                                    conn.close()
                                                    withContext(Dispatchers.Main) { editandoId = null; cargarDatos() }
                                                }
                                            }
                                        }) { Text("✓", color = BlueAccent, fontWeight = FontWeight.Bold) }
                                    } else {
                                        IconButton(onClick = { editandoId = reg.id; editandoPeso = reg.peso.toString() }) {
                                            Icon(Icons.Default.Edit, null, tint = Color.White.copy(0.5f), modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    IconButton(onClick = {
                                        scope.launch(Dispatchers.IO) {
                                            val conn = DatabaseAdmin.connection()
                                            if (conn != null) {
                                                conn.prepareStatement("DELETE FROM peso_usuario WHERE ID = ?")
                                                    .apply { setInt(1, reg.id); executeUpdate() }
                                                conn.close()
                                                withContext(Dispatchers.Main) { cargarDatos() }
                                            }
                                        }
                                    }) {
                                        Icon(Icons.Default.Delete, null, tint = Color(0xFFFF6B6B).copy(0.7f), modifier = Modifier.size(18.dp))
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