package org.myproject

import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.serialization.SerializationException

/** What the page shows about the running copy of the app. */
data class AppInfo(val version: String, val podName: String) {
    companion object {
        /**
         * APP_VERSION is set by `docker run -e`, and later by Helm from the image tag.
         * HOSTNAME is set automatically inside every container; in Kubernetes it is the pod name.
         */
        fun fromEnv(env: Map<String, String> = System.getenv()) = AppInfo(
            version = env["APP_VERSION"]?.takeIf { it.isNotBlank() } ?: "dev",
            podName = env["HOSTNAME"]?.takeIf { it.isNotBlank() } ?: "local",
        )
    }
}

/** Wires everything together. Tests call this with their own repository and AppInfo. */
fun Application.module(
    repo: NoteRepository = InMemoryNoteRepository(),
    info: AppInfo = AppInfo.fromEnv(),
) {
    install(ContentNegotiation) { json() }
    install(StatusPages) {
        // Broken or incomplete JSON from a client is their mistake (400), not a server crash (500).
        exception<BadRequestException> { call, cause ->
            call.respondText(cause.message ?: "Bad request", status = HttpStatusCode.BadRequest)
        }
        exception<SerializationException> { call, cause ->
            call.respondText(cause.message ?: "Bad request", status = HttpStatusCode.BadRequest)
        }
    }
    routing {
        // Kubernetes calls this to decide whether the pod is alive and ready for traffic.
        get("/health") {
            if (repo.isHealthy()) call.respondText("OK")
            else call.respondText("UNAVAILABLE", status = HttpStatusCode.ServiceUnavailable)
        }
        notesApi(repo)
        notesPage(repo, info)
    }
}
