package com.bloomit.android.data.model

/** Tree stages, health, species and decors */

enum class TreeStage(val minGrowthDays: Int) {
    SEED(0),
    SPROUT(1),
    SAPLING(3),
    YOUNG_TREE(7),
    TREE(14),
    BLOOMING(30),
    ;

    val next: TreeStage? get() = entries.getOrNull(ordinal + 1)

    companion object {
        fun forGrowth(days: Int): TreeStage = entries.last { days >= it.minGrowthDays }
    }
}

// Wilted when a day was missed, healthy again as soon as today is validated
enum class TreeHealth { HEALTHY, WILTED }

// Only the oak is free
enum class TreeSpecies { OAK, CHERRY, MAPLE, JACARANDA }

// Only the meadow is free, the others are Premium landscapes
enum class TreeDecor { MEADOW, MOUNTAIN, SEASIDE, FOREST, WINTER }

// Sky of the tree scene, picked from the local hour
enum class DayPeriod {
    MORNING,
    NOON,
    EVENING,
    NIGHT,
    ;

    companion object {
        fun ofHour(hour: Int): DayPeriod = when (hour) {
            in 6..10 -> MORNING
            in 11..16 -> NOON
            in 17..20 -> EVENING
            else -> NIGHT
        }
    }
}
