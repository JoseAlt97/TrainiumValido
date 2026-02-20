package com.example.trainium2

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.trainium2.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

// Modelo de datos exacto del código funcional
data class Plato(
    val id: Int,
    val autor: String,
    val nombrePlato: String,
    val descripcion: String,
    val calorias: Int
)

@Composable
fun PlatosScreen(onBack: () -> Unit) {
    var platoDelDia by remember { mutableStateOf<Plato?>(null) }
    var cargando by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    // Animaciones visuales de entrada
    var visible by remember { mutableStateOf(false) }
    val alphaAnim by animateFloatAsState(if (visible) 1f else 0f, tween(800), label = "alpha")
    val scaleAnim by animateFloatAsState(if (visible) 1f else 0.8f, tween(800, easing = FastOutSlowInEasing), label = "scale")

    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    val glowAlpha by infiniteTransition.animateFloat(0.15f, 0.4f, infiniteRepeatable(tween(2000), RepeatMode.Reverse), label = "ga")

    fun cargarPlato() {
        cargando = true
        errorMsg = ""
        visible = false
        scope.launch(Dispatchers.IO) {
            val conn = DatabaseAdmin.connection()
            val listaTotal = mutableListOf<Plato>()

            if (conn != null) {
                try {
                    // Consulta funcional original con LEFT JOIN
                    val query = """
                         SELECT p.ID, IFNULL(u.NOMBRE, 'Usuario Anónimo') as AUTOR, 
                         p.NOMBRE as PLATONOMBRE, p.DESCRIPCION, p.CALORIAS 
                         FROM platos p 
                         LEFT JOIN usuario u ON p.ID_USUARIO = u.ID
                         """.trimIndent()

                    val stmt = conn.prepareStatement(query)
                    val rs = stmt.executeQuery()
                    while (rs.next()) {
                        listaTotal.add(Plato(
                            rs.getInt("ID"),
                            rs.getString("AUTOR"),
                            rs.getString("PLATONOMBRE"),
                            rs.getString("DESCRIPCION"),
                            rs.getInt("CALORIAS")
                        ))
                    }
                    conn.close()
                } catch (e: Exception) {
                    errorMsg = "Error: ${e.message}"
                }
            } else {
                errorMsg = "Sin conexión"
            }

            withContext(Dispatchers.Main) {
                cargando = false
                if (listaTotal.isNotEmpty()) {
                    // Lógica de rotación por día del año
                    val diaDelAño = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
                    val indice = diaDelAño % listaTotal.size
                    platoDelDia = listaTotal[indice]
                    delay(100)
                    visible = true
                } else if (errorMsg.isEmpty()) {
                    errorMsg = "No hay platos registrados"
                }
            }
        }
    }

    LaunchedEffect(Unit) { cargarPlato() }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(BlueDark, BlueMid, BlueDeep)))) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {

            // ── Header ──
            Row(Modifier.fillMaxWidth().alpha(alphaAnim), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← Volver", color = BlueAccent, fontWeight = FontWeight.Bold) }
                Column(Modifier.weight(1f)) {
                    Text("Nutrición", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Recomendación diaria", fontSize = 12.sp, color = Color.White.copy(0.35f))
                }
                IconButton(onClick = { cargarPlato() }) { Icon(Icons.Default.Refresh, null, tint = BlueAccent) }
            }

            Spacer(Modifier.height(30.dp))

            if (cargando) {
                Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = BlueAccent)
                }
            } else if (errorMsg.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("⚠️", fontSize = 50.sp)
                    Text(errorMsg, color = Color.White, textAlign = TextAlign.Center)
                    Button(onClick = { cargarPlato() }, Modifier.padding(top = 16.dp)) { Text("Reintentar") }
                }
            } else {
                platoDelDia?.let { plato ->
                    // ── Hero Section (Solo Visual) ──
                    Box(Modifier.fillMaxWidth().alpha(alphaAnim).scale(scaleAnim), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(140.dp).shadow(25.dp, CircleShape, ambientColor = BlueAccent.copy(glowAlpha), spotColor = BlueAccent.copy(glowAlpha)).background(Brush.radialGradient(listOf(BlueAccent.copy(glowAlpha), Color.Transparent)), CircleShape))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🍽️", fontSize = 80.sp)
                            Text("PLATO DEL DÍA", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = BlueAccent.copy(0.7f), letterSpacing = 3.sp)
                        }
                    }

                    Spacer(Modifier.height(25.dp))

                    // ── Card de Información del Plato ──
                    Card(
                        modifier = Modifier.fillMaxWidth().alpha(alphaAnim).shadow(15.dp, RoundedCornerShape(22.dp)),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF162347).copy(0.8f))
                    ) {
                        Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            // Nombre del plato
                            Text(plato.nombrePlato, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
                            // Autor
                            Text("por ${plato.autor}", color = BlueSoft.copy(0.6f), fontSize = 14.sp)

                            Spacer(Modifier.height(20.dp))

                            // Calorías
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("🔥", fontSize = 18.sp)
                                Spacer(Modifier.width(8.dp))
                                Text("${plato.calorias} kcal", color = BlueAccent, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            }

                            Spacer(Modifier.height(20.dp))
                            HorizontalDivider(color = Color.White.copy(0.1f), thickness = 1.dp)
                            Spacer(Modifier.height(20.dp))

                            // Descripción
                            Text(plato.descripcion, color = Color.White.copy(0.7f), textAlign = TextAlign.Center, fontSize = 16.sp, lineHeight = 24.sp)
                        }
                    }
                    Spacer(Modifier.height(40.dp))
                }
            }
        }
    }
}