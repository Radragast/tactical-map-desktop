package com.example.tacticalmap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LevelSelectScreen(onLevelSelected: (Int) -> Unit, onExit: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFEDE6D3))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "ТАКТИЧЕСКАЯ КАРТА",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFF3A3A2A)
        )
        
        Spacer(Modifier.height(8.dp))
        
        Text(
            text = "Выберите уровень сложности",
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFF7A6A4A)
        )
        
        Spacer(Modifier.height(32.dp))
        
        LevelButton(
            text = "Уровень 1\nНовобранец",
            description = "1 наблюдатель, точные данные",
            onClick = { onLevelSelected(1) }
        )
        
        Spacer(Modifier.height(16.dp))
        
        LevelButton(
            text = "Уровень 2\nРядовой",
            description = "1 наблюдатель, шумные данные",
            onClick = { onLevelSelected(2) }
        )
        
        Spacer(Modifier.height(32.dp))
        
        Button(
            onClick = onExit,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF8A8A70),
                contentColor = Color.White
            )
        ) {
            Text("Выйти", fontSize = 14.sp)
        }
    }
}

@Composable
private fun LevelButton(text: String, description: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF2E7D32),
            contentColor = Color.White
        ),
        modifier = Modifier
            .fillMaxWidth(0.8f)
            .height(80.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(description, fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
        }
    }
}
