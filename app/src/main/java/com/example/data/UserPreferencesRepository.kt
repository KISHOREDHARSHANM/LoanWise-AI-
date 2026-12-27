package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ml.ModelType
import com.example.ml.TrainingConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.loanWiseDataStore: DataStore<Preferences> by preferencesDataStore(name = "loanwise_prefs")

data class UserPreferences(
    val defaultModel: ModelType = ModelType.LOGISTIC_REGRESSION,
    val darkModeEnabled: Boolean = false,
    val datasetSize: Int = 600,
    val testSplitRatio: Double = 0.20,
    val dtMaxDepth: Int = 5,
    val lrL2Penalty: Double = 0.15,
    val showEducationalBanner: Boolean = true
) {
    fun toTrainingConfig(): TrainingConfig = TrainingConfig(
        datasetSize = datasetSize,
        testSplitRatio = testSplitRatio,
        dtMaxDepth = dtMaxDepth,
        lrL2Penalty = lrL2Penalty
    )
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val DEFAULT_MODEL = stringPreferencesKey("default_model")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val DATASET_SIZE = intPreferencesKey("dataset_size")
        val TEST_SPLIT = doublePreferencesKey("test_split")
        val DT_MAX_DEPTH = intPreferencesKey("dt_max_depth")
        val LR_L2_PENALTY = doublePreferencesKey("lr_l2_penalty")
        val SHOW_BANNER = booleanPreferencesKey("show_banner")
    }

    val preferences: Flow<UserPreferences> = context.loanWiseDataStore.data.map { prefs ->
        UserPreferences(
            defaultModel = ModelType.fromNameOrDefault(prefs[Keys.DEFAULT_MODEL]),
            darkModeEnabled = prefs[Keys.DARK_MODE] ?: false,
            datasetSize = (prefs[Keys.DATASET_SIZE] ?: 600).coerceIn(200, 1200),
            testSplitRatio = (prefs[Keys.TEST_SPLIT] ?: 0.20).coerceIn(0.15, 0.35),
            dtMaxDepth = (prefs[Keys.DT_MAX_DEPTH] ?: 5).coerceIn(2, 8),
            lrL2Penalty = (prefs[Keys.LR_L2_PENALTY] ?: 0.15).coerceIn(0.01, 2.0),
            showEducationalBanner = prefs[Keys.SHOW_BANNER] ?: true
        )
    }

    suspend fun setDefaultModel(modelType: ModelType) {
        context.loanWiseDataStore.edit { it[Keys.DEFAULT_MODEL] = modelType.name }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.loanWiseDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun updateTrainingConfig(
        datasetSize: Int,
        testSplitRatio: Double,
        dtMaxDepth: Int,
        lrL2Penalty: Double
    ) {
        context.loanWiseDataStore.edit {
            it[Keys.DATASET_SIZE] = datasetSize.coerceIn(200, 1200)
            it[Keys.TEST_SPLIT] = testSplitRatio.coerceIn(0.15, 0.35)
            it[Keys.DT_MAX_DEPTH] = dtMaxDepth.coerceIn(2, 8)
            it[Keys.LR_L2_PENALTY] = lrL2Penalty.coerceIn(0.01, 2.0)
        }
    }

    suspend fun resetDefaults() {
        context.loanWiseDataStore.edit { it.clear() }
    }
}
