package com.digitalcookie.pixelcats

/** What can be planted. [days] is how many watered days it takes to ripen. */
enum class Crop(val label: String, val cost: Int, val sells: Int, val days: Int) {
    RADISH("Radish", 0, 3, 1), // free, so the player can never get stuck with no coins
    CARROT("Carrot", 5, 12, 2),
    SUNFLOWER("Sunflower", 10, 28, 3),
}

/** A plant at a position in metres from the centre of the named marker. */
data class Plant(
    val marker: String,
    val crop: Crop,
    val x: Float,
    val y: Float,
    val z: Float,
    val grown: Int = 0, // days of growth before the last watering
    val wateredDay: Long = NEVER,
) {
    /** A watered plant grows one step when the day changes. A dry one just waits. */
    fun growth(today: Long): Int =
        minOf(crop.days, grown + if (wateredDay != NEVER && today > wateredDay) 1 else 0)

    fun isRipe(today: Long) = growth(today) == crop.days
    fun needsWater(today: Long) = !isRipe(today) && wateredDay != today

    /** Picture to show: 0 seed, 1 sprout, 2 leafy, 3 ripe. */
    fun stage(today: Long): Int = when {
        isRipe(today) -> 3
        growth(today) == 0 -> 0
        growth(today) * 2 <= crop.days -> 1
        else -> 2
    }

    companion object {
        const val NEVER = -1L
    }
}

/** The game rules. Saving and drawing happen elsewhere. */
class Garden(var coins: Int = 10, var skippedDays: Int = 0, val plants: MutableList<Plant> = mutableListOf()) {
    fun today(calendarDay: Long) = calendarDay + skippedDays

    /** Returns what to tell the player. */
    fun plant(marker: String, crop: Crop, x: Float, y: Float, z: Float): String {
        if (coins < crop.cost) return "A ${crop.label} seed costs ${crop.cost} coins. Radishes are free"
        coins -= crop.cost
        plants.add(Plant(marker, crop, x, y, z))
        return "${crop.label} planted. Tap it to water it"
    }

    /** Waters or harvests the plant at [index]. Returns what to tell the player. */
    fun tend(index: Int, today: Long): String {
        val plant = plants[index]
        if (plant.isRipe(today)) {
            plants.removeAt(index)
            coins += plant.crop.sells
            return "Harvested a ${plant.crop.label}! +${plant.crop.sells} coins"
        }
        val left = plant.crop.days - plant.growth(today)
        if (!plant.needsWater(today)) return "Already watered. $left more day(s) to go"
        plants[index] = plant.copy(grown = plant.growth(today), wateredDay = today)
        return "Watered! It grows tomorrow ($left day(s) to go)"
    }
}
