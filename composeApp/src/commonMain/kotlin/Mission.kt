import androidx.compose.ui.geometry.Offset

data class Observer(
    val position: Offset,
    val azimuth: Float,
    val azimuthError: Float = 0f,
    val distance: Float,
    val distanceError: Float = 0f
)

data class Mission(
    val level: Int,
    val observers: List<Observer>,
    val trueTarget: Offset,
    val gunPosition: Offset
)
