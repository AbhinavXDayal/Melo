package `in`.melo.playback

/** Decoder fallback flag for devices whose hardware audio decoder fails mid-track. */
object AudioOutputPolicy {
    @Volatile var softwareDecodersOnly: Boolean = false
}
