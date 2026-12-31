package dev.slne.surf.newyear.paper.midnight

import com.github.shynixn.mccoroutine.folia.launch
import dev.slne.surf.newyear.paper.plugin
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import java.time.Instant

/** Starts the [Celebration] at every turn of the year. */
class MidnightTicker {

    private var job: Job? = null

    fun start() {
        job = plugin.launch {
            val countdown = NewYearCountdown(Instant.now())
            while (true) {
                countdown.poll(Instant.now())?.let(Celebration::start)
                delay(countdown.waitMillis(Instant.now()))
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }
}
