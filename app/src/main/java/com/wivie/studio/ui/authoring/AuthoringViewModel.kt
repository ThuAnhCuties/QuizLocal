package com.wivie.studio.ui.authoring

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wivie.studio.data.LessonSummary
import com.wivie.studio.data.Repository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AuthoringViewModel(private val app: Application) : AndroidViewModel(app) {
    private val repo = Repository.get(app)

    private val _filters = MutableStateFlow(Filters())
    val filters: StateFlow<Filters> = _filters

    val ui: StateFlow<AuthoringUi> = combine(repo.lessons, _filters) { l, f -> buildAuthoringUi(l, f) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AuthoringUi.EMPTY)

    private val _selecting = MutableStateFlow(false)
    val selecting: StateFlow<Boolean> = _selecting
    private val _selected = MutableStateFlow<Set<String>>(emptySet())
    val selected: StateFlow<Set<String>> = _selected

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun setQuery(v: String) = _filters.update { it.copy(query = v) }
    fun setKind(k: Kind) = _filters.update { it.copy(kind = k, group = SubjectGroup.ALL) }
    fun setGroup(g: SubjectGroup) = _filters.update { it.copy(group = g) }
    fun toggleSort() = _filters.update {
        it.copy(sort = if (it.sort == SortMode.NEWEST) SortMode.AZ else SortMode.NEWEST)
    }

    fun startSelecting() { _selecting.value = true; _selected.value = emptySet() }
    fun cancelSelecting() { _selecting.value = false; _selected.value = emptySet() }
    fun toggleSelected(id: String) = _selected.update { if (id in it) it - id else it + id }
    fun selectAllVisible() { _selected.value = ui.value.items.map { it.id }.toSet() }

    fun delete(ids: Collection<String>) = viewModelScope.launch {
        repo.deleteLessons(ids.toList())
        cancelSelecting()
        _messages.send("Đã xóa ${ids.size} bài")
    }

    fun togglePublished(l: LessonSummary) = viewModelScope.launch { repo.setPublished(l.id, !l.published) }
    fun toggleQc(l: LessonSummary) = viewModelScope.launch { repo.setQc(l.id, !l.qc) }
    fun duplicate(l: LessonSummary) = viewModelScope.launch {
        repo.duplicate(l.id)
        _messages.send("Đã nhân bản \"${l.title}\"")
    }

    fun importFrom(uri: Uri) = viewModelScope.launch {
        val msg = withContext(Dispatchers.IO) {
            try {
                val text = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: return@withContext "Không đọc được file"
                val n = repo.importJson(text)
                if (n == 0) "Không tìm thấy bài hợp lệ trong file" else "Đã nhập $n bài"
            } catch (e: Exception) {
                "File JSON không hợp lệ"
            }
        }
        _messages.send(msg)
    }
}
