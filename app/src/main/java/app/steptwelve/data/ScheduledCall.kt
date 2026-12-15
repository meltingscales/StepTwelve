package app.steptwelve.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import app.steptwelve.reminders.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/**
 * A call planned for a set time. It has no done flag: it counts as kept when the user reached
 * out to the contact around that time (see OutreachContact.statusOf), whether by a call from
 * the app, the dialer, or a manual entry.
 */
@Serializable
@Entity(indices = [Index("contactLookupKey"), Index("scheduledAt")])
data class ScheduledCall(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactLookupKey: String,
    /** Contact display name when scheduled, so exports and notifications stay readable. */
    val contactName: String,
    val normalizedNumber: String,
    val scheduledAt: Long,
    val note: String = "",
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

@Dao
interface ScheduledCallDao {
    @Query("SELECT * FROM ScheduledCall ORDER BY scheduledAt")
    fun observeAll(): Flow<List<ScheduledCall>>

    @Query("SELECT * FROM ScheduledCall ORDER BY scheduledAt")
    suspend fun getAll(): List<ScheduledCall>

    @Query("SELECT * FROM ScheduledCall WHERE id = :id")
    suspend fun get(id: Long): ScheduledCall?

    @Query("SELECT * FROM ScheduledCall WHERE scheduledAt > :now")
    suspend fun upcoming(now: Long): List<ScheduledCall>

    @Upsert
    suspend fun upsert(call: ScheduledCall): Long

    @Insert
    suspend fun insertAll(calls: List<ScheduledCall>)

    @Query("DELETE FROM ScheduledCall WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM ScheduledCall")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(calls: List<ScheduledCall>) {
        deleteAll()
        insertAll(calls)
    }
}

/** Saves scheduled calls and keeps their reminders in sync. */
class ScheduleRepository(
    private val dao: ScheduledCallDao,
    private val reminders: ReminderScheduler,
) {
    suspend fun save(call: ScheduledCall): Long {
        val now = System.currentTimeMillis()
        val stamped = if (call.id == 0L) call.copy(createdAt = now, updatedAt = now) else call.copy(updatedAt = now)
        val id = dao.upsert(stamped).let { if (it == -1L || call.id != 0L) call.id else it }
        reminders.syncScheduledCall(id, stamped.scheduledAt)
        return id
    }

    suspend fun delete(call: ScheduledCall) {
        dao.delete(call.id)
        reminders.syncScheduledCall(call.id, null)
    }
}
