package com.example.integradorapye

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.integradorapye.ui.theme.IntegradoraPyETheme
import kotlin.math.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            IntegradoraPyETheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    CalculadoraZ()
                }
            }
        }
    }
}

@Composable
fun CalculadoraZ() {
    var valorX by remember { mutableStateOf("") }
    var media by remember { mutableStateOf("") }
    var desviacion by remember { mutableStateOf("") }

    // Esta es la variable que controla qué pantalla se ve
    var mostrarResultado by remember { mutableStateOf(false) }

    var zFinal by remember { mutableDoubleStateOf(0.0) }
    var percentilFinal by remember { mutableDoubleStateOf(0.0) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Integradora: Puntuación Z",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        // --- PANTALLA 1: FORMULARIO ---
        if (!mostrarResultado) {
            OutlinedTextField(
                value = valorX, onValueChange = { valorX = it },
                label = { Text("Valor a evaluar (x)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            )
            OutlinedTextField(
                value = media, onValueChange = { media = it },
                label = { Text("Media (μ)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            )
            OutlinedTextField(
                value = desviacion, onValueChange = { desviacion = it },
                label = { Text("Desviación Estándar (σ)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
            )

            Button(
                onClick = {
                    val x = valorX.toDoubleOrNull()
                    val m = media.toDoubleOrNull()
                    val d = desviacion.toDoubleOrNull()
                    if (x != null && m != null && d != null && d != 0.0) {
                        zFinal = (x - m) / d
                        percentilFinal = calcularPercentilArea(zFinal)
                        mostrarResultado = true
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text("Calcular", fontSize = 18.sp)
            }
        }

        // --- PANTALLA 2: GRÁFICA Y RESULTADOS ---
        if (mostrarResultado) {
            Card(
                modifier = Modifier.fillMaxWidth().height(300.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                // Dibujamos la campana pasando el valor Z calculado
                GraficaCampana(zScore = zFinal)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(text = "Z = ${String.format("%.4f", zFinal)}", fontSize = 32.sp, fontWeight = FontWeight.Black)
            Text(
                text = "Este valor supera al ${String.format("%.2f", percentilFinal)}% de la población.",
                textAlign = TextAlign.Center,
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Botón de Reiniciar
            OutlinedButton(
                onClick = {
                    mostrarResultado = false
                    valorX = ""; media = ""; desviacion = "" // Limpiamos datos
                },
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text("Reiniciar", fontSize = 18.sp)
            }
        }
    }
}

@Composable
fun GraficaCampana(zScore: Double) {
    val colorCurva = MaterialTheme.colorScheme.primary
    val colorSombreado = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)

    Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        val width = size.width
        val height = size.height
        val centerY = height * 0.8f // Línea base de la gráfica

        val pathCurva = Path()
        val pathSombreado = Path()

        // CORRECCIÓN: Convertimos todo a Float explícitamente para que coerceIn no falle
        val zFloat = zScore.toFloat()
        val userX = (((zFloat + 3f) / 6f) * width).coerceIn(0f, width)

        pathSombreado.moveTo(0f, centerY)

        for (i in 0..width.toInt()) {
            val xCoord = i.toFloat()

            // Convertimos pixel a valor Z (-3 a 3)
            val z = (xCoord / width) * 6f - 3f

            // Hacemos el cálculo matemático pesado en Double y lo regresamos a Float
            val yDist = exp(-0.5 * z.toDouble() * z.toDouble()) / sqrt(2.0 * PI)
            val yCoord = centerY - (yDist.toFloat() * height * 1.5f)

            if (i == 0) pathCurva.moveTo(xCoord, yCoord) else pathCurva.lineTo(xCoord, yCoord)

            // Si el pixel actual es menor al del usuario, lo incluimos en el sombreado
            if (xCoord <= userX) {
                pathSombreado.lineTo(xCoord, yCoord)
            }
        }

        pathSombreado.lineTo(userX, centerY)
        pathSombreado.close()

        // Dibujar área sombreada
        drawPath(path = pathSombreado, color = colorSombreado, style = Fill)
        // Dibujar línea de la campana
        drawPath(path = pathCurva, color = colorCurva, style = Stroke(width = 4f))
        // Dibujar línea base
        drawLine(color = Color.Gray, start = Offset(0f, centerY), end = Offset(width, centerY), strokeWidth = 2f)
        // Dibujar línea indicadora del valor X
        drawLine(color = Color.Red, start = Offset(userX, centerY), end = Offset(userX, 0f), strokeWidth = 5f)
    }
}

// La función del percentil que ya teníamos
fun calcularPercentilArea(z: Double): Double {
    val p = 0.2316419; val b1 = 0.319381530; val b2 = -0.356563782
    val b3 = 1.781477937; val b4 = -1.821255978; val b5 = 1.330274429
    val t = 1.0 / (1.0 + p * abs(z))
    val campana = exp(-z * z / 2.0) / sqrt(2.0 * PI)
    var prob = 1.0 - campana * (b1 * t + b2 * t * t + b3 * t.pow(3) + b4 * t.pow(4) + b5 * t.pow(5))
    return (if (z < 0) 1.0 - prob else prob) * 100
}