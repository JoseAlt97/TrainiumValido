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
import com.example.trainium2.models.PesoUsuario
import com.example.trainium2.ui.theme.*
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun RegistroScreen(idUsuario: Int, isDarkTheme: Boolean, onBack: () -> Unit) {
    var registros by remember { mutableStateOf(listOf<PesoUsuario>()) }
    var pesoCampo by remember { mutableStateOf("") }
    var editandoId by remember { mutableStateOf<Int?>(null) }
    var editandoPeso by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val fechaHoy = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    val yaExisteHoy = registros.any { it.fecha == fechaHoy }

    var visible by remember { mutableStateOf(false) }
    val alphaAnim by animateFloatAsState(if (visible) 1f else 0f, tween(600), label = "alpha")
    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    val glowAlpha by infiniteTransition.animateFloat(0.1f, 0.3f, infiniteRepeatable(tween(2000), RepeatMode.Reverse), label = "glow")

    val textColor = if (isDarkTheme) Color.White else BlueDark
    val subtitleColor = if (isDarkTheme) Color.White.copy(0.35f) else BlueDark.copy(0.4f)
    val cardBg = if (isDarkTheme) Color(0xFF162347) else Color.White

    val bgBrush = if (isDarkTheme) {
        Brush.verticalGradient(listOf(BlueDark, BlueMid, BlueDeep))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFF0F4FF), Color(0xFFE3ECFF), Color(0xFFD6E4FF)))
    }

    fun cargarDatos() {
        cargando = true
        visible = false
        scope.launch {
            try {
                val data = withContext(Dispatchers.IO) {
                    SupabaseClient.client.from("peso_usuario")
                        .select {
                            filter {
                                eq("id_usuario", idUsuario)
                            }
                        }
                        .decodeList<PesoUsuario>()
                        .sortedByDescending { it.fecha }
                }
                withContext(Dispatchers.Main) {
                    registros = data
                    cargando = false
                    delay(100); visible = true
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    cargando = false
                }
            }
        }
    }

    LaunchedEffect(Unit) { cargarDatos() }

    Box(Modifier.fillMaxSize().background(bgBrush)) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(Modifier.fillMaxWidth().alpha(alphaAnim), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← Volver", color = BlueAccent, fontWeight = FontWeight.Bold) }
                Column(Modifier.weight(1f)) {
                    Text("Progreso", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = textColor)
                    Text(if (yaExisteHoy) "Registro de hoy completado" else "Añade tu peso de hoy", fontSize = 12.sp, color = subtitleColor)
                }
                IconButton(onClick = { cargarDatos() }) { Icon(Icons.Default.Refresh, null, tint = BlueAccent) }
            }

            Spacer(Modifier.height(16.dp))

            if (!yaExisteHoy) {
                Card(
                    modifier = Modifier.fillMaxWidth().alpha(alphaAnim).shadow(12.dp, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg)
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = pesoCampo, onValueChange = { pesoCampo = it },
                            modifier = Modifier.weight(1f), label = { Text("Peso actual (kg)") },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = textColor, unfocusedTextColor = textColor,
                                focusedBorderColor = BlueAccent, unfocusedBorderColor = textColor.copy(0.2f),
                                focusedLabelColor = BlueAccent, unfocusedLabelColor = textColor.copy(0.4f)
                            )
                        )
                        Spacer(Modifier.width(12.dp))
                        FloatingActionButton(
                            onClick = {
                                val p = pesoCampo.replace(",", ".").toDoubleOrNull() ?: return@FloatingActionButton
                                scope.launch {
                                    try {
                                        val nuevo = PesoUsuario(idUsuario = idUsuario, peso = p, fecha = fechaHoy)
                                        withContext(Dispatchers.IO) {
                                            SupabaseClient.client.from("peso_usuario").insert(nuevo)
                                        }
                                        withContext(Dispatchers.Main) { pesoCampo = ""; cargarDatos() }
                                    } catch (e: Exception) {
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(context, "Error al añadir: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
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
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = BlueAccent) }
            } else {
                Text("HISTORIAL", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textColor.copy(0.3f), letterSpacing = 3.sp)
                Spacer(Modifier.height(12.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(registros) { _, reg ->
                        val esHoy = reg.fecha == fechaHoy
                        Card(
                            modifier = Modifier.fillMaxWidth().alpha(alphaAnim),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = if (esHoy) (if (isDarkTheme) Color(0xFF1E2D52) else Color(0xFFE8F0FF)) else cardBg)
                        ) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(8.dp).background(if (esHoy) BlueAccent else textColor.copy(0.2f), CircleShape))
                                Spacer(Modifier.width(16.dp))

                                Column(Modifier.weight(1f)) {
                                    if (editandoId == reg.id) {
                                        OutlinedTextField(value = editandoPeso, onValueChange = { editandoPeso = it }, modifier = Modifier.width(90.dp), singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = textColor))
                                    } else {
                                        Text("${reg.peso} kg", fontWeight = FontWeight.Bold, color = textColor, fontSize = 18.sp)
                                        Text(if (esHoy) "Hoy" else reg.fecha, fontSize = 12.sp, color = textColor.copy(0.4f))
                                    }
                                }

                                if (esHoy) {
                                    if (editandoId == reg.id) {
                                        IconButton(onClick = {
                                            val np = editandoPeso.replace(",", ".").toDoubleOrNull() ?: return@IconButton
                                            scope.launch {
                                                try {
                                                    val rId = reg.id ?: return@launch
                                                    withContext(Dispatchers.IO) {
                                                        SupabaseClient.client.from("peso_usuario").update({
                                                            set("peso", np)
                                                        }) {
                                                            filter { eq("id", rId) }
                                                        }
                                                    }
                                                    withContext(Dispatchers.Main) { editandoId = null; cargarDatos() }
                                                } catch (e: Exception) {
                                                    withContext(Dispatchers.Main) {
                                                        Toast.makeText(context, "Error al actualizar: ${e.message}", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            }
                                        }) { Text("✓", color = BlueAccent, fontWeight = FontWeight.Bold) }
                                    } else {
                                        IconButton(onClick = { editandoId = reg.id; editandoPeso = reg.peso.toString() }) { Icon(Icons.Default.Edit, null, tint = textColor.copy(0.5f), modifier = Modifier.size(18.dp)) }
                                    }
                                    IconButton(onClick = {
                                        scope.launch {
                                            try {
                                                val rId = reg.id ?: return@launch
                                                withContext(Dispatchers.IO) {
                                                    SupabaseClient.client.from("peso_usuario").delete {
                                                        filter { eq("id", rId) }
                                                    }
                                                }
                                                withContext(Dispatchers.Main) { cargarDatos() }
                                            } catch (e: Exception) {
                                                withContext(Dispatchers.Main) {
                                                    Toast.makeText(context, "Error al borrar: ${e.message}", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    }) { Icon(Icons.Default.Delete, null, tint = Color(0xFFFF6B6B).copy(0.7f), modifier = Modifier.size(18.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
