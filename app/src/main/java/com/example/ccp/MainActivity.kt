package com.example.ccp

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ccp.ui.theme.CCPTheme
import kotlinx.coroutines.isActive

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CCPTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    BallSimulation(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun BallSimulation(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }

    val radiusPx = remember(density) { with(density) { 40.dp.toPx() } }

    // Ball state
    var posX by remember { mutableFloatStateOf(-1f) }
    var posY by remember { mutableFloatStateOf(-1f) }
    var velX by remember { mutableFloatStateOf(0f) }
    var velY by remember { mutableFloatStateOf(0f) }

    // Sensor data
    var accelX by remember { mutableFloatStateOf(0f) }
    var accelY by remember { mutableFloatStateOf(0f) }
    var gyroX by remember { mutableFloatStateOf(0f) }
    var gyroY by remember { mutableFloatStateOf(0f) }

    var screenSize by remember { mutableStateOf(IntSize.Zero) }

    // Sensor registration
    DisposableEffect(Unit) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                when (event?.sensor?.type) {
                    Sensor.TYPE_ACCELEROMETER -> {
                        accelX = -event.values[0]
                        accelY = event.values[1]
                    }
                    Sensor.TYPE_GYROSCOPE -> {
                        gyroX = event.values[0]
                        gyroY = event.values[1]
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        val accSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val gyroSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

        sensorManager.registerListener(listener, accSensor, SensorManager.SENSOR_DELAY_GAME)
        sensorManager.registerListener(listener, gyroSensor, SensorManager.SENSOR_DELAY_GAME)

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    // Physics loop
    LaunchedEffect(screenSize) {
        if (screenSize == IntSize.Zero) return@LaunchedEffect

        if (posX == -1f) {
            posX = screenSize.width / 2f
            posY = screenSize.height / 2f
        }

        while (isActive) {
            withFrameNanos {
                val forceX = (accelX * 0.5f) + (gyroY * 1.5f)
                val forceY = (accelY * 0.5f) + (gyroX * 1.5f)

                velX += forceX * 0.6f
                velY += forceY * 0.6f

                velX *= 0.97f
                velY *= 0.97f

                posX += velX
                posY += velY

                if (posX < radiusPx) {
                    posX = radiusPx
                    velX *= -0.5f
                } else if (posX > screenSize.width - radiusPx) {
                    posX = screenSize.width - radiusPx
                    velX *= -0.5f
                }

                if (posY < radiusPx) {
                    posY = radiusPx
                    velY *= -0.5f
                } else if (posY > screenSize.height - radiusPx) {
                    posY = screenSize.height - radiusPx
                    velY *= -0.5f
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .onSizeChanged { screenSize = it }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (posX != -1f) {
                drawCircle(
                    color = Color(0xFF6200EE),
                    radius = radiusPx,
                    center = Offset(posX, posY)
                )
            }
        }

        Text(
            text = "Inclina o gira el teléfono",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
        )
    }
}
