package com.example.tacticalmap

import androidx.compose.ui.geometry.Offset
import kotlin.math.*
import kotlin.random.Random

object MissionGenerator {
    private const val GRID = 10
    
    fun generate(level: Int): Mission {
        return when (level) {
            1 -> generateLevel1()
            2 -> generateLevel2()
            else -> generateLevel1()
        }
    }
    
    private fun generateLevel1(): Mission {
        // Случайная позиция наблюдателя (не на краю)
        val obsX = Random.nextInt(2, GRID - 2).toFloat()
        val obsY = Random.nextInt(2, GRID - 2).toFloat()
        val obsPos = Offset(obsX, obsY)
        
        // Случайная позиция цели (не слишком близко к наблюдателю)
        var targetX: Float
        var targetY: Float
        var targetPos: Offset
        do {
            targetX = Random.nextInt(1, GRID - 1).toFloat()
            targetY = Random.nextInt(1, GRID - 1).toFloat()
            targetPos = Offset(targetX, targetY)
        } while ((targetPos - obsPos).getDistance() < 2f || (targetPos - obsPos).getDistance() > 5f)
        
        // Случайная позиция игрока (не слишком близко к наблюдателю)
        var gunX: Float
        var gunY: Float
        var gunPos: Offset
        do {
            gunX = Random.nextInt(1, GRID - 1).toFloat()
            gunY = Random.nextInt(1, GRID - 1).toFloat()
            gunPos = Offset(gunX, gunY)
        } while ((gunPos - obsPos).getDistance() < 2f)
        
        // Вычисляем азимут и дальность от наблюдателя к цели
        val d = targetPos - obsPos
        val azimuth = Math.toDegrees(atan2(d.x, -d.y).toDouble()).toFloat().let { 
            if (it < 0) it + 360f else it 
        }
        val distance = (targetPos - obsPos).getDistance() * 100f // в метрах
        
        val observer = Observer(
            position = obsPos,
            azimuth = azimuth,
            distance = distance
        )
        
        return Mission(
            level = 1,
            observers = listOf(observer),
            trueTarget = targetPos,
            gunPosition = gunPos
        )
    }
    
    private fun generateLevel2(): Mission {
        // Как уровень 1, но с шумом
        val obsX = Random.nextInt(2, GRID - 2).toFloat()
        val obsY = Random.nextInt(2, GRID - 2).toFloat()
        val obsPos = Offset(obsX, obsY)
        
        var targetX: Float
        var targetY: Float
        var targetPos: Offset
        do {
            targetX = Random.nextInt(1, GRID - 1).toFloat()
            targetY = Random.nextInt(1, GRID - 1).toFloat()
            targetPos = Offset(targetX, targetY)
        } while ((targetPos - obsPos).getDistance() < 2f || (targetPos - obsPos).getDistance() > 5f)
        
        var gunX: Float
        var gunY: Float
        var gunPos: Offset
        do {
            gunX = Random.nextInt(1, GRID - 1).toFloat()
            gunY = Random.nextInt(1, GRID - 1).toFloat()
            gunPos = Offset(gunX, gunY)
        } while ((gunPos - obsPos).getDistance() < 2f)
        
        val d = targetPos - obsPos
        val azimuth = Math.toDegrees(atan2(d.x, -d.y).toDouble()).toFloat().let { 
            if (it < 0) it + 360f else it 
        }
        val distance = (targetPos - obsPos).getDistance() * 100f
        
        // Шум: ±10° по азимуту, ±50м по дальности
        val observer = Observer(
            position = obsPos,
            azimuth = azimuth,
            azimuthError = 10f,
            distance = distance,
            distanceError = 50f
        )
        
        return Mission(
            level = 2,
            observers = listOf(observer),
            trueTarget = targetPos,
            gunPosition = gunPos
        )
    }
}
