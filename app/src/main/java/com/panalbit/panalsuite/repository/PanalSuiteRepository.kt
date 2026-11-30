package com.panalbit.panalsuite.repository

/**
 * Repositorio único de PanalSuite.
 *
 * Es el intermediario entre las pantallas y los datos:
 *  - le pide la información al microservicio Spring Boot (PanalRemoteApi), y
 *  - guarda una copia en LocalStore, el almacenamiento local del teléfono.
 *
 * El microservicio y MySQL de Laragon son la fuente de verdad. Las lecturas
 * siempre intentan refrescarse desde el servidor; la caché local sólo se usa
 * como respaldo cuando la red falla. Las escrituras no se simulan: si el
 * backend está apagado, la operación falla con un mensaje claro.
 *
 * Los ViewModel son los únicos que usan esta clase; las pantallas nunca la ven.
 */

import com.panalbit.panalsuite.model.AuthSession
import com.panalbit.panalsuite.model.Comment
import com.panalbit.panalsuite.model.DashboardStats
import com.panalbit.panalsuite.model.Evidence
import com.panalbit.panalsuite.model.Ticket
import com.panalbit.panalsuite.model.TicketPriority
import com.panalbit.panalsuite.model.TicketStatus
import com.panalbit.panalsuite.model.User
import com.panalbit.panalsuite.model.UserRole
import kotlinx.coroutines.CancellationException

object PanalSuiteRepository {

    private const val CONNECTION_ERROR =
        "No se pudo conectar con el backend. Verifica que esté encendido " +
            "(run-backend.cmd) y que la URL en app/build.gradle.kts sea correcta."

    /**
     * Ejecuta la llamada remota y convierte los errores de red en un Result
     * fallido. Las respuestas con success=false no son excepciones: viajan como
     * JSON y se procesan igual que antes.
     */
    private suspend fun remoteRequest(block: suspend () -> String): Result<ApiEnvelope> = try {
        Result.success(block().asApiEnvelope())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(CONNECTION_ERROR, e))
    }

    suspend fun login(username: String, password: String): Result<AuthSession> {
        val envelope = remoteRequest { PanalRemoteApi.login(username, password) }
            .getOrElse { return Result.failure(it) }
        val data = envelope.dataObject

        if (!envelope.success || data == null) {
            return Result.failure(IllegalStateException(envelope.message ?: "No se pudo iniciar sesión"))
        }

        val session = AuthSession(
            userId = data.optString("id"),
            username = data.optString("username"),
            fullName = data.optString("fullName"),
            role = UserRole.fromName(data.optString("role")),
            token = data.optString("token")
        )

        LocalStore.saveSession(session)
        return Result.success(session)
    }

    fun currentSession(): AuthSession? = LocalStore.loadSession()

    fun findTicket(ticketId: String): Ticket? =
        LocalStore.loadTickets().firstOrNull { it.id == ticketId }

    fun savedTicketCount(): Int = LocalStore.loadTickets().size

    fun savedUserCount(): Int = LocalStore.loadUsers().size

    fun savedCommentCount(): Int = LocalStore.loadTickets().sumOf { it.comments.size }

    fun logout() {
        LocalStore.saveSession(null)
    }

    /**
     * Refresca los tickets desde el backend. Si la llamada falla y existe una
     * copia local, la devuelve para que la app siga usable sin conexión.
     * [onSource] recibe true cuando la lista mostrada viene de la caché.
     */
    suspend fun loadTickets(
        forceRefresh: Boolean = false,
        onSource: ((fromCache: Boolean) -> Unit)? = null
    ): Result<List<Ticket>> {
        val cached = LocalStore.loadTickets()
        val result = fetchAndCacheTickets()

        if (result.isSuccess) {
            onSource?.invoke(false)
            return result
        }

        if (!forceRefresh && cached.isNotEmpty()) {
            onSource?.invoke(true)
            return Result.success(cached)
        }

        return result
    }

    suspend fun createTicket(
        requesterName: String,
        title: String,
        type: String,
        category: String,
        priority: TicketPriority,
        branch: String,
        description: String
    ): Result<Ticket> {
        val envelope = remoteRequest {
            PanalRemoteApi.createTicket(
                requesterName = requesterName,
                title = title,
                type = type,
                category = category,
                priority = priority.name,
                branch = branch,
                description = description
            )
        }.getOrElse { return Result.failure(it) }

        val data = envelope.dataObject
        if (!envelope.success || data == null) {
            return Result.failure(IllegalStateException(envelope.message ?: "No se pudo crear la solicitud"))
        }

        val created = ticketFromJson(data)
        cacheTicket(created)
        return Result.success(created)
    }

    suspend fun changeStatus(
        ticketId: String,
        newStatus: TicketStatus,
        changedBy: String
    ): Result<Ticket> {
        val envelope = remoteRequest {
            PanalRemoteApi.updateTicketStatus(ticketId, newStatus.name, changedBy)
        }.getOrElse { return Result.failure(it) }

        if (!envelope.success) {
            return Result.failure(IllegalStateException(envelope.message ?: "No se pudo cambiar el estado"))
        }

        val data = envelope.dataObject
        if (data == null) {
            return Result.failure(IllegalStateException("El servidor no devolvió el ticket actualizado"))
        }

        val updated = ticketFromJson(data)
        cacheTicket(updated)
        return Result.success(updated)
    }

    suspend fun addComment(ticketId: String, authorName: String, content: String): Result<Comment> {
        val envelope = remoteRequest {
            PanalRemoteApi.addComment(ticketId, authorName, content)
        }.getOrElse { return Result.failure(it) }

        val data = envelope.dataObject
        if (!envelope.success || data == null) {
            return Result.failure(IllegalStateException(envelope.message ?: "No se pudo guardar el comentario"))
        }

        refreshLocalTickets()
        return Result.success(commentFromJson(data))
    }

    suspend fun addEvidence(
        ticketId: String,
        description: String,
        location: String?
    ): Result<Evidence> {
        val envelope = remoteRequest {
            PanalRemoteApi.addEvidence(ticketId, description, location)
        }.getOrElse { return Result.failure(it) }

        val data = envelope.dataObject
        if (!envelope.success || data == null) {
            return Result.failure(IllegalStateException(envelope.message ?: "No se pudo guardar la evidencia"))
        }

        refreshLocalTickets()
        return Result.success(evidenceFromJson(data))
    }

    /**
     * Refresca los usuarios desde el backend y usa la caché sólo si la red
     * falla, igual que [loadTickets].
     */
    suspend fun loadUsers(
        forceRefresh: Boolean = false,
        onSource: ((fromCache: Boolean) -> Unit)? = null
    ): Result<List<User>> {
        val cached = LocalStore.loadUsers()
        val result = fetchAndCacheUsers()

        if (result.isSuccess) {
            onSource?.invoke(false)
            return result
        }

        if (!forceRefresh && cached.isNotEmpty()) {
            onSource?.invoke(true)
            return Result.success(cached)
        }

        return result
    }

    suspend fun createUser(
        fullName: String,
        username: String,
        email: String,
        role: UserRole
    ): Result<User> {
        val envelope = remoteRequest {
            PanalRemoteApi.createUser(fullName, username, email, role.name)
        }.getOrElse { return Result.failure(it) }

        val data = envelope.dataObject
        if (!envelope.success || data == null) {
            return Result.failure(IllegalStateException(envelope.message ?: "No se pudo crear el usuario"))
        }

        val created = userFromJson(data)
        cacheUser(created)
        return Result.success(created)
    }

    suspend fun setUserActive(userId: String, isActive: Boolean): Result<User> {
        val envelope = remoteRequest {
            PanalRemoteApi.setUserActive(userId, isActive)
        }.getOrElse { return Result.failure(it) }

        val data = envelope.dataObject
        if (!envelope.success || data == null) {
            return Result.failure(IllegalStateException(envelope.message ?: "No se pudo actualizar el usuario"))
        }

        val updated = userFromJson(data)
        cacheUser(updated)
        return Result.success(updated)
    }

    fun dashboardStats(): DashboardStats {
        val tickets = LocalStore.loadTickets()
        val resolved = tickets.filter { it.status == TicketStatus.RESOLVED || it.status == TicketStatus.CLOSED }

        val averageHours = if (resolved.isEmpty()) {
            0.0
        } else {
            resolved.map { (it.updatedAt - it.createdAt) / 3_600_000.0 }.average()
        }

        return DashboardStats(
            totalOpen = tickets.count { it.status == TicketStatus.OPEN },
            totalInProgress = tickets.count {
                it.status == TicketStatus.IN_PROGRESS || it.status == TicketStatus.PENDING
            },
            totalResolved = resolved.size,
            totalCritical = tickets.count { it.priority == TicketPriority.CRITICAL && !it.isClosed },
            averageResolutionHours = averageHours,
            workloadByTeam = tickets
                .filter { !it.isClosed }
                .groupingBy { it.resolverTeam }
                .eachCount()
        )
    }

    private suspend fun fetchAndCacheTickets(): Result<List<Ticket>> {
        val envelope = remoteRequest { PanalRemoteApi.fetchTickets() }
            .getOrElse { return Result.failure(it) }
        val array = envelope.dataArray

        if (!envelope.success || array == null) {
            return Result.failure(IllegalStateException(envelope.message ?: "No se pudo cargar la bandeja"))
        }

        val tickets = (0 until array.length()).mapNotNull { index ->
            array.optJSONObject(index)?.let { ticketFromJson(it) }
        }
        LocalStore.saveTickets(tickets)
        return Result.success(tickets)
    }

    private suspend fun fetchAndCacheUsers(): Result<List<User>> {
        val envelope = remoteRequest { PanalRemoteApi.fetchUsers() }
            .getOrElse { return Result.failure(it) }
        val array = envelope.dataArray

        if (!envelope.success || array == null) {
            return Result.failure(IllegalStateException(envelope.message ?: "No se pudo cargar la lista de usuarios"))
        }

        val users = (0 until array.length()).mapNotNull { index ->
            array.optJSONObject(index)?.let { userFromJson(it) }
        }
        LocalStore.saveUsers(users)
        return Result.success(users)
    }

    private suspend fun refreshLocalTickets(): Result<List<Ticket>> = fetchAndCacheTickets()

    private fun cacheTicket(ticket: Ticket) {
        val tickets = LocalStore.loadTickets().toMutableList()
        val index = tickets.indexOfFirst { it.id == ticket.id }
        if (index >= 0) {
            tickets[index] = ticket
        } else {
            tickets.add(0, ticket)
        }
        LocalStore.saveTickets(tickets)
    }

    private fun cacheUser(user: User) {
        val users = LocalStore.loadUsers().toMutableList()
        val index = users.indexOfFirst { it.id == user.id }
        if (index >= 0) {
            users[index] = user
        } else {
            users.add(user)
        }
        LocalStore.saveUsers(users)
    }
}
