package dev.slne.surf.newyear.core.client.rpc

import dev.slne.surf.api.core.util.logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Result of an RPC call that may fail because the microservice is unreachable. */
sealed interface RpcOutcome<out T> {

    /** The microservice answered with [value]. */
    data class Ok<T>(val value: T) : RpcOutcome<T>

    /** The call failed, e.g. timeout or broken connection; [cause] is already logged. */
    data class Unavailable(val cause: Throwable) : RpcOutcome<Nothing>
}

private val log = logger()

/** Much shorter than the 60 seconds of surf-rabbitmq, because players wait for the answer. */
private val RPC_TIMEOUT = 5.seconds

/**
 * Runs an RPC call and never throws for a failed call: every failure becomes
 * [RpcOutcome.Unavailable] and is logged, also when there is no answer within [timeout]. If the
 * calling coroutine was cancelled, the [CancellationException] is rethrown; one that only came from the
 * microservice is a failed call.
 */
suspend fun <T> rpcCall(timeout: Duration = RPC_TIMEOUT, block: suspend () -> T): RpcOutcome<T> = try {
    // Caught inside: withTimeout would replace an exception that passes through it by a copy.
    RpcOutcome.Ok(withTimeout(timeout) { runCatching { block() } }.getOrThrow())
} catch (e: VirtualMachineError) {
    throw e
} catch (e: Throwable) {
    // Not only Exception: surf-rabbitmq reports errors it cannot rebuild as a plain Throwable.
    if (e is CancellationException) currentCoroutineContext().ensureActive()
    log.atWarning()
        .withCause(e)
        .log("New year microservice call failed")
    RpcOutcome.Unavailable(e)
}
