package org.myproject

import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.parameters
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NotesPageTest {
    @Test
    fun `page shows title, version and pod name`() = testApp {
        val body = client.get("/").bodyAsText()
        assertContains(body, PAGE_TITLE)
        assertContains(body, "test")   // version
        assertContains(body, "pod-x")  // pod name
    }

    @Test
    fun `page lists notes`() = testApp(InMemoryNoteRepository().apply { create(NoteInput("shopping", "milk")) }) {
        val body = client.get("/").bodyAsText()
        assertContains(body, "shopping")
        assertContains(body, "milk")
    }

    @Test
    fun `form post creates note and redirects 303 to root`() {
        val repo = InMemoryNoteRepository()
        testApp(repo) {
            val res = noRedirectClient().submitForm("/notes", parameters {
                append("title", "from form")
                append("text", "body")
            })
            assertEquals(HttpStatusCode.SeeOther, res.status)
            assertEquals("/", res.headers[HttpHeaders.Location])
            assertEquals(listOf(Note(1, "from form", "body")), repo.all())
        }
    }

    @Test
    fun `form post with blank title creates nothing`() {
        val repo = InMemoryNoteRepository()
        testApp(repo) {
            val res = noRedirectClient().submitForm("/notes", parameters { append("title", "  ") })
            assertEquals(HttpStatusCode.SeeOther, res.status)
            assertTrue(repo.all().isEmpty())
        }
    }

    @Test
    fun `update form changes the note`() {
        val repo = InMemoryNoteRepository().apply { create(NoteInput("old", "old")) }
        testApp(repo) {
            val res = noRedirectClient().submitForm("/notes/1/update", parameters {
                append("title", "new")
                append("text", "new text")
            })
            assertEquals(HttpStatusCode.SeeOther, res.status)
            assertEquals(Note(1, "new", "new text"), repo.get(1))
        }
    }

    @Test
    fun `delete form removes the note`() {
        val repo = InMemoryNoteRepository().apply { create(NoteInput("x")) }
        testApp(repo) {
            val res = noRedirectClient().submitForm("/notes/1/delete", parameters { })
            assertEquals(HttpStatusCode.SeeOther, res.status)
            assertTrue(repo.all().isEmpty())
        }
    }

    @Test
    fun `form posts with bad ids just redirect`() = testApp {
        val client = noRedirectClient()
        assertEquals(HttpStatusCode.SeeOther, client.submitForm("/notes/abc/delete", parameters { }).status)
        assertEquals(
            HttpStatusCode.SeeOther,
            client.submitForm("/notes/999/update", parameters { append("title", "x") }).status,
        )
    }

    @Test
    fun `note text is html-escaped`() = testApp(
        InMemoryNoteRepository().apply { create(NoteInput("<script>alert(1)</script>", "a & \"b\"")) }
    ) {
        val body = client.get("/").bodyAsText()
        assertContains(body, "&lt;script&gt;")
        assertFalse(body.contains("<script>alert"))
        assertFalse(body.contains("a & \"b\""))
    }
}
