package org.myproject

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/** Where notes are stored. In-memory now; Phase C adds a Postgres implementation. */
interface NoteRepository {
    /** All notes, ordered by id ascending. */
    fun all(): List<Note>
    fun get(id: Long): Note?
    fun create(input: NoteInput): Note
    /** Returns the updated note, or null if no note has this id. */
    fun update(id: Long, input: NoteInput): Note?
    /** Returns false if no note had this id. */
    fun delete(id: Long): Boolean
    /** Used by GET /health, so Kubernetes can tell whether this pod can serve requests. */
    fun isHealthy(): Boolean
}

/**
 * Keeps notes in this process's memory. Each running copy of the app (each pod)
 * has its own separate notes, and they are lost when the process stops.
 */
class InMemoryNoteRepository : NoteRepository {
    private val notes = ConcurrentHashMap<Long, Note>()
    private val nextId = AtomicLong(1) // atomic: parallel requests never get the same id

    override fun all(): List<Note> = notes.values.sortedBy { it.id }

    override fun get(id: Long): Note? = notes[id]

    override fun create(input: NoteInput): Note {
        val note = Note(nextId.getAndIncrement(), input.title, input.text)
        notes[note.id] = note
        return note
    }

    override fun update(id: Long, input: NoteInput): Note? =
        notes.computeIfPresent(id) { _, _ -> Note(id, input.title, input.text) }

    override fun delete(id: Long): Boolean = notes.remove(id) != null

    override fun isHealthy(): Boolean = true
}
