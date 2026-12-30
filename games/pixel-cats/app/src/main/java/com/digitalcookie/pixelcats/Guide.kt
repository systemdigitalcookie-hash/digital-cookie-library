package com.digitalcookie.pixelcats

/** How close the app is to finding the marker. */
enum class Stage { SEARCHING, SEEN, FOUND, CAPTURE }

/**
 * What to tell the player. [moved] is how far the phone has moved sideways while searching,
 * from 0 to 100. It measures movement only, not how close the marker is to being recognised.
 */
data class Guide(val text: String, val stage: Stage, val moved: Int = 0)
