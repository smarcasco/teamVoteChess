package org.sergiomc.chess.di

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.sergiomc.chess.data.repository.ChessRepositoryImpl
import org.sergiomc.chess.data.repository.EloRepositoryImpl
import org.sergiomc.chess.data.repository.PositionRepositoryImpl
import org.sergiomc.chess.data.repository.SettingsRepositoryImpl
import org.sergiomc.chess.data.repository.TeamRepositoryImpl
import org.sergiomc.chess.data.repository.UserRepositoryImpl
import org.sergiomc.chess.domain.repository.ChessRepository
import org.sergiomc.chess.domain.repository.EloRepository
import org.sergiomc.chess.domain.repository.PositionRepository
import org.sergiomc.chess.domain.repository.SettingsRepository
import org.sergiomc.chess.domain.repository.TeamRepository
import org.sergiomc.chess.domain.repository.UserRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    @Singleton
    abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository

    @Binds
    @Singleton
    abstract fun bindChessRepository(impl: ChessRepositoryImpl): ChessRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindTeamRepository(impl: TeamRepositoryImpl): TeamRepository

    @Binds
    @Singleton
    abstract fun bindEloRepository(impl: EloRepositoryImpl): EloRepository

    @Binds
    @Singleton
    abstract fun bindPositionRepository(impl: PositionRepositoryImpl): PositionRepository

    companion object {
        @Provides
        @Singleton
        fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

        @Provides
        @Singleton
        fun provideFirebaseFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

        @Provides
        @Singleton
        fun provideFirebaseFunctions(): FirebaseFunctions = FirebaseFunctions.getInstance("europe-west1")
    }
}
