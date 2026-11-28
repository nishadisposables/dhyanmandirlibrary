package com.dhyanmandir.library.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dhyanmandir.library.data.local.entity.Student
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentDao {

    @Query("SELECT * FROM students ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Student>>

    @Query("SELECT * FROM students WHERE id = :id")
    suspend fun getById(id: Long): Student?

    @Query("SELECT * FROM students WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): Student?

    @Query("SELECT * FROM students WHERE name LIKE '%' || :query || '%' ORDER BY name COLLATE NOCASE")
    fun search(query: String): Flow<List<Student>>

    @Query("SELECT COUNT(*) FROM students")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(student: Student): Long

    @Update
    suspend fun update(student: Student)

    @Delete
    suspend fun delete(student: Student)

    @Query("SELECT * FROM students")
    suspend fun getAllOnce(): List<Student>

    /** Move a student to a new seat; payment history is untouched (keyed on student_id). */
    @Query("UPDATE students SET seatNumber = :seatNumber WHERE id = :id")
    suspend fun updateSeat(id: Long, seatNumber: String?)

    @Query("DELETE FROM students")
    suspend fun deleteAll()
}
