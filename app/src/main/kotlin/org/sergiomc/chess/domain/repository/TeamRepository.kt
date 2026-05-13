package org.sergiomc.chess.domain.repository

import kotlinx.coroutines.flow.Flow
import org.sergiomc.chess.domain.model.Team
import org.sergiomc.chess.domain.model.TeamChatMessage
import org.sergiomc.chess.domain.model.TeamMember
import org.sergiomc.chess.domain.model.TeamRequest

import org.sergiomc.chess.domain.model.TeamInvitationSent

interface TeamRepository {
    fun getMyTeams(userId: String): Flow<List<Team>>
    fun getPublicTeams(): Flow<List<Team>>
    suspend fun createTeam(name: String, isPublic: Boolean, creatorId: String, creatorName: String, creatorLastName: String, creatorEmail: String): Result<String>
    suspend fun joinTeam(teamId: String, userId: String, name: String, lastName: String, email: String): Result<Unit>
    suspend fun leaveTeam(teamId: String, userId: String): Result<Unit>
    suspend fun deleteTeam(teamId: String): Result<Unit>
    fun getTeamMembers(teamId: String): Flow<List<TeamMember>>
    fun getTeamRequests(teamId: String): Flow<List<TeamRequest>>
    suspend fun approveRequest(teamId: String, request: TeamRequest): Result<Unit>
    suspend fun rejectRequest(teamId: String, userId: String): Result<Unit>
    suspend fun addMemberToPrivateTeam(teamId: String, userId: String, name: String, lastName: String, email: String): Result<Unit>
    suspend fun inviteUserToTeam(teamId: String, userId: String, name: String, lastName: String, email: String, creatorId: String): Result<Unit>
    fun getSentInvitations(creatorId: String): Flow<List<TeamInvitationSent>>
    suspend fun cancelInvitation(teamId: String, userId: String): Result<Unit>
    fun getTeamInvitations(userId: String): Flow<List<Team>>
    suspend fun acceptInvitation(teamId: String, userId: String, name: String, lastName: String, email: String): Result<Unit>
    suspend fun rejectInvitation(teamId: String, userId: String): Result<Unit>
    suspend fun getTeamById(teamId: String): Result<Team>
    fun getTeamMessages(teamId: String): Flow<List<TeamChatMessage>>
    suspend fun sendTeamMessage(teamId: String, userId: String, userName: String, message: String): Result<Unit>
}
