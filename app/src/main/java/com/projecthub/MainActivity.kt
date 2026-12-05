package com.projecthub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.projecthub.ui.JoinDialog
import com.projecthub.ui.LocalStrings
import com.projecthub.ui.ProjectDetailScreen
import com.projecthub.ui.ProjectDialog
import com.projecthub.ui.ProjectHubTheme
import com.projecthub.ui.ProjectListScreen
import com.projecthub.ui.SplashScreen
import com.projecthub.ui.Strings

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ProjectHubTheme { App() }
        }
    }
}

@Composable
fun App(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val french by vm.french.collectAsStateWithLifecycle()
    val strings = remember(french) { Strings(french) }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var showNew by remember { mutableStateOf(false) }
    var showJoin by remember { mutableStateOf(false) }

    val project = state.projects.firstOrNull { it.id == openId }
    BackHandler(enabled = project != null && !showSplash) { openId = null }

    CompositionLocalProvider(LocalStrings provides strings) {
        Crossfade(targetState = showSplash, animationSpec = tween(600), label = "splash") { splash ->
            if (splash) {
                SplashScreen(onDone = { showSplash = false })
            } else {
                if (project == null) {
                    ProjectListScreen(
                        state = state,
                        french = french,
                        onLanguage = vm::setFrench,
                        onJoin = { showJoin = true },
                        onOpen = { openId = it },
                        onNew = { showNew = true }
                    )
                } else {
                    ProjectDetailScreen(
                        project = project,
                        phases = state.phases.filter { it.projectId == project.id },
                        tasks = state.tasks.filter { it.projectId == project.id },
                        risks = state.risks.filter { it.projectId == project.id },
                        syncing = state.syncing.contains(project.id),
                        vm = vm,
                        onBack = { openId = null }
                    )
                }

                if (showNew) {
                    ProjectDialog(
                        initial = null,
                        onDismiss = { showNew = false },
                        onSave = { vm.createProject(it, french); showNew = false }
                    )
                }
                if (showJoin) {
                    JoinDialog(
                        available = vm.syncAvailable,
                        onDismiss = { showJoin = false },
                        onJoin = { vm.join(it) }
                    )
                }
            }
        }
    }
}
