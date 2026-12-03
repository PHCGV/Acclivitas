package br.com.acclivitas.prototype.shared.data.db

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

fun createAcclivitasDatabaseBuilder(
    dbPath: String,
): RoomDatabase.Builder<AcclivitasDatabase> {
    return Room.databaseBuilder<AcclivitasDatabase>(
        name = dbPath,
    )
        .setDriver(BundledSQLiteDriver())
        .addMigrations(*ACCLIVITAS_MIGRATIONS)
        .setQueryCoroutineContext(Dispatchers.IO)
}
