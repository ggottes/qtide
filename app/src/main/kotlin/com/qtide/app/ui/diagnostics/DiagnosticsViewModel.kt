package com.qtide.app.ui.diagnostics

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qtide.core.model.Service
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/**
 * Keeps diagnostics results, run-all progress and resolved track IDs across configuration
 * changes; the run jobs live in [viewModelScope] and are cancelled when the screen leaves
 * the back stack.
 */
internal class DiagnosticsViewModel(app: Application) : AndroidViewModel(app) {
    val results = mutableStateListOf<String>()

    var runningTest by mutableStateOf<DiagTest?>(null)
        private set
    var runAllActive by mutableStateOf(false)
        private set
    var runAllDone by mutableIntStateOf(0)
        private set
    var runAllTotal by mutableIntStateOf(0)
        private set
    var trackIds by mutableStateOf<Map<Service, String>>(emptyMap())
        private set

    private var runAllJob: Job? = null

    fun runSingle(test: DiagTest, base: String, running: Boolean) {
        if (!running || runningTest != null || runAllActive) return
        runningTest = test
        viewModelScope.launch {
            try {
                val outcome = executeTest(getApplication(), test, base, trackIds)
                trackIds = trackIds + outcome.trackIds
                results.addAll(outcome.lines)
            } finally {
                runningTest = null
            }
        }
    }

    fun startRunAll(base: String, running: Boolean) {
        if (runAllActive || runningTest != null || !running) return
        val order = DiagSource.entries.flatMap { it.tests }
        runAllActive = true
        runAllTotal = order.size
        runAllDone = 0
        runAllJob = viewModelScope.launch {
            try {
                for (test in order) {
                    ensureActive()
                    runningTest = test
                    val outcome = executeTest(getApplication(), test, base, trackIds)
                    trackIds = trackIds + outcome.trackIds
                    results.addAll(outcome.lines)
                    runAllDone += 1
                }
            } finally {
                runningTest = null
                runAllActive = false
                runAllJob = null
                runAllDone = 0
                runAllTotal = 0
            }
        }
    }

    /** Second tap cancels the running suite; the job's finally block resets the button state. */
    fun toggleRunAll(base: String, running: Boolean) {
        if (runAllActive) {
            runAllJob?.cancel()
        } else {
            startRunAll(base, running)
        }
    }

    fun clearResults() {
        results.clear()
    }
}
