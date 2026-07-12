package com.local.tvweblauncher

object PointerMovement {
    fun horizontalStep(width: Int, minimum: Float): Float =
        maxOf(minimum, width * 0.04f)

    fun verticalStep(height: Int, minimum: Float): Float =
        maxOf(minimum, height * 0.07f)
}
