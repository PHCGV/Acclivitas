package br.com.acclivitas.prototype.shared.data.db

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

fun createAcclivitasDatabaseBuilder(
    context: Context,
    dbName: String = PROTOTYPE_DATABASE_NAME,
): RoomDatabase.Builder<AcclivitasDatabase> {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath(dbName)
    return Room.databaseBuilder<AcclivitasDatabase>(
        context = appContext,
        name = dbFile.absolutePath,
    )
        .setDriver(BundledSQLiteDriver())
        .addMigrations(*ACCLIVITAS_MIGRATIONS)
        .setQueryCoroutineContext(Dispatchers.IO)
}
