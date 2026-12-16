package newer

import newer.db.NoteDatabase

public class NoteRepository(private val database: NoteDatabase) {
  public fun titleCount(): Int = database.noteQueries.titles().executeAsList().size
}
