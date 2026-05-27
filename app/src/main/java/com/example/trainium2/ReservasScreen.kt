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
import androidx.compose.material.icons.filled.Delete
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
import com.example.trainium2.models.ReservaConDetalles
import com.example.trainium2.ui.theme.*
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ReservasScreen(isAdmin: Boolean, idUsuario: Int, isDarkTheme: Boolean, onBack: () -> Unit) {
    var reservas by remember { mutableStateOf(listOf<ReservaConDetalles>()) }
    var cargando by remember { mutableStateOf(true) }
    var errorConexion by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var headerVisible by remember { mutableStateOf(false) }
    var countVisible by remember { mutableStateOf(false) }
    val headerAlpha by animateFloatAsState(if (headerVisible) 1f else 0f, tween(500), label = "h")
    val countAlpha by animateFloatAsState(if (countVisible) 1f else 0f, tween(600), label = "c")
    val countScale by animateFloatAsState(if (countVisible) 1f else 0.9f, tween(600, easing = FastOutSlowInEasing), label = "cs")

    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    val glowAlpha by infiniteTransition.animateFloat(0.1f, 0.25f, infiniteRepeatable(tween(2500), RepeatMode.Reverse), label = "g")

    val textColor = if (isDarkTheme) Color.White else BlueDark
    val subtitleColor = if (isDarkTheme) Color.White.copy(0.35f) else BlueDark.copy(0.4f)
    val cardBg = if (isDarkTheme) Color(0xFF162347) else Color.White
    
    val bgBrush = if (isDarkTheme) {
        Brush.verticalGradient(listOf(BlueDark, BlueMid, BlueDeep))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFF0F4FF), Color(0xFFE3ECFF), Color(0xFFD6E4FF)))
    }

    fun cargarDatos() {
        cargando = true; errorConexion = false; headerVisible = false; countVisible = false
        scope.launch {
            try {
                val data = withContext(Dispatchers.IO) {
                    val columns = Columns.raw("*, usuarios(*), maquinas(*)")
                    if (isAdmin) {
                        SupabaseClient.client.from("reservas")
                            .select(columns)
                            .decodeList<ReservaConDetalles>()
                    } else {
                        SupabaseClient.client.from("reservas")
                            .select(columns) {
                                filter {
                                    eq("id_usuario", idUsuario)
                                }
                            }
                            .decodeList<ReservaConDetalles>()
                    }
                }
                
                withContext(Dispatchers.Main) {
                    reservas = data
                    cargando = false; delay(80); headerVisible = true; delay(150); countVisible = true
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    errorConexion = true; cargando = false; headerVisible = true
                }
            }
        }
    }
    
    LaunchedEffect(Unit) { cargarDatos() }

    Box(Modifier.fillMaxSize().background(bgBrush)) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(Modifier.fillMaxWidth().alpha(headerAlpha), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← Volver", color = BlueAccent, fontWeight = FontWeight.Bold) }
                Column(Modifier.weight(1f)) {
                    Text("Mis Reservas", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = textColor)
                    Text(if (isAdmin) "Gestión de reservas" else "Tus reservas activas", fontSize = 12.sp, color = subtitleColor)
                }
                IconButton(onClick = { cargarDatos() }) { Icon(Icons.Default.Refresh, null, tint = BlueAccent) }
            }
            Spacer(Modifier.height(16.dp))

            if (cargando) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = BlueAccent) }
            } else if (errorConexion) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("⚠️", fontSize = 48.sp); Spacer(Modifier.height(12.dp))
                        Text("Error de conexión", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = textColor)
                        Button(onClick = { cargarDatos() }, colors = ButtonDefaults.buttonColors(containerColor = BlueAccent)) { Text("Reintentar", color = Color.White) }
                    }
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth().alpha(countAlpha).scale(countScale)
                        .shadow(12.dp, RoundedCornerShape(18.dp), ambientColor = BlueAccent.copy(glowAlpha), spotColor = BlueAccent.copy(glowAlpha)),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(BlueAccent.copy(0.12f), BlueElectric.copy(0.06f)))).padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(44.dp).background(BlueAccent.copy(0.15f), CircleShape), contentAlignment = Alignment.Center) { Text("📅", fontSize = 22.sp) }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text("RESERVAS ACTIVAS", fontSize = 11.sp, color = textColor.copy(0.4f), fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                                Text("${reservas.size}", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = BlueAccent)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    itemsIndexed(reservas) { index, r ->
                        var itemVisible by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) { delay(index * 40L); itemVisible = true }
                        val itemAlpha by animateFloatAsState(if (itemVisible) 1f else 0f, tween(400))

                        Card(
                            modifier = Modifier.fillMaxWidth().alpha(itemAlpha).shadow(4.dp, RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBg)
                        ) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(40.dp).background(BlueAccent.copy(0.1f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Text("🏋️", fontSize = 18.sp) }
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(r.maquina?.nombre ?: "Máquina Desconocida", fontWeight = FontWeight.SemiBold, color = textColor, fontSize = 15.sp)
                                    Text("${r.fecha}  |  ${r.horaInicio}-${r.horaFin}", fontSize = 12.sp, color = subtitleColor)
                                    if (isAdmin) Text("👤 ${r.usuario?.nombre ?: "Usuario"}", fontSize = 12.sp, color = textColor.copy(0.5f))
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        try {
                                            withContext(Dispatchers.IO) {
                                                SupabaseClient.client.from("reservas").delete {
                                                    filter {
                                                        eq("id", r.id)
                                                    }
                                                }
                                            }
                                            withContext(Dispatchers.Main) {
                                                cargarDatos()
                                                Toast.makeText(context, "Reserva eliminada", Toast.LENGTH_SHORT).show()
                                            }
                                        } catch (e: Exception) {
                                            withContext(Dispatchers.Main) {
                                                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }) { Icon(Icons.Default.Delete, null, tint = Color(0xFFFF6B6B).copy(0.6f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}
