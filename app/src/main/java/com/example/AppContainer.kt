package com.example

import android.content.Context
import com.example.ai.AiRepository
import com.example.ai.AiResponseParser
import com.example.ai.AiResponseValidator
import com.example.ai.FirebaseAiRepository
import com.example.auth.AuthRepository
import com.example.data.local.database.AdaptifyDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.RoutineRepository
import com.example.domain.usecase.RoutineBalanceChecker
import com.example.domain.usecase.RoutineDnaAnalyzer
import com.example.firebase.AdaptifyFirestoreRepository
import com.example.notifications.RoutineReminderScheduler
import com.example.notifications.RoutineTimerManager
import com.google.firebase.firestore.FirebaseFirestore

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AdaptifyDatabase by lazy { AdaptifyDatabase.getInstance(appContext) }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }

    val routineRepository: RoutineRepository by lazy {
        RoutineRepository(
            userProfileDao = database.userProfileDao(),
            routineDao = database.routineDao(),
            completionDao = database.completionDao(),
            adjustmentHistoryDao = database.adjustmentHistoryDao(),
            experimentDao = database.experimentDao(),
            realityCheckDao = database.realityCheckDao()
        )
    }

    val firestoreRepository: AdaptifyFirestoreRepository by lazy {
        val db = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
        AdaptifyFirestoreRepository(db)
    }

    val routineTimerManager: RoutineTimerManager by lazy { RoutineTimerManager.getInstance(appContext) }

    val authRepository: AuthRepository by lazy {
        AuthRepository(
            context = appContext,
            routineRepository = routineRepository,
            preferencesRepository = preferencesRepository,
            firestoreRepository = firestoreRepository,
            timerManager = routineTimerManager
        )
    }

    val aiRepository: AiRepository by lazy {
        FirebaseAiRepository(
            parser = AiResponseParser(),
            validator = AiResponseValidator()
        )
    }

    val balanceChecker: RoutineBalanceChecker by lazy { RoutineBalanceChecker() }
    val dnaAnalyzer: RoutineDnaAnalyzer by lazy { RoutineDnaAnalyzer() }
    val reminderScheduler: RoutineReminderScheduler by lazy { RoutineReminderScheduler(appContext) }
}
