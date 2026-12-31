package dev.slne.surf.newyear.core.client.rpc

import dev.slne.surf.newyear.core.client.rabbit.rabbitApi
import dev.slne.surf.newyear.core.rpc.ClaimRpcService

/**
 * Proxy to the microservice. Created on first use, so only after `RabbitService.connect`. Wrap calls in
 * [rpcCall] to handle an unreachable microservice.
 */
val claimRpc by lazy { rabbitApi.createRpcService<ClaimRpcService>() }
