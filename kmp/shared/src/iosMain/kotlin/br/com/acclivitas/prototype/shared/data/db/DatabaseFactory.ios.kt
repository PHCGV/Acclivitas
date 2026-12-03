package br.com.acclivitas.prototype.shared.data.db

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/** Uses the prototype's private app sandbox directory, never the original App Group or database. */
fun createAcclivitasDatabaseBuilder(
    dbName: String = PROTOTYPE_DATABASE_NAME,
): RoomDatabase.Builder<AcclivitasDatabase> {
    val dbFilePath = prototypePrivateDocumentDirectory() + "/$dbName"
    return Room.databaseBuilder<AcclivitasDatabase>(
        name = dbFilePath,
    )
        .setDriver(BundledSQLiteDriver())
        .addMigrations(*ACCLIVITAS_MIGRATIONS)
        .setQueryCoroutineContext(Dispatchers.IO)
}

@OptIn(ExperimentalForeignApi::class)
private fun prototypePrivateDocumentDirectory(): String {
    val directory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return requireNotNull(directory?.path) {
        "Unable to resolve private prototype document directory on iOS."
    }
}
