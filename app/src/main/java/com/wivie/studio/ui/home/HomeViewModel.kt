package com.wivie.studio.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wivie.studio.data.ProfileStore
import com.wivie.studio.data.Repository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(private val app: Application) : AndroidViewModel(app) {
    private val repo = Repository.get(app)
    private val query = MutableStateFlow("")
    private val subject = MutableStateFlow<String?>(null)
    private val sort = MutableStateFlow(SortMode.NEWEST)

    val queryText: StateFlow<String> = query
    val selectedSubject: StateFlow<String?> = subject

    val ui: StateFlow<HomeUi?> = combine(repo.lessons, repo.results, query, subject, sort) { l, r, q, s, so ->
        buildHomeUi(l, r, q, s, so, ProfileStore.name(app), ProfileStore.goal(app))
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init { viewModelScope.launch { repo.seedIfEmpty() } }

    fun setQuery(v: String) { query.value = v }
    fun setSubject(v: String?) { subject.value = v }
    fun toggleSort() { sort.value = if (sort.value == SortMode.NEWEST) SortMode.AZ else SortMode.NEWEST }
}
