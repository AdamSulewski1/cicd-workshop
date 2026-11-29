package org.myproject

import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Behaviour every NoteRepository must have. Each implementation's test class
 * extends this, so in-memory and (later) Postgres are held to the same rules.
 */
abstract class NoteRepositoryContract {
    abstract fun newRepository(): NoteRepository

    @Test
    fun `create assigns increasing ids starting at 1`() {
        val repo = newRepository()
        assertEquals(1, repo.create(NoteInput("first")).id)
        assertEquals(2, repo.create(NoteInput("second")).id)
    }

    @Test
    fun `all returns notes ordered by id`() {
        val repo = newRepository()
        repo.create(NoteInput("a"))
        repo.create(NoteInput("b"))
        repo.create(NoteInput("c"))
        assertEquals(listOf("a", "b", "c"), repo.all().map { it.title })
    }

    @Test
    fun `get returns the created note`() {
        val repo = newRepository()
        val created = repo.create(NoteInput("title", "text"))
        assertEquals(Note(created.id, "title", "text"), repo.get(created.id))
    }

    @Test
    fun `get unknown id returns null`() {
        assertNull(newRepository().get(999))
    }

    @Test
    fun `update replaces title and text`() {
        val repo = newRepository()
        val created = repo.create(NoteInput("old", "old text"))
        val updated = repo.update(created.id, NoteInput("new", "new text"))
        assertEquals(Note(created.id, "new", "new text"), updated)
        assertEquals(updated, repo.get(created.id))
    }

    @Test
    fun `update unknown id returns null`() {
        assertNull(newRepository().update(999, NoteInput("x")))
    }

    @Test
    fun `delete returns true then false`() {
        val repo = newRepository()
        val created = repo.create(NoteInput("bye"))
        assertTrue(repo.delete(created.id))
        assertFalse(repo.delete(created.id))
        assertNull(repo.get(created.id))
    }

    @Test
    fun `concurrent creates produce unique ids`() {
        val repo = newRepository()
        val pool = Executors.newFixedThreadPool(8)
        repeat(8) { pool.submit { repeat(100) { repo.create(NoteInput("n")) } } }
        pool.shutdown()
        assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS))
        assertEquals(800, repo.all().map { it.id }.toSet().size)
    }

    @Test
    fun `fresh repository is healthy`() {
        assertTrue(newRepository().isHealthy())
    }
}
