package org.myproject

import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty

fun main() {
    // host = "0.0.0.0" listens on every network interface. The default-looking
    // "127.0.0.1" would only accept connections from inside the same container,
    // so `docker run -p` and Kubernetes could never reach the app.
    embeddedServer(Netty, port = 8080, host = "0.0.0.0") { module() }
        .start(wait = true)
}
