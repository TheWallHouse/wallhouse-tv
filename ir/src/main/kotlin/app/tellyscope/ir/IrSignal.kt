// SPDX-License-Identifier: GPL-3.0-only
package app.tellyscope.ir

/**
 * One press of a remote's button, as a phone's infrared emitter takes it: the carrier in hertz and the
 * times in microseconds the light is on, off, on and so on. [pattern] always starts with on.
 */
data class IrSignal(val carrierHz: Int, val pattern: List<Int>)

/**
 * Joins [levels], one per [unit] microseconds (true is light on), into an [IrSignal]'s pattern. Darkness
 * before the first light and after the last is left out: nothing can see it.
 */
internal fun pattern(levels: List<Boolean>, unit: Int): List<Int> {
    val lit = levels.dropWhile { !it }.dropLastWhile { !it }
    val times = mutableListOf<Int>()
    var previous: Boolean? = null
    for (level in lit) {
        if (level == previous) times[times.lastIndex] += unit else times += unit
        previous = level
    }
    return times
}
