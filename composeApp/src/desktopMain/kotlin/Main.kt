import androidx.compose.runtime.*
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.DpSize

fun main() = application {
    val windowState = rememberWindowState(size = DpSize(500.dp, 900.dp))
    
    Window(
        onCloseRequest = ::exitApplication,
        title = "Tactical Map",
        state = windowState
    ) {
        App()
    }
}

@Composable
fun App() {
    var currentScreen by remember { mutableStateOf("menu") }
    var currentMission by remember { mutableStateOf<Mission?>(null) }
    
    when (currentScreen) {
        "menu" -> {
            LevelSelectScreen(
                onLevelSelected = { level ->
                    currentMission = MissionGenerator.generate(level)
                    currentScreen = "game"
                },
                onExit = { exitApplication() }
            )
        }
        "game" -> {
            currentMission?.let { mission ->
                TacticalMapScreen(
                    mission = mission,
                    onBack = { currentScreen = "menu" }
                )
            }
        }
    }
}
