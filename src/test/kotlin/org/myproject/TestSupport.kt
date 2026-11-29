package org.myproject

import io.ktor.client.HttpClient
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication

val testInfo = AppInfo(version = "test", podName = "pod-x")

/** Runs the whole app in memory (no real port) with a fresh repository. */
fun testApp(
    repo: NoteRepository = InMemoryNoteRepository(),
    block: suspend ApplicationTestBuilder.() -> Unit,
) = testApplication {
    application { module(repo, testInfo) }
    block()
}

/** A client that shows us redirects instead of following them. */
fun ApplicationTestBuilder.noRedirectClient(): HttpClient = createClient { followRedirects = false }
