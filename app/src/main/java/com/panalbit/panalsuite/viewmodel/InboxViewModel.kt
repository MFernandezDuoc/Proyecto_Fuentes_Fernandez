package com.panalbit.panalsuite.viewmodel

/**
 * Estado de la bandeja: la lista de tickets, el filtro y si está cargando.
 */

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panalbit.panalsuite.model.TicketFilter
import com.panalbit.panalsuite.model.TicketPriority
import com.panalbit.panalsuite.model.TicketStatus
import com.panalbit.panalsuite.model.UserRole
import com.panalbit.panalsuite.repository.PanalSuiteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class InboxViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(InboxUiState())
    val uiState: StateFlow<InboxUiState> = _uiState.asStateFlow()

    fun load(forceRefresh: Boolean = false) {
        val session = PanalSuiteRepository.currentSession()
        _uiState.value = _uiState.value.copy(
            isLoading = _uiState.value.tickets.isEmpty(),
            errorMessage = null,
            currentUserName = session?.fullName ?: "",
            currentUserRole = session?.role ?: UserRole.SOLICITANTE
        )

        viewModelScope.launch {
            var fromCache = false
            val result = PanalSuiteRepository.loadTickets(forceRefresh) { fromCache = it }

            _uiState.value = result.fold(
                onSuccess = { tickets ->
                    _uiState.value.copy(
                        tickets = tickets,
                        isLoading = false,
                        isOffline = fromCache
                    )
                },
                onFailure = { error ->
                    _uiState.value.copy(
                        isLoading = false,
                        isOffline = false,
                        errorMessage = error.message ?: "No se pudo cargar la bandeja"
                    )
                }
            )
        }
    }

    fun refresh() {
        load(forceRefresh = true)
    }

    fun onSearchChange(query: String) {
        _uiState.value = _uiState.value.copy(
            draftFilter = _uiState.value.draftFilter.copy(searchQuery = query)
        )
    }

    fun toggleStatusFilter(status: TicketStatus) {
        val current = _uiState.value.draftFilter.status
        onStatusFilterChange(if (current == status) null else status)
    }

    fun onStatusFilterChange(status: TicketStatus?) {
        _uiState.value = _uiState.value.copy(
            draftFilter = _uiState.value.draftFilter.copy(status = status)
        )
    }

    fun togglePriorityFilter(priority: TicketPriority) {
        val current = _uiState.value.draftFilter.priority
        onPriorityFilterChange(if (current == priority) null else priority)
    }

    fun onPriorityFilterChange(priority: TicketPriority?) {
        _uiState.value = _uiState.value.copy(
            draftFilter = _uiState.value.draftFilter.copy(priority = priority)
        )
    }

    /** Copia la selección de la interfaz al filtro que usa la lista visible. */
    fun applyFilters() {
        _uiState.value = _uiState.value.copy(filter = _uiState.value.draftFilter)
    }

    fun clearFilters() {
        val clean = TicketFilter()
        _uiState.value = _uiState.value.copy(filter = clean, draftFilter = clean)
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}
