package org.myproject

import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class NotesApiTest {
    private fun HttpStatusCode.check(expected: HttpStatusCode) = assertEquals(expected, this)

    @Test
    fun `POST then GET returns the note`() = testApp {
        val created = client.post("/api/notes") {
            contentType(ContentType.Application.Json)
            setBody("""{"title":"hello","text":"world"}""")
        }
        created.status.check(HttpStatusCode.Created)
        val note = Json.decodeFromString<Note>(created.bodyAsText())
        assertEquals(Note(1, "hello", "world"), note)

        val fetched = client.get("/api/notes/1")
        fetched.status.check(HttpStatusCode.OK)
        assertEquals(note, Json.decodeFromString<Note>(fetched.bodyAsText()))
    }

    @Test
    fun `GET list returns all notes`() = testApp(InMemoryNoteRepository().apply {
        create(NoteInput("a")); create(NoteInput("b"))
    }) {
        val notes = Json.decodeFromString<List<Note>>(client.get("/api/notes").bodyAsText())
        assertEquals(listOf("a", "b"), notes.map { it.title })
    }

    @Test
    fun `text is optional on create`() = testApp {
        val res = client.post("/api/notes") {
            contentType(ContentType.Application.Json)
            setBody("""{"title":"only title"}""")
        }
        res.status.check(HttpStatusCode.Created)
        assertEquals("", Json.decodeFromString<Note>(res.bodyAsText()).text)
    }

    @Test
    fun `blank title returns 400`() = testApp {
        for (body in listOf("""{"title":""}""", """{"title":"   "}""")) {
            client.post("/api/notes") {
                contentType(ContentType.Application.Json)
                setBody(body)
            }.status.check(HttpStatusCode.BadRequest)
        }
        client.put("/api/notes/1") {
            contentType(ContentType.Application.Json)
            setBody("""{"title":""}""")
        }.status.check(HttpStatusCode.BadRequest)
    }

    @Test
    fun `missing title returns 400`() = testApp {
        client.post("/api/notes") {
            contentType(ContentType.Application.Json)
            setBody("""{"text":"no title"}""")
        }.status.check(HttpStatusCode.BadRequest)
    }

    @Test
    fun `malformed json returns 400`() = testApp {
        client.post("/api/notes") {
            contentType(ContentType.Application.Json)
            setBody("""{"title":""")
        }.status.check(HttpStatusCode.BadRequest)
    }

    @Test
    fun `non-numeric id returns 400`() = testApp {
        client.get("/api/notes/abc").status.check(HttpStatusCode.BadRequest)
        client.put("/api/notes/abc") {
            contentType(ContentType.Application.Json)
            setBody("""{"title":"x"}""")
        }.status.check(HttpStatusCode.BadRequest)
        client.delete("/api/notes/abc").status.check(HttpStatusCode.BadRequest)
    }

    @Test
    fun `unknown id returns 404`() = testApp {
        client.get("/api/notes/999").status.check(HttpStatusCode.NotFound)
        client.put("/api/notes/999") {
            contentType(ContentType.Application.Json)
            setBody("""{"title":"x"}""")
        }.status.check(HttpStatusCode.NotFound)
        client.delete("/api/notes/999").status.check(HttpStatusCode.NotFound)
    }

    @Test
    fun `PUT updates the note`() = testApp(InMemoryNoteRepository().apply { create(NoteInput("old")) }) {
        val res = client.put("/api/notes/1") {
            contentType(ContentType.Application.Json)
            setBody("""{"title":"new","text":"t"}""")
        }
        res.status.check(HttpStatusCode.OK)
        assertEquals(Note(1, "new", "t"), Json.decodeFromString<Note>(res.bodyAsText()))
    }

    @Test
    fun `DELETE returns 204 then 404`() = testApp(InMemoryNoteRepository().apply { create(NoteInput("x")) }) {
        client.delete("/api/notes/1").status.check(HttpStatusCode.NoContent)
        client.delete("/api/notes/1").status.check(HttpStatusCode.NotFound)
    }
}
