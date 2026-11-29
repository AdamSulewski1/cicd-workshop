package org.myproject

class InMemoryNoteRepositoryTest : NoteRepositoryContract() {
    override fun newRepository(): NoteRepository = InMemoryNoteRepository()
}
