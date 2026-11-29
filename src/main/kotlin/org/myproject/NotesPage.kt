package org.myproject

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.html.respondHtml
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import kotlinx.html.FormMethod
import kotlinx.html.HTML
import kotlinx.html.b
import kotlinx.html.body
import kotlinx.html.div
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.head
import kotlinx.html.meta
import kotlinx.html.p
import kotlinx.html.style
import kotlinx.html.submitInput
import kotlinx.html.textArea
import kotlinx.html.textInput
import kotlinx.html.title
import kotlinx.html.unsafe

/** Change this in Phase A4 to see a new version roll out. */
const val PAGE_TITLE = "CI/CD Workshop Notes v3 (Jib)"

/** The HTML page with plain forms. Every form POST redirects back to the page. */
fun Route.notesPage(repo: NoteRepository, info: AppInfo) {
    get("/") { call.respondHtml { notesPage(repo.all(), info) } }

    post("/notes") {
        val form = call.receiveParameters()
        val title = form["title"].orEmpty()
        if (title.isNotBlank()) repo.create(NoteInput(title, form["text"].orEmpty()))
        call.redirectHome()
    }

    post("/notes/{id}/update") {
        val form = call.receiveParameters()
        val id = call.noteId()
        val title = form["title"].orEmpty()
        if (id != null && title.isNotBlank()) repo.update(id, NoteInput(title, form["text"].orEmpty()))
        call.redirectHome()
    }

    post("/notes/{id}/delete") {
        call.noteId()?.let { repo.delete(it) }
        call.redirectHome()
    }
}

/**
 * 303 See Other = "now GET /". This is the Post/Redirect/Get pattern: refreshing
 * the page afterwards re-loads the list instead of re-submitting the form.
 */
private suspend fun ApplicationCall.redirectHome() {
    response.header(HttpHeaders.Location, "/")
    respond(HttpStatusCode.SeeOther)
}

// kotlinx.html escapes every `+text` and attribute value, so note content can't inject HTML.
private fun HTML.notesPage(notes: List<Note>, info: AppInfo) {
    head {
        meta(charset = "utf-8")
        title(PAGE_TITLE)
        style { unsafe { raw(CSS) } }
    }
    body {
        h1 { +PAGE_TITLE }
        p("meta") {
            +"version "; b { +info.version }
            +" · served by pod "; b { +info.podName }
        }

        h2 { +"New note" }
        form(action = "/notes", method = FormMethod.post, classes = "note") {
            textInput(name = "title") { placeholder = "Title"; required = true }
            textArea { name = "text"; placeholder = "Text" }
            submitInput { value = "Add" }
        }

        h2 { +"Notes (${notes.size})" }
        if (notes.isEmpty()) p { +"No notes yet." }
        for (note in notes) {
            div("note") {
                form(action = "/notes/${note.id}/update", method = FormMethod.post) {
                    textInput(name = "title") { value = note.title; required = true }
                    textArea { name = "text"; +note.text }
                    submitInput { value = "Save" }
                }
                form(action = "/notes/${note.id}/delete", method = FormMethod.post) {
                    submitInput(classes = "delete") { value = "Delete" }
                }
            }
        }
    }
}

private const val CSS = """
body { font-family: system-ui, sans-serif; max-width: 40rem; margin: 2rem auto; padding: 0 1rem; color: #222; }
.meta { color: #666; }
.note { border: 1px solid #ddd; border-radius: 6px; padding: .75rem; margin: .75rem 0; }
.note form { display: flex; flex-direction: column; gap: .4rem; margin: 0 0 .4rem; }
input[type=text], textarea { font: inherit; padding: .35rem; }
textarea { min-height: 3rem; }
input[type=submit] { align-self: flex-start; padding: .3rem .9rem; cursor: pointer; }
.delete { color: #b00020; }
"""
