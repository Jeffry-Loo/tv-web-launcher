package com.local.tvweblauncher

data class RemotePointerState(
    val isActive: Boolean,
    val x: Float,
    val y: Float,
) {
    fun activate(width: Int, height: Int): RemotePointerState =
        copy(isActive = true, x = width / 2f, y = height / 2f)

    fun moveBy(deltaX: Float, deltaY: Float, width: Int, height: Int): RemotePointerState =
        if (!isActive) {
            this
        } else {
            copy(
                x = (x + deltaX).coerceIn(0f, width.toFloat()),
                y = (y + deltaY).coerceIn(0f, height.toFloat()),
            )
        }

    fun deactivate(): RemotePointerState = copy(isActive = false)

    companion object {
        fun inactive(): RemotePointerState = RemotePointerState(false, 0f, 0f)

        fun activeAt(x: Float, y: Float): RemotePointerState = RemotePointerState(true, x, y)
    }
}
