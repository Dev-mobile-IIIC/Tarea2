package com.example.myfi.data.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomDatabaseTest {
    @Test
    fun defaultCategoriesAreLoadedOnceAndRemainAfterReopening() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "myfi-test-${UUID.randomUUID()}.db"

        try {
            val firstDatabase = AppDatabase.create(context, databaseName)
            val firstIds = RoomDataRepository(firstDatabase)
                .observeCategories()
                .first()
                .map { it.id }
            firstDatabase.close()

            val reopenedDatabase = AppDatabase.create(context, databaseName)
            val reopenedCategories = RoomDataRepository(reopenedDatabase)
                .observeCategories()
                .first()
            reopenedDatabase.close()

            assertEquals(7, firstIds.size)
            assertEquals(firstIds, reopenedCategories.map { it.id })
            assertEquals(7, reopenedCategories.size)
        } finally {
            context.deleteDatabase(databaseName)
        }
    }
}
