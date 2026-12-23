package com.rune.companion.quickball

data class QuickBallPoint(val x: Float, val y: Float)

data class QuickBallFraction(val x: Float, val y: Float)

data class QuickBallSize(val width: Float, val height: Float)

data class QuickBallInsets(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 0f,
    val bottom: Float = 0f,
)

data class QuickBallRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
}

data class QuickBallWindowLayout(
    val windowX: Float,
    val windowY: Float,
    val windowWidth: Float,
    val windowHeight: Float,
    val orbX: Float,
    val orbY: Float,
    val menuX: Float,
    val menuY: Float,
)

object QuickBallGeometry {
    fun safeArea(
        displayWidth: Float,
        displayHeight: Float,
        insets: QuickBallInsets,
        margin: Float,
    ): QuickBallRect {
        val left = insets.left + margin
        val top = insets.top + margin
        val right = (displayWidth - insets.right - margin).coerceAtLeast(left)
        val bottom = (displayHeight - insets.bottom - margin).coerceAtLeast(top)
        return QuickBallRect(left, top, right, bottom)
    }

    fun clampOrb(
        position: QuickBallPoint,
        orbSize: Float,
        safeArea: QuickBallRect,
    ): QuickBallPoint {
        val maxX = (safeArea.right - orbSize).coerceAtLeast(safeArea.left)
        val maxY = (safeArea.bottom - orbSize).coerceAtLeast(safeArea.top)
        return QuickBallPoint(
            x = position.x.coerceIn(safeArea.left, maxX),
            y = position.y.coerceIn(safeArea.top, maxY),
        )
    }

    fun toFraction(
        position: QuickBallPoint,
        orbSize: Float,
        safeArea: QuickBallRect,
    ): QuickBallFraction {
        val rangeX = safeArea.width - orbSize
        val rangeY = safeArea.height - orbSize
        val fractionX = if (rangeX > 0f) (position.x - safeArea.left) / rangeX else 0f
        val fractionY = if (rangeY > 0f) (position.y - safeArea.top) / rangeY else 0f
        return QuickBallFraction(
            x = fractionX.coerceIn(0f, 1f),
            y = fractionY.coerceIn(0f, 1f),
        )
    }

    fun fromFraction(
        fraction: QuickBallFraction,
        orbSize: Float,
        safeArea: QuickBallRect,
    ): QuickBallPoint {
        val rangeX = (safeArea.width - orbSize).coerceAtLeast(0f)
        val rangeY = (safeArea.height - orbSize).coerceAtLeast(0f)
        val position = QuickBallPoint(
            x = safeArea.left + fraction.x.coerceIn(0f, 1f) * rangeX,
            y = safeArea.top + fraction.y.coerceIn(0f, 1f) * rangeY,
        )
        return clampOrb(position, orbSize, safeArea)
    }

    fun placeMenu(
        orbPosition: QuickBallPoint,
        orbSize: Float,
        menuSize: QuickBallSize,
        gap: Float,
        safeArea: QuickBallRect,
    ): QuickBallPoint {
        val maxMenuX = (safeArea.right - menuSize.width).coerceAtLeast(safeArea.left)
        val maxMenuY = (safeArea.bottom - menuSize.height).coerceAtLeast(safeArea.top)

        val rightX = orbPosition.x + orbSize + gap
        if (rightX <= maxMenuX) {
            return QuickBallPoint(rightX, orbPosition.y.coerceIn(safeArea.top, maxMenuY))
        }

        val leftX = orbPosition.x - gap - menuSize.width
        if (leftX >= safeArea.left) {
            return QuickBallPoint(leftX, orbPosition.y.coerceIn(safeArea.top, maxMenuY))
        }

        val centeredX = (orbPosition.x + orbSize / 2f - menuSize.width / 2f)
            .coerceIn(safeArea.left, maxMenuX)

        val belowY = orbPosition.y + orbSize + gap
        if (belowY <= maxMenuY) {
            return QuickBallPoint(centeredX, belowY)
        }

        val aboveY = orbPosition.y - gap - menuSize.height
        if (aboveY >= safeArea.top) {
            return QuickBallPoint(centeredX, aboveY)
        }

        return QuickBallPoint(
            x = (orbPosition.x + orbSize + gap).coerceIn(safeArea.left, maxMenuX),
            y = orbPosition.y.coerceIn(safeArea.top, maxMenuY),
        )
    }

    fun windowLayout(
        orbPosition: QuickBallPoint,
        orbSize: Float,
        menuPosition: QuickBallPoint? = null,
        menuSize: QuickBallSize? = null,
    ): QuickBallWindowLayout {
        if (menuPosition == null || menuSize == null) {
            return QuickBallWindowLayout(
                windowX = orbPosition.x,
                windowY = orbPosition.y,
                windowWidth = orbSize,
                windowHeight = orbSize,
                orbX = 0f,
                orbY = 0f,
                menuX = 0f,
                menuY = 0f,
            )
        }

        val minX = minOf(orbPosition.x, menuPosition.x)
        val minY = minOf(orbPosition.y, menuPosition.y)
        val maxX = maxOf(orbPosition.x + orbSize, menuPosition.x + menuSize.width)
        val maxY = maxOf(orbPosition.y + orbSize, menuPosition.y + menuSize.height)

        return QuickBallWindowLayout(
            windowX = minX,
            windowY = minY,
            windowWidth = maxX - minX,
            windowHeight = maxY - minY,
            orbX = orbPosition.x - minX,
            orbY = orbPosition.y - minY,
            menuX = menuPosition.x - minX,
            menuY = menuPosition.y - minY,
        )
    }
}
