package org.sergiomc.chess.presentation.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.sergiomc.chess.data.Story
import org.sergiomc.chess.data.StoryMove
import org.sergiomc.chess.data.StoriesRepository
import org.sergiomc.chess.domain.model.UserProfile
import org.sergiomc.chess.domain.repository.UserRepository
import javax.inject.Inject

@HiltViewModel
class StoriesViewModel @Inject constructor(
    private val repository: StoriesRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _stories = MutableStateFlow<List<Story>>(emptyList())
    val stories: StateFlow<List<Story>> = _stories

    private val _userProfile = MutableStateFlow<UserProfile?>(null)
    val userProfile: StateFlow<UserProfile?> = _userProfile

    private val _selectedStoryMoves = MutableStateFlow<List<StoryMove>>(emptyList())
    val selectedStoryMoves: StateFlow<List<StoryMove>> = _selectedStoryMoves

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    init {
        loadStories()
        observeUserProfile()
    }

    private fun observeUserProfile() {
        viewModelScope.launch {
            userRepository.getCurrentUser().collect { profile ->
                _userProfile.value = profile
            }
        }
    }

    fun loadStories() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null
                val list = repository.fetchStories()
                _stories.value = list
            } catch (e: Exception) {
                _error.value = e.message ?: "Error"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadMovesFor(storyId: String) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null
                val moves = repository.fetchStoryMoves(storyId)
                _selectedStoryMoves.value = moves
            } catch (e: Exception) {
                _error.value = e.message ?: "Error"
            } finally {
                _isLoading.value = false
            }
        }
    }
}

