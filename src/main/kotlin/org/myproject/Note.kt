package org.myproject

import kotlinx.serialization.Serializable

/** A stored note. `@Serializable` lets Ktor turn it into JSON and back. */
@Serializable
data class Note(val id: Long, val title: String, val text: String)

/** What a client sends to create or update a note (no id: the server assigns it). */
@Serializable
data class NoteInput(val title: String, val text: String = "")
