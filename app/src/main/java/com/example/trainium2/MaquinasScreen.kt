package com.example.trainium2

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.trainium2.models.Maquina
import com.example.trainium2.models.Reserva
import com.example.trainium2.ui.theme.*
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MaquinasScreen(isAdmin: Boolean, idUsuario: Int, isDarkTheme: Boolean, onBack: () -> Unit) {
    var listaMaquinas by remember { mutableStateOf(listOf<Maquina>()) }
    var cargando by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var mostrarDialogoAdd by remember { mutableStateOf(false) }
    var nuevoNombre by remember { mutableStateOf("") }
    var nuevoTipo by remember { mutableStateOf("") }
    var nuevaDesc by remember { mutableStateOf("") }
    var maquinaParaReservar by remember { mutableStateOf<Maquina?>(null) }
    val calendar = Calendar.getInstance()

    val textColor = if (isDarkTheme) Color.White else BlueDark
    val subtitleColor = if (isDarkTheme) Color.White.copy(0.35f) else BlueDark.copy(0.4f)
    val cardBg = if (isDarkTheme) Color(0xFF162347).copy(0.9f) else Color.White
    
    val bgBrush = if (isDarkTheme) {
        Brush.verticalGradient(listOf(BlueDark, BlueMid, BlueDeep))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFF0F4FF), Color(0xFFE3ECFF), Color(0xFFD6E4FF)))
    }

    fun cargarDatos() {
        cargando = true
        scope.launch {
            try {
                val maquinas = withContext(Dispatchers.IO) {
                    SupabaseClient.client.from("maquinas")
                        .select()
                        .decodeList<Maquina>()
                }
                withContext(Dispatchers.Main) {
                    listaMaquinas = maquinas
                    cargando = false
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Error al cargar máquinas: ${e.message}", Toast.LENGTH_SHORT).show()
                    cargando = false
                }
            }
        }
    }

    fun alternarEstadoOperativo(maquina: Maquina) {
        scope.launch {
            try {
                val nuevaOp = !maquina.operativa
                withContext(Dispatchers.IO) {
                    SupabaseClient.client.from("maquinas")
                        .update({
                            set("operativa", nuevaOp)
                        }) {
                            filter {
                                eq("id", maquina.id)
                            }
                        }
                }
                withContext(Dispatchers.Main) {
                    cargarDatos()
                    Toast.makeText(context, "Estado actualizado", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun eliminarMaquina(id: Int) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    SupabaseClient.client.from("maquinas")
                        .delete {
                            filter {
                                eq("id", id)
                            }
                        }
                }
                withContext(Dispatchers.Main) {
                    cargarDatos()
                    Toast.makeText(context, "Máquina eliminada", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Error al eliminar: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(Unit) { cargarDatos() }

    fun ejecutarReserva(maquina: Maquina, fecha: String, horaInicio: String) {
        scope.launch {
            try {
                val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
                val calFin = Calendar.getInstance().apply { 
                    time = sdf.parse(horaInicio)!!
                    add(Calendar.HOUR, 1) 
                }
                val horaFin = sdf.format(calFin.time)
                
                val nuevaReserva = Reserva(
                    idUsuario = idUsuario,
                    idMaquina = maquina.id,
                    fecha = fecha,
                    horaInicio = horaInicio,
                    horaFin = horaFin,
                    estado = true
                )

                withContext(Dispatchers.IO) {
                    SupabaseClient.client.from("reservas").insert(nuevaReserva)
                }
                
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Reserva confirmada", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Error al reservar: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val datePickerDialog = DatePickerDialog(context, { _, y, m, d ->
        val fechaSel = String.format("%d-%02d-%02d", y, m + 1, d)
        TimePickerDialog(context, { _, h, min ->
            if (h in 7..20) maquinaParaReservar?.let { ejecutarReserva(it, fechaSel, String.format("%02d:%02d", h, min)) }
            else Toast.makeText(context, "Horario permitido: 07:00 a 21:00", Toast.LENGTH_LONG).show()
        }, 12, 0, true).show()
    }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).apply {
        datePicker.minDate = System.currentTimeMillis()
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (isAdmin) {
                FloatingActionButton(onClick = { mostrarDialogoAdd = true }, containerColor = BlueAccent, contentColor = Color.White) {
                    Icon(Icons.Default.Add, "Añadir")
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().background(bgBrush)) {
            Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onBack) { Text("← Volver", color = BlueAccent, fontWeight = FontWeight.Bold) }
                    Column(Modifier.weight(1f)) {
                        Text("Equipamiento", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = textColor)
                        Text("Gestiona tus entrenamientos", fontSize = 12.sp, color = subtitleColor)
                    }
                }
                Spacer(Modifier.height(12.dp))

                if (cargando) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = BlueAccent) }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        itemsIndexed(listaMaquinas) { index, maquina ->
                            var itemVisible by remember { mutableStateOf(false) }
                            LaunchedEffect(Unit) { delay(index * 50L); itemVisible = true }
                            val itemAlpha by animateFloatAsState(if (itemVisible) 1f else 0f, tween(400))

                            Card(
                                Modifier.fillMaxWidth().alpha(itemAlpha).shadow(6.dp, RoundedCornerShape(16.dp)),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = cardBg)
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        var resId = context.resources.getIdentifier("maquina${maquina.id}", "drawable", context.packageName)
                                        if (resId == 0) resId = context.resources.getIdentifier("blanco", "drawable", context.packageName)

                                        Image(painterResource(resId), null, Modifier.size(80.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(maquina.nombre, fontWeight = FontWeight.Bold, color = textColor)
                                            if (!maquina.operativa) Text("FUERA DE SERVICIO", color = Color(0xFFFF6B6B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            else maquina.tipo?.let { Text(it, fontSize = 12.sp, color = subtitleColor) }
                                        }

                                        if (isAdmin) {
                                            IconButton(onClick = { alternarEstadoOperativo(maquina) }) {
                                                Icon(if (maquina.operativa) Icons.Default.Build else Icons.Default.CheckCircle, null, tint = if (maquina.operativa) subtitleColor else BlueAccent)
                                            }
                                            IconButton(onClick = { eliminarMaquina(maquina.id) }) {
                                                Icon(Icons.Default.Delete, null, tint = Color(0xFFFF6B6B))
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    maquina.descripcion?.let { Text(it, fontSize = 13.sp, color = textColor.copy(0.6f)) }
                                    Spacer(Modifier.height(10.dp))

                                    Button(
                                        onClick = { maquinaParaReservar = maquina; datePickerDialog.show() },
                                        enabled = maquina.operativa,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, disabledContainerColor = textColor.copy(0.05f)),
                                        contentPadding = PaddingValues()
                                    ) {
                                        Box(Modifier.fillMaxWidth().height(42.dp).background(
                                            if (maquina.operativa) Brush.horizontalGradient(listOf(BlueAccent, BlueElectric)) else Brush.horizontalGradient(listOf(textColor.copy(0.1f), textColor.copy(0.1f))),
                                            RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                                            Text(if (maquina.operativa) "Reservar" else "Mantenimiento", fontWeight = FontWeight.SemiBold, color = Color.White)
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

    if (mostrarDialogoAdd) {
        val dColors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BlueAccent, unfocusedBorderColor = textColor.copy(0.2f), focusedTextColor = textColor, unfocusedTextColor = textColor, focusedLabelColor = BlueAccent)
        AlertDialog(
            onDismissRequest = { mostrarDialogoAdd = false },
            containerColor = cardBg,
            title = { Text("Nueva Máquina", color = textColor, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(value = nuevoNombre, onValueChange = { nuevoNombre = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Nombre") }, colors = dColors)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = nuevoTipo, onValueChange = { nuevoTipo = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Tipo") }, colors = dColors)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = nuevaDesc, onValueChange = { nuevaDesc = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Descripción") }, colors = dColors)
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        try {
                            val nuevaM = Maquina(id = 0, nombre = nuevoNombre, tipo = nuevoTipo, descripcion = nuevaDesc, operativa = true, estado = 1)
                            withContext(Dispatchers.IO) {
                                SupabaseClient.client.from("maquinas").insert(nuevaM)
                            }
                            withContext(Dispatchers.Main) { 
                                mostrarDialogoAdd = false; nuevoNombre = ""; nuevoTipo = ""; nuevaDesc = ""; cargarDatos() 
                            }
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                Toast.makeText(context, "Error al añadir: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = BlueAccent)) { Text("Añadir", color = Color.White) }
            }
        )
    }
}
