package com.example.trainium2

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.trainium2.models.Plato
import com.example.trainium2.ui.theme.*
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

@Composable
fun PlatosScreen(isAdmin: Boolean, idUsuario: Int, isDarkTheme: Boolean, onBack: () -> Unit) {
    var platoDelDia by remember { mutableStateOf<Plato?>(null) }
    var sugerenciasPendientes by remember { mutableStateOf(listOf<Plato>()) }
    var cargando by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Estado para el diálogo de nueva sugerencia
    var mostrarDialogoSugerencia by remember { mutableStateOf(false) }
    var nuevoTitulo by remember { mutableStateOf("") }
    var nuevaReceta by remember { mutableStateOf("") }
    var nuevoTiempo by remember { mutableStateOf("") }
    var caloriasTexto by remember { mutableStateOf("") }
    var fotoBase64 by remember { mutableStateOf<String?>(null) }

    // Launcher para seleccionar imagen de la sugerencia
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                val base64 = withContext(Dispatchers.IO) {
                    uriToBase64(it, context.contentResolver)
                }
                fotoBase64 = base64
            }
        }
    }

    // Animaciones
    var visible by remember { mutableStateOf(false) }
    val alphaAnim by animateFloatAsState(if (visible) 1f else 0f, tween(800), label = "alpha")
    val scaleAnim by animateFloatAsState(if (visible) 1f else 0.8f, tween(800, easing = FastOutSlowInEasing), label = "scale")

    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    val glowAlpha by infiniteTransition.animateFloat(0.15f, 0.4f, infiniteRepeatable(tween(2000), RepeatMode.Reverse), label = "ga")

    val textColor = if (isDarkTheme) Color.White else BlueDark
    val subtitleColor = if (isDarkTheme) Color.White.copy(0.35f) else BlueDark.copy(0.4f)
    val cardBg = if (isDarkTheme) Color(0xFF162347).copy(0.8f) else Color.White

    val bgBrush = if (isDarkTheme) {
        Brush.verticalGradient(listOf(BlueDark, BlueMid, BlueDeep))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFF0F4FF), Color(0xFFE3ECFF), Color(0xFFD6E4FF)))
    }

    fun cargarPlatosYSugerencias() {
        cargando = true
        errorMsg = ""
        visible = false
        scope.launch {
            try {
                // 1. Cargar platos aceptados (visibles)
                val platosAceptados = withContext(Dispatchers.IO) {
                    SupabaseClient.client.from("platos")
                        .select() {
                            filter {
                                eq("visibilidad", true)
                                eq("aceptado", true)
                            }
                        }
                        .decodeList<Plato>()
                }

                // 2. Si es Admin, cargar sugerencias pendientes (aceptado = false)
                if (isAdmin) {
                    val pendientes = withContext(Dispatchers.IO) {
                        SupabaseClient.client.from("platos")
                            .select() {
                                filter {
                                    eq("aceptado", false)
                                }
                            }
                            .decodeList<Plato>()
                    }
                    sugerenciasPendientes = pendientes
                }

                withContext(Dispatchers.Main) {
                    if (platosAceptados.isNotEmpty()) {
                        val diaDelAño = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
                        platoDelDia = platosAceptados[diaDelAño % platosAceptados.size]
                        delay(100)
                        visible = true
                    } else {
                        platoDelDia = null
                    }
                    cargando = false
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    errorMsg = "Error al conectar con Supabase: ${e.message}"
                    cargando = false
                }
            }
        }
    }

    LaunchedEffect(Unit) { cargarPlatosYSugerencias() }

    fun enviarSugerencia() {
        if (nuevoTitulo.isEmpty() || nuevaReceta.isEmpty() || nuevoTiempo.isEmpty()) {
            Toast.makeText(context, "Por favor, completa todos los campos", Toast.LENGTH_SHORT).show()
            return
        }
        val cal = caloriasTexto.replace(",", ".").toDoubleOrNull() ?: 0.0

        scope.launch {
            try {
                val nuevaSugerencia = Plato(
                    idUsuario = idUsuario,
                    nombre = nuevoTitulo,
                    descripcion = nuevaReceta,
                    calorias = cal,
                    imagenUrl = fotoBase64, // Guardamos la foto en Base64
                    visibilidad = true,
                    tiempo = nuevoTiempo,
                    aceptado = false // Pendiente de aprobación
                )

                withContext(Dispatchers.IO) {
                    SupabaseClient.client.from("platos").insert(nuevaSugerencia)
                }

                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "🎉 Sugerencia enviada al administrador", Toast.LENGTH_LONG).show()
                    mostrarDialogoSugerencia = false
                    nuevoTitulo = ""
                    nuevaReceta = ""
                    nuevoTiempo = ""
                    caloriasTexto = ""
                    fotoBase64 = null
                    cargarPlatosYSugerencias()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Error al enviar: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun aprobarSugerencia(plato: Plato) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    SupabaseClient.client.from("platos").update({
                        set("aceptado", true)
                    }) {
                        filter { eq("id", plato.id) }
                    }
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Plato aprobado con éxito", Toast.LENGTH_SHORT).show()
                    cargarPlatosYSugerencias()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun rechazarSugerencia(plato: Plato) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    SupabaseClient.client.from("platos").delete {
                        filter { eq("id", plato.id) }
                    }
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Sugerencia eliminada", Toast.LENGTH_SHORT).show()
                    cargarPlatosYSugerencias()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(bgBrush)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {

            Row(Modifier.fillMaxWidth().alpha(alphaAnim), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← Volver", color = BlueAccent, fontWeight = FontWeight.Bold) }
                Column(Modifier.weight(1f)) {
                    Text("Nutrición", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = textColor)
                    Text("Recomendación diaria", fontSize = 12.sp, color = subtitleColor)
                }
                IconButton(onClick = { cargarPlatosYSugerencias() }) { Icon(Icons.Default.Refresh, null, tint = BlueAccent) }
            }

            Spacer(Modifier.height(15.dp))

            // Botón para mandar Sugerencia
            Button(
                onClick = { mostrarDialogoSugerencia = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BlueAccent)
            ) {
                Icon(Icons.Default.Add, null, tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Sugerir un Plato / Receta", color = Color.White, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(25.dp))

            if (cargando) {
                Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = BlueAccent)
                }
            } else if (errorMsg.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("⚠️", fontSize = 50.sp)
                    Text(errorMsg, color = textColor, textAlign = TextAlign.Center)
                    Button(onClick = { cargarPlatosYSugerencias() }, Modifier.padding(top = 16.dp)) { Text("Reintentar", color = Color.White) }
                }
            } else {
                platoDelDia?.let { plato ->
                    Box(Modifier.fillMaxWidth().alpha(alphaAnim).scale(scaleAnim), contentAlignment = Alignment.Center) {
                        if (!plato.imagenUrl.isNullOrEmpty()) {
                            val bitmap = decodeBase64ToBitmap(plato.imagenUrl)
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Foto plato",
                                    modifier = Modifier.size(130.dp).clip(CircleShape).shadow(16.dp, CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Text("🍽️", fontSize = 80.sp)
                            }
                        } else {
                            Text("🍽️", fontSize = 80.sp)
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth().alpha(alphaAnim).shadow(15.dp, RoundedCornerShape(22.dp)),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg)
                    ) {
                        Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(plato.nombre, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = textColor, textAlign = TextAlign.Center)
                            
                            Spacer(Modifier.height(14.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("🔥", fontSize = 16.sp)
                                    Spacer(Modifier.width(6.dp))
                                    Text("${plato.calorias ?: 0.0} kcal", color = BlueAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                                if (!plato.tiempo.isNullOrEmpty()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("⏱️", fontSize = 16.sp)
                                        Spacer(Modifier.width(6.dp))
                                        Text(plato.tiempo, color = textColor.copy(0.6f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            Spacer(Modifier.height(18.dp))
                            HorizontalDivider(color = textColor.copy(0.1f), thickness = 1.dp)
                            Spacer(Modifier.height(18.dp))

                            Text(plato.descripcion ?: "Sin descripción", color = textColor.copy(0.7f), textAlign = TextAlign.Center, fontSize = 16.sp, lineHeight = 24.sp)
                        }
                    }
                }

                // --- SECCIÓN DE ADMINISTRADOR: SUGERENCIAS PENDIENTES ---
                if (isAdmin && sugerenciasPendientes.isNotEmpty()) {
                    Spacer(Modifier.height(35.dp))
                    Text("SUGERENCIAS PENDIENTES", fontSize = 12.sp, fontWeight = FontWeight.Black, color = BlueAccent, letterSpacing = 2.sp)
                    Spacer(Modifier.height(12.dp))

                    sugerenciasPendientes.forEach { sug ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).shadow(4.dp, RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBg)
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (!sug.imagenUrl.isNullOrEmpty()) {
                                    val b = decodeBase64ToBitmap(sug.imagenUrl)
                                    if (b != null) {
                                        Image(bitmap = b.asImageBitmap(), null, Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                                    } else {
                                        Text("🍽️", fontSize = 32.sp)
                                    }
                                } else {
                                    Text("🍽️", fontSize = 32.sp)
                                }

                                Spacer(Modifier.width(12.dp))

                                Column(Modifier.weight(1f)) {
                                    Text(sug.nombre, fontWeight = FontWeight.Bold, color = textColor)
                                    Text("Tiempo: ${sug.tiempo ?: "N/D"}", fontSize = 12.sp, color = subtitleColor)
                                }

                                Row {
                                    IconButton(onClick = { aprobarSugerencia(sug) }) {
                                        Icon(Icons.Default.Check, "Aprobar", tint = Color(0xFF00E676))
                                    }
                                    IconButton(onClick = { rechazarSugerencia(sug) }) {
                                        Icon(Icons.Default.Close, "Rechazar", tint = Color(0xFFFF6B6B))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- DIÁLOGO PARA CREAR SUGERENCIA ---
    if (mostrarDialogoSugerencia) {
        val dColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = textColor, unfocusedTextColor = textColor,
            focusedBorderColor = BlueAccent, unfocusedBorderColor = textColor.copy(0.2f),
            focusedLabelColor = BlueAccent
        )

        AlertDialog(
            onDismissRequest = { mostrarDialogoSugerencia = false },
            containerColor = cardBg,
            title = { Text("Sugerir Receta", color = textColor, fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    // Selector de Imagen
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .background(textColor.copy(0.05f), RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { launcher.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        if (!fotoBase64.isNullOrEmpty()) {
                            val bitmap = decodeBase64ToBitmap(fotoBase64!!)
                            if (bitmap != null) {
                                Image(bitmap = bitmap.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            }
                        } else {
                            Text("🖼️ Seleccionar foto", color = BlueAccent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = nuevoTitulo, onValueChange = { nuevoTitulo = it }, label = { Text("Título de la Receta") }, modifier = Modifier.fillMaxWidth(), colors = dColors)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = nuevoTiempo, onValueChange = { nuevoTiempo = it }, label = { Text("Tiempo de realización (ej: 40 min)") }, modifier = Modifier.fillMaxWidth(), colors = dColors)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = caloriasTexto, onValueChange = { caloriasTexto = it }, label = { Text("Calorías aproximadas (kcal)") }, modifier = Modifier.fillMaxWidth(), colors = dColors)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = nuevaReceta, onValueChange = { nuevaReceta = it }, label = { Text("Ingredientes y Receta") }, modifier = Modifier.fillMaxWidth(), minLines = 3, colors = dColors)
                }
            },
            confirmButton = {
                Button(onClick = { enviarSugerencia() }, colors = ButtonDefaults.buttonColors(containerColor = BlueAccent)) {
                    Text("Enviar sugerencia", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoSugerencia = false }) {
                    Text("Cancelar", color = textColor.copy(0.6f))
                }
            }
        )
    }
}
