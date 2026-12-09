package com.wivie.studio.data

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Bài học. Câu hỏi lưu nguyên mảng JSON (mỗi câu: id, type, text, options, correctIndex, ...).
 * kind: "normal" | "review" | "new" — tương ứng 3 tab ở màn Soạn bài.
 * published: true = hiện ở Trang chủ ("Đang chia sẻ"); false = ẩn.
 * typeSummary: vd "multiple:40,true_false:1" để hiện tag TN/ĐS mà không phải parse JSON.
 */
@Entity(tableName = "lessons")
data class LessonEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subject: String,
    val questionCount: Int,
    val timeLimitMin: Int = 0,
    val questionsJson: String,
    val kind: String = "normal",
    val published: Boolean = true,
    val qc: Boolean = false,
    val typeSummary: String = "",
    val password: String = "",
    val createdAt: Long,
    val updatedAt: Long
)

/** Bản tóm tắt để hiện danh sách — không kéo theo cột JSON nặng. */
data class LessonSummary(
    val id: String,
    val title: String,
    val subject: String,
    val questionCount: Int,
    val timeLimitMin: Int,
    val kind: String,
    val published: Boolean,
    val qc: Boolean,
    val typeSummary: String,
    val updatedAt: Long
)

@Entity(tableName = "results", indices = [Index("lessonId"), Index("finishedAt")])
data class ResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lessonId: String,
    val lessonTitle: String,
    val subject: String = "",
    val score: Double,
    val total: Double,
    val durationSec: Int? = null,
    val finishedAt: Long
)

@Dao
interface LessonDao {
    @Query(
        "SELECT id, title, subject, questionCount, timeLimitMin, kind, published, qc, typeSummary, updatedAt " +
            "FROM lessons ORDER BY updatedAt DESC"
    )
    fun observeSummaries(): Flow<List<LessonSummary>>

    @Query("SELECT COUNT(*) FROM lessons")
    suspend fun count(): Int

    @Query("SELECT * FROM lessons WHERE id = :id")
    suspend fun byId(id: String): LessonEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(lesson: LessonEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(lessons: List<LessonEntity>)

    @Query("DELETE FROM lessons WHERE id IN (:ids)")
    suspend fun delete(ids: List<String>)

    @Query("UPDATE lessons SET published = :v WHERE id = :id")
    suspend fun setPublished(id: String, v: Boolean)

    @Query("UPDATE lessons SET qc = :v WHERE id = :id")
    suspend fun setQc(id: String, v: Boolean)

    /** Lưu nội dung từ trình soạn — không đụng tới published / qc. Trả 0 nếu bài chưa tồn tại. */
    @Query(
        "UPDATE lessons SET title = :title, subject = :subject, questionCount = :count, timeLimitMin = :time, " +
            "questionsJson = :json, kind = :kind, typeSummary = :types, password = :pw, updatedAt = :now WHERE id = :id"
    )
    suspend fun updateContent(
        id: String, title: String, subject: String, count: Int, time: Int, json: String,
        kind: String, types: String, pw: String, now: Long
    ): Int
}

@Dao
interface ResultDao {
    @Query("SELECT * FROM results ORDER BY finishedAt DESC")
    fun observeAll(): Flow<List<ResultEntity>>

    @Insert
    suspend fun insert(result: ResultEntity)

    @Query("DELETE FROM results")
    suspend fun clear()
}

@Database(entities = [LessonEntity::class, ResultEntity::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun lessons(): LessonDao
    abstract fun results(): ResultDao

    companion object {
        @Volatile private var inst: AppDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE lessons ADD COLUMN password TEXT NOT NULL DEFAULT ''")
            }
        }
        fun get(ctx: Context): AppDatabase = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(ctx.applicationContext, AppDatabase::class.java, "learnsy.db")
                // Giai đoạn dựng app: đổi schema thì xóa dữ liệu cũ. Phải thay bằng Migration trước khi dùng thật.
                .addMigrations(MIGRATION_2_3)
                .fallbackToDestructiveMigration()
                .build().also { inst = it }
        }
    }
}
