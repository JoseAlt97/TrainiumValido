package com.example.trainium2

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.trainium2.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Modelo de datos para el historial
data class Pago(
    val id: Int,
    val monto: Double,
    val fecha: String,
    val tipo: String,
    val metodo: String
)

@Composable
fun HistorialScreen(idUsuario: Int, onBack: () -> Unit) {
    var pagos by remember { mutableStateOf(listOf<Pago>()) }
    var cargando by remember { mutableStateOf(true) }
    var errorConexion by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Animación de entrada
    var visible by remember { mutableStateOf(false) }
    val alphaHeader by animateFloatAsState(if (visible) 1f else 0f, tween(800), label = "h")

    fun cargarDatos() {
        cargando = true
        errorConexion = false
        scope.launch(Dispatchers.IO) {
            try {
                val conn = DatabaseAdmin.connection()
                if (conn != null) {
                    // Usamos la estructura: id_usuario, monto, fecha_pago, tipo, metodo_pago
                    val query = "SELECT ID, monto, fecha_pago, tipo, metodo_pago FROM pagos WHERE id_usuario = ? ORDER BY fecha_pago DESC"
                    val pstmt = conn.prepareStatement(query)
                    pstmt.setInt(1, idUsuario)

                    val rs = pstmt.executeQuery()
                    val lista = mutableListOf<Pago>()

                    while (rs.next()) {
                        lista.add(Pago(
                            id = rs.getInt("ID"),
                            monto = rs.getDouble("monto"),
                            fecha = rs.getString("fecha_pago") ?: "",
                            tipo = rs.getString("tipo") ?: "Plan",
                            metodo = rs.getString("metodo_pago") ?: "Tarjeta"
                        ))
                    }
                    conn.close()

                    withContext(Dispatchers.Main) {
                        pagos = lista
                        cargando = false
                    }
                } else {
                    withContext(Dispatchers.Main) { errorConexion = true; cargando = false }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) { errorConexion = true; cargando = false }
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(100)
        visible = true
        cargarDatos()
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(BlueDark, BlueMid, BlueDeep)))) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {

            Spacer(Modifier.height(40.dp))
            Row(Modifier.fillMaxWidth().alpha(alphaHeader), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← Volver", color = BlueAccent, fontWeight = FontWeight.Bold) }
                Column(Modifier.weight(1f)) {
                    Text("Pagos", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Tu historial financiero", fontSize = 12.sp, color = Color.White.copy(0.4f))
                }
            }

            Spacer(Modifier.height(30.dp))

            if (cargando) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = BlueAccent)
                }
            } else if (errorConexion || pagos.isEmpty()) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (errorConexion) "⚠️ Error de conexión"
                        else "Sin pagos registrados para usuario: $idUsuario",
                        color = Color.White.copy(0.6f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { cargarDatos() }, colors = ButtonDefaults.buttonColors(containerColor = BlueAccent.copy(0.1f))) {
                        Icon(Icons.Default.Refresh, null, tint = BlueAccent)
                        Text(" Reintentar", color = BlueAccent)
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 40.dp)) {
                    itemsIndexed(pagos) { index, pago ->
                        var itemVisible by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) { delay(index * 100L); itemVisible = true }

                        val animAlpha by animateFloatAsState(if (itemVisible) 1f else 0f, tween(400))

                        Card(
                            modifier = Modifier.fillMaxWidth().alpha(animAlpha).shadow(8.dp, RoundedCornerShape(18.dp)),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF162347))
                        ) {
                            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(40.dp).background(BlueAccent.copy(0.1f), CircleShape), contentAlignment = Alignment.Center) {
                                    Text(if (pago.metodo.contains("Tarj", true)) "💳" else "💰")
                                }

                                Spacer(Modifier.width(16.dp))

                                Column(Modifier.weight(1f)) {
                                    Text(pago.tipo, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text(pago.fecha, fontSize = 11.sp, color = Color.White.copy(0.4f))
                                }

                                Text("${pago.monto}€", fontWeight = FontWeight.ExtraBold, color = BlueAccent, fontSize = 18.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}