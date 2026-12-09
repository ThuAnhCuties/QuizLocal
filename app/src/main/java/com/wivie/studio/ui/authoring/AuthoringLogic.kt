package com.wivie.studio.ui.authoring

import com.wivie.studio.data.LessonSummary

enum class Kind(val key: String, val label: String) {
    NORMAL("normal", "Bài học thường"),
    REVIEW("review", "Ôn tập riêng"),
    NEW("new", "Bài mới")
}

enum class SubjectGroup(val label: String) { ALL("Tất cả"), ENGLISH("Tiếng Anh"), OTHERS("Các môn") }
enum class SortMode { NEWEST, AZ }

data class Filters(
    val query: String = "",
    val kind: Kind = Kind.NORMAL,
    val group: SubjectGroup = SubjectGroup.ALL,
    val sort: SortMode = SortMode.NEWEST
)

data class TabItem(val kind: Kind, val count: Int, val selected: Boolean)
data class GroupItem(val group: SubjectGroup, val count: Int, val selected: Boolean)

data class AuthoringUi(
    val totalLessons: Int,
    val totalQuestions: Int,
    val tabs: List<TabItem>,
    val groups: List<GroupItem>,
    val items: List<LessonSummary>
) {
    companion object {
        val EMPTY = AuthoringUi(0, 0, emptyList(), emptyList(), emptyList())
    }
}

fun buildAuthoringUi(all: List<LessonSummary>, f: Filters): AuthoringUi {
    val isEnglish = { l: LessonSummary -> l.subject.equals("Tiếng Anh", ignoreCase = true) }
    val inKind = all.filter { it.kind == f.kind.key }
    val english = inKind.filter(isEnglish)
    val others = inKind.filterNot(isEnglish)
    val afterGroup = when (f.group) {
        SubjectGroup.ALL -> inKind
        SubjectGroup.ENGLISH -> english
        SubjectGroup.OTHERS -> others
    }
    val q = f.query.trim().lowercase()
    val searched = if (q.isEmpty()) afterGroup else afterGroup.filter {
        it.title.lowercase().contains(q) || it.subject.lowercase().contains(q)
    }
    val sorted = if (f.sort == SortMode.AZ) searched.sortedBy { it.title.lowercase() } else searched
    return AuthoringUi(
        totalLessons = all.size,
        totalQuestions = all.sumOf { it.questionCount },
        tabs = Kind.entries.map { k -> TabItem(k, all.count { it.kind == k.key }, k == f.kind) },
        groups = listOf(
            GroupItem(SubjectGroup.ALL, inKind.size, f.group == SubjectGroup.ALL),
            GroupItem(SubjectGroup.ENGLISH, english.size, f.group == SubjectGroup.ENGLISH),
            GroupItem(SubjectGroup.OTHERS, others.size, f.group == SubjectGroup.OTHERS)
        ),
        items = sorted
    )
}
