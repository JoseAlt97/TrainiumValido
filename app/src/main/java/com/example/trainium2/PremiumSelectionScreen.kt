package com.example.trainium2

import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.trainium2.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun PremiumSelectionScreen(idUsuario: Int, onBack: () -> Unit, onSuccess: () -> Unit) {
    var planSeleccionado by remember { mutableStateOf("") }
    var metodoSeleccionado by remember { mutableStateOf("") }

    // Estados para el formulario de tarjeta
    var numeroTarjeta by remember { mutableStateOf("") }
    var fechaVencimiento by remember { mutableStateOf("") }
    var cvv by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Animaciones
    var visible by remember { mutableStateOf(false) }
    val alphaAnim by animateFloatAsState(if (visible) 1f else 0f, tween(600), label = "alpha")
    val scaleAnim by animateFloatAsState(if (visible) 1f else 0.8f, tween(600), label = "scale")

    LaunchedEffect(Unit) {
        delay(100)
        visible = true
    }

    val planes = listOf(
        Triple("Mensual", 9.99, 1),
        Triple("Semestral", 49.99, 6),
        Triple("Anual", 89.99, 12)
    )

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(BlueDark, BlueMid, BlueDeep)))) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {

            // ── Header ──
            Row(Modifier.fillMaxWidth().alpha(alphaAnim), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← Volver", color = BlueAccent, fontWeight = FontWeight.Bold) }
                Column(Modifier.weight(1f)) {
                    Text("Hazte Premium", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Entrena sin límites", fontSize = 12.sp, color = Color.White.copy(0.35f))
                }
            }

            Spacer(Modifier.height(30.dp))

            // ── Selección de Planes ──
            planes.forEach { (nombre, precio, meses) ->
                val isSelected = planSeleccionado == nombre
                Card(
                    onClick = { planSeleccionado = nombre },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).alpha(alphaAnim).scale(scaleAnim),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) BlueAccent else Color.White.copy(0.1f)),
                    colors = CardDefaults.cardColors(containerColor = if (isSelected) BlueAccent.copy(0.1f) else Color(0xFF162347))
                ) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(nombre, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 18.sp)
                            Text("$meses ${if (meses == 1) "mes" else "meses"}", color = Color.White.copy(0.5f))
                        }
                        Text("${precio}€", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = BlueAccent)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // ── Métodos de Pago ──
            Text("MÉTODO DE PAGO", fontSize = 11.sp, color = Color.White.copy(0.3f), fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Tarjeta de crédito", "PayPal").forEach { metodo ->
                    val isSelected = metodoSeleccionado == metodo
                    Button(
                        onClick = { metodoSeleccionado = metodo },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (isSelected) BlueAccent else Color(0xFF162347))
                    ) { Text(metodo, fontSize = 12.sp) }
                }
            }

            // ── Formulario Tarjeta ──
            if (metodoSeleccionado == "Tarjeta de crédito") {
                Column(Modifier.alpha(alphaAnim), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val dColors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = BlueAccent)

                    OutlinedTextField(
                        value = numeroTarjeta,
                        onValueChange = { if (it.length <= 16) numeroTarjeta = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Número de tarjeta (16 dígitos)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = dColors
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = fechaVencimiento,
                            onValueChange = { input ->
                                val clean = input.replace("/", "").filter { it.isDigit() }
                                if (clean.length <= 4) {
                                    fechaVencimiento = if (clean.length >= 3) {
                                        "${clean.substring(0, 2)}/${clean.substring(2)}"
                                    } else {
                                        clean
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            label = { Text("MM/AA") },
                            placeholder = { Text("MM/AA") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = dColors
                        )
                        OutlinedTextField(
                            value = cvv,
                            onValueChange = { if (it.length <= 3) cvv = it },
                            modifier = Modifier.weight(0.6f),
                            label = { Text("CVV") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = dColors
                        )
                    }
                }
            }

            Spacer(Modifier.height(30.dp))

            // ── Botón Pagar ──
            Button(
                onClick = {
                    if (planSeleccionado.isEmpty() || metodoSeleccionado.isEmpty()) {
                        Toast.makeText(context, "Completa la selección", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    if (metodoSeleccionado == "Tarjeta de crédito") {
                        if (numeroTarjeta.length < 16 || cvv.length < 3 || !fechaVencimiento.contains("/")) {
                            Toast.makeText(context, "Datos de tarjeta incompletos", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        try {
                            val partes = fechaVencimiento.split("/")
                            val mes = partes[0].toInt()
                            val anio = partes[1].toInt() + 2000
                            val calHoy = Calendar.getInstance()
                            if (mes !in 1..12 || anio < calHoy.get(Calendar.YEAR) ||
                                (anio == calHoy.get(Calendar.YEAR) && mes < calHoy.get(Calendar.MONTH) + 1)) {
                                Toast.makeText(context, "Tarjeta caducada", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                        } catch (e: Exception) {
                            Toast.makeText(context, "Fecha inválida", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                    }

                    scope.launch(Dispatchers.IO) {
                        val conn = DatabaseAdmin.connection()
                        if (conn != null) {
                            try {
                                conn.autoCommit = false // Iniciamos transacción manual
                                val plan = planes.first { it.first == planSeleccionado }
                                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                                val hoy = sdf.format(Date())
                                val cal = Calendar.getInstance().apply { add(Calendar.MONTH, plan.third) }
                                val fin = sdf.format(cal.time)

                                // 1. Actualizar Usuario (idUsuario correcto)
                                val psUser = conn.prepareStatement("UPDATE usuario SET PREMIUM = 1, FECHA_INI_PREM = ?, FECHA_FIN_PREM = ? WHERE ID = ?")
                                psUser.setString(1, hoy)
                                psUser.setString(2, fin)
                                psUser.setInt(3, idUsuario)
                                psUser.executeUpdate()

                                // 2. Insertar Pago (idUsuario correcto)
                                val psPago = conn.prepareStatement("INSERT INTO pagos (id_usuario, monto, fecha_pago, tipo, metodo_pago) VALUES (?, ?, ?, ?, ?)")
                                psPago.setInt(1, idUsuario) // <--- ID del usuario logueado
                                psPago.setDouble(2, plan.second)
                                psPago.setString(3, hoy)
                                psPago.setString(4, plan.first)
                                psPago.setString(5, metodoSeleccionado)
                                psPago.executeUpdate()

                                conn.commit() // Guardamos cambios
                                conn.close()

                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "¡Ya eres Premium!", Toast.LENGTH_LONG).show()
                                    onSuccess()
                                }
                            } catch (e: Exception) {
                                conn.rollback() // Revertimos en caso de error
                                withContext(Dispatchers.Main) { Toast.makeText(context, "Error en el proceso", Toast.LENGTH_SHORT).show() }
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp).alpha(alphaAnim),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues()
            ) {
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(BlueAccent, BlueElectric)), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                    Text("CONFIRMAR PAGO", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}