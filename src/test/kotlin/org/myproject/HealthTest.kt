package org.myproject

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals

class HealthTest {
    @Test
    fun `health returns 200 OK`() = testApp {
        val res = client.get("/health")
        assertEquals(HttpStatusCode.OK, res.status)
        assertEquals("OK", res.bodyAsText())
    }

    @Test
    fun `health returns 503 when repo unhealthy`() {
        val unhealthy = object : NoteRepository by InMemoryNoteRepository() {
            override fun isHealthy() = false
        }
        testApp(unhealthy) {
            assertEquals(HttpStatusCode.ServiceUnavailable, client.get("/health").status)
        }
    }
}
