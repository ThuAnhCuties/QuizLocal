package com.wivie.studio.ui.editor

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wivie.studio.data.LessonCodec
import com.wivie.studio.data.LessonEntity
import com.wivie.studio.data.Question
import com.wivie.studio.data.QuestionCodec
import com.wivie.studio.data.QuickPaste
import com.wivie.studio.data.Repository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class EditorMode(val label: String) { COMPOSE("Soạn"), IMPORT("Nhập"), PREVIEW("Xem") }

data class EditorState(
    val loaded: Boolean = false,
    val title: String = "",
    val subject: String = "Tiếng Anh",
    val kind: String = "normal",
    val password: String = "",
    val timeLimitMin: Int = 0,
    val questions: List<Question> = emptyList(),
    val published: Boolean = true,
    val qc: Boolean = false,
    val createdAt: Long = 0L,
    val lastSavedAt: Long? = null
)

private val DEFAULT_SUBJECTS = listOf("Tiếng Anh", "Vật Lý", "Lịch Sử", "Công Nghệ", "GDKTPL", "Khác")

/**
 * Trình soạn một bài. Tự lưu vào máy sau ~0,8 giây kể từ lần sửa cuối.
 * lessonId: id của bài đang sửa, hoặc một UUID mới cho bài mới (chưa có dòng nào trong DB).
 */
@OptIn(FlowPreview::class)
class EditorViewModel(private val app: Application, private val lessonId: String) : AndroidViewModel(app) {
    private val repo = Repository.get(app)

    private val _s = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _s

    private val _mode = MutableStateFlow(EditorMode.COMPOSE)
    val mode: StateFlow<EditorMode> = _mode

    private val _msg = Channel<String>(Channel.BUFFERED)
    val messages = _msg.receiveAsFlow()

    val subjects: StateFlow<List<String>> = repo.lessons
        .map { l -> (DEFAULT_SUBJECTS + l.map { it.subject }).distinct() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DEFAULT_SUBJECTS)

    private val dirty = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    init {
        dirty.debounce(800).onEach { persist() }.launchIn(viewModelScope)
    }

    /** Gọi mỗi lần mở màn soạn: nạp lại từ DB. */
    fun load() = viewModelScope.launch {
        val e = repo.getLesson(lessonId)
        _s.value = if (e == null) {
            EditorState(loaded = true, createdAt = System.currentTimeMillis())
        } else {
            EditorState(
                loaded = true, title = e.title, subject = e.subject, kind = e.kind, password = e.password,
                timeLimitMin = e.timeLimitMin, published = e.published, qc = e.qc, createdAt = e.createdAt,
                questions = runCatching {
                    QuestionCodec.decodeAll(org.json.JSONArray(e.questionsJson), skipBlank = false, freshIds = false)
                }.getOrDefault(emptyList()),
                lastSavedAt = e.updatedAt
            )
        }
        _mode.value = EditorMode.COMPOSE
    }

    private fun edit(f: (EditorState) -> EditorState) {
        _s.update(f)
        dirty.tryEmit(Unit)
    }

    fun setMode(m: EditorMode) { _mode.value = m }
    fun setTitle(v: String) = edit { it.copy(title = v) }
    fun setSubject(v: String) = edit { it.copy(subject = v.trim().ifEmpty { "Khác" }) }
    fun setKind(v: String) = edit { it.copy(kind = v) }
    fun setPassword(v: String) = edit { it.copy(password = v) }
    fun setTimeLimit(v: Int) = edit { it.copy(timeLimitMin = v.coerceIn(0, 600)) }

    fun addQuestion(type: String): String {
        val q = Question.blank(type)
        edit { it.copy(questions = it.questions + q) }
        return q.id
    }

    fun updateQuestion(id: String, f: (Question) -> Question) =
        edit { s -> s.copy(questions = s.questions.map { if (it.id == id) f(it) else it }) }

    fun removeQuestion(id: String) = edit { s -> s.copy(questions = s.questions.filter { it.id != id }) }

    private fun append(list: List<Question>) = edit { it.copy(questions = it.questions + list) }

    // ── lưu ──
    private suspend fun persist() {
        val s = _s.value
        if (!s.loaded) return
        if (s.title.isBlank() && s.questions.none { it.hasContent }) return   // chưa có gì để lưu
        val arr = QuestionCodec.encodeAll(s.questions)
        val now = System.currentTimeMillis()
        repo.saveLessonContent(
            LessonEntity(
                id = lessonId,
                title = s.title.trim().ifEmpty { "Bài chưa đặt tên" },
                subject = s.subject.ifBlank { "Khác" },
                questionCount = s.questions.size,
                timeLimitMin = s.timeLimitMin,
                questionsJson = arr.toString(),
                kind = s.kind,
                published = s.published,
                qc = s.qc,
                typeSummary = LessonCodec.summarize(arr),
                password = s.password,
                createdAt = s.createdAt.takeIf { it > 0 } ?: now,
                updatedAt = now
            )
        )
        _s.update { it.copy(lastSavedAt = now) }
    }

    /** Lưu ngay (nút xanh, nút quay lại). */
    fun flush() = viewModelScope.launch { persist() }

    fun saveNow() = viewModelScope.launch {
        persist()
        _msg.trySend("Đã lưu")
    }

    // ── file ──
    fun exportJson(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        val s = _s.value
        val text = LessonCodec.exportJson(
            s.title.ifBlank { "Bài chưa đặt tên" }, s.subject, s.kind, s.timeLimitMin, s.password, s.questions
        )
        val ok = runCatching {
            app.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(text) } != null
        }.getOrDefault(false)
        _msg.trySend(if (ok) "Đã lưu file JSON" else "Không ghi được file")
    }

    fun importQuestions(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        val text = runCatching {
            app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        if (text == null) { _msg.trySend("Không đọc được file"); return@launch }
        val list = runCatching { QuestionCodec.parseJsonText(text) }.getOrNull()
        if (list == null) { _msg.trySend("File JSON không hợp lệ"); return@launch }
        if (list.isEmpty()) { _msg.trySend("Không tìm thấy câu hỏi trong file"); return@launch }
        append(list)
        _mode.value = EditorMode.COMPOSE
        _msg.trySend("Đã thêm ${list.size} câu")
    }

    /** Dán văn bản → nhận diện. Trả về số câu đã thêm. */
    fun recognize(text: String): Int {
        if (!QuickPaste.installed) {
            _msg.trySend("Bộ nhận diện văn bản chưa được cài (chờ file của bạn)")
            return 0
        }
        val list = QuickPaste.parse(text)
        if (list.isEmpty()) { _msg.trySend("Không nhận diện được câu nào"); return 0 }
        append(list)
        _mode.value = EditorMode.COMPOSE
        _msg.trySend("Đã thêm ${list.size} câu")
        return list.size
    }
}
