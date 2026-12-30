package com.digitalcookie.dreamrv

/** Every sound in the game. Each is a file in assets/sound, made by audio/make_audio.py. */
enum class Sound {
    // Parts that open and close
    ROOF_OPEN, ROOF_CLOSE, DECK_DOWN, DECK_UP, DOOR_OPEN, DOOR_CLOSE, TRUNK_OPEN, TRUNK_CLOSE, AWNING_OUT, AWNING_IN,

    // What things are made of
    WOOD, SOFT, METAL, GLASS, PANEL, RUBBER, LEAF, PAPER, POT, SWITCH, CHIME,

    // Things with a voice of their own
    HORN, GUITAR, BELL, SQUEAK, FIRE, WATER, TV,

    // Handling
    LIFT, LAND, NO, TURN, AWAY, PAINT, TICK, PARK;

    val file get() = "sound/${name.lowercase()}.ogg"

    companion object {
        fun of(part: Part, opens: Boolean) = when (part) {
            Part.ROOF -> if (opens) ROOF_OPEN else ROOF_CLOSE
            Part.SIDE -> if (opens) DECK_DOWN else DECK_UP
            Part.DOOR, Part.CAB_NEAR, Part.CAB_FAR -> if (opens) DOOR_OPEN else DOOR_CLOSE
            Part.TRUNK -> if (opens) TRUNK_OPEN else TRUNK_CLOSE
            Part.AWNING -> if (opens) AWNING_OUT else AWNING_IN
        }
    }
}
