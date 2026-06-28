package com.zeroxapp.mynotes.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zeroxapp.mynotes.data.model.Folder
import com.zeroxapp.mynotes.data.model.Note
import com.zeroxapp.mynotes.data.storage.PreferencesManager
import com.zeroxapp.mynotes.domain.usecase.NoteUseCases
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val noteUseCases: NoteUseCases,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    // Filter states
    private val _selectedFolder = MutableStateFlow<String?>(null)
    val selectedFolder = _selectedFolder.asStateFlow()

    private val _selectedTag = MutableStateFlow<String?>(null)
    val selectedTag = _selectedTag.asStateFlow()

    private val _isFavouriteOnly = MutableStateFlow(false)
    val isFavouriteOnly = _isFavouriteOnly.asStateFlow()

    private val _isLockedOnly = MutableStateFlow(false)
    val isLockedOnly = _isLockedOnly.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    // Preferences configurations
    val themeSelection = preferencesManager.themeFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "AMOLED")
    val sortType = preferencesManager.sortTypeFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "MODIFIED")
    val sortOrder = preferencesManager.sortOrderFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "DESC")
    val pinnedFirst = preferencesManager.pinnedFirstFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val gridColumns = preferencesManager.gridColumnsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 2)

    // Main notes stream combining filters and sorting
    val notes: StateFlow<List<Note>> = combine(
        combine(_selectedFolder, _selectedTag, _isFavouriteOnly, _isLockedOnly) { folder, tag, fav, locked ->
            FilterState(folder, tag, fav, locked)
        },
        combine(_searchQuery, sortType, sortOrder, pinnedFirst) { query, stype, sorder, pfirst ->
            SortSearchState(query, stype, sorder, pfirst)
        }
    ) { filter, sortSearch ->
        noteUseCases.getNotesUseCase(
            folderId = filter.folderId,
            tag = filter.tag,
            isFavouriteOnly = filter.isFavouriteOnly,
            isLockedOnly = filter.isLockedOnly,
            searchQuery = sortSearch.searchQuery,
            sortType = sortSearch.sortType,
            sortOrder = sortSearch.sortOrder,
            pinnedFirst = sortSearch.pinnedFirst
        )
    }.flatMapLatest { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All available folders aggregated from notes
    val folders: StateFlow<List<Folder>> = noteUseCases.getNotesUseCase().map { notesList ->
        notesList.mapNotNull { it.folder.takeIf { f -> f.isNotEmpty() } }
            .distinct()
            .map { name -> Folder(name = name) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All available tags aggregated from notes
    val tags: StateFlow<List<String>> = noteUseCases.getNotesUseCase().map { notesList ->
        notesList.flatMap { it.tags }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Recycle bin notes stream
    val recycleNotes: StateFlow<List<Note>> = noteUseCases.getNotesUseCase(inRecycleBin = true)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filter selectors
    fun selectFolder(folderName: String?) {
        _selectedFolder.value = folderName
        _selectedTag.value = null
        _isFavouriteOnly.value = false
        _isLockedOnly.value = false
    }

    fun selectTag(tagName: String?) {
        _selectedTag.value = tagName
        _selectedFolder.value = null
        _isFavouriteOnly.value = false
        _isLockedOnly.value = false
    }

    fun setFavouriteOnly(enabled: Boolean) {
        _isFavouriteOnly.value = enabled
        if (enabled) {
            _selectedFolder.value = null
            _selectedTag.value = null
            _isLockedOnly.value = false
        }
    }

    fun setLockedOnly(enabled: Boolean) {
        _isLockedOnly.value = enabled
        if (enabled) {
            _selectedFolder.value = null
            _selectedTag.value = null
            _isFavouriteOnly.value = false
        }
    }

    fun search(query: String) {
        _searchQuery.value = query
    }

    // Note actions
    fun togglePin(note: Note) {
        viewModelScope.launch {
            noteUseCases.saveNoteUseCase(note.copy(isPinned = !note.isPinned))
        }
    }

    fun toggleFavourite(note: Note) {
        viewModelScope.launch {
            noteUseCases.saveNoteUseCase(note.copy(isFavourite = !note.isFavourite))
        }
    }

    fun moveToRecycleBin(noteId: String) {
        viewModelScope.launch {
            noteUseCases.deleteNoteUseCase.moveToRecycle(noteId)
        }
    }

    fun restoreNote(noteId: String) {
        viewModelScope.launch {
            noteUseCases.deleteNoteUseCase.restoreFromRecycle(noteId)
        }
    }

    fun deleteNotePermanently(noteId: String) {
        viewModelScope.launch {
            noteUseCases.deleteNoteUseCase.deletePermanently(noteId)
        }
    }

    fun emptyRecycleBin() {
        viewModelScope.launch {
            noteUseCases.deleteNoteUseCase.emptyRecycleBin()
        }
    }

    // Preferences updates
    fun updateSort(type: String, order: String) {
        viewModelScope.launch {
            preferencesManager.setSortType(type)
            preferencesManager.setSortOrder(order)
        }
    }

    fun togglePinnedFirst() {
        viewModelScope.launch {
            preferencesManager.setPinnedFirst(!pinnedFirst.value)
        }
    }

    fun setGridColumnsCount(columns: Int) {
        viewModelScope.launch {
            preferencesManager.setGridColumns(columns)
        }
    }
}

private data class FilterState(
    val folderId: String?,
    val tag: String?,
    val isFavouriteOnly: Boolean,
    val isLockedOnly: Boolean
)

private data class SortSearchState(
    val searchQuery: String,
    val sortType: String,
    val sortOrder: String,
    val pinnedFirst: Boolean
)
