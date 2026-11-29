package org.myproject

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route

/** JSON REST API: try it with curl. */
fun Route.notesApi(repo: NoteRepository) {
    route("/api/notes") {
        get { call.respond(repo.all()) }

        post {
            val input = call.receive<NoteInput>()
            if (input.title.isBlank()) return@post call.blankTitle()
            call.respond(HttpStatusCode.Created, repo.create(input))
        }

        get("/{id}") {
            val id = call.noteId() ?: return@get call.badId()
            val note = repo.get(id) ?: return@get call.respond(HttpStatusCode.NotFound)
            call.respond(note)
        }

        put("/{id}") {
            val id = call.noteId() ?: return@put call.badId()
            val input = call.receive<NoteInput>()
            if (input.title.isBlank()) return@put call.blankTitle()
            val note = repo.update(id, input) ?: return@put call.respond(HttpStatusCode.NotFound)
            call.respond(note)
        }

        delete("/{id}") {
            val id = call.noteId() ?: return@delete call.badId()
            if (repo.delete(id)) call.respond(HttpStatusCode.NoContent)
            else call.respond(HttpStatusCode.NotFound)
        }
    }
}

/** The {id} path segment as a number, or null if it isn't one. */
internal fun ApplicationCall.noteId(): Long? = parameters["id"]?.toLongOrNull()

private suspend fun ApplicationCall.badId() =
    respondText("id must be a number", status = HttpStatusCode.BadRequest)

private suspend fun ApplicationCall.blankTitle() =
    respondText("title must not be blank", status = HttpStatusCode.BadRequest)
