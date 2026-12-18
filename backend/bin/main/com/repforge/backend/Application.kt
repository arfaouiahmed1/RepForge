package com.repforge.backend

import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.serialization.Serializable

private const val DEFAULT_PORT = 8080
private const val MAX_PORT = 65535

fun main() {
    val port = System.getenv("PORT")?.let { value ->
        requireNotNull(value.toIntOrNull()?.takeIf { it in 1..MAX_PORT }) { "PORT must be 1-$MAX_PORT, got '$value'" }
    } ?: DEFAULT_PORT
    embeddedServer(Netty, port = port, host = "0.0.0.0", module = Application::module).start(wait = true)
}

fun Application.module(version: String = buildVersion()) {
    install(ContentNegotiation) { json() }
    routing {
        get("/health") { call.respond(Health(status = "ok", version = version)) }
    }
}

@Serializable
data class Health(val status: String, val version: String)

/** Version stamped into the jar manifest by the build; "dev" when running from classes. */
private fun buildVersion(): String = Health::class.java.`package`?.implementationVersion ?: "dev"
