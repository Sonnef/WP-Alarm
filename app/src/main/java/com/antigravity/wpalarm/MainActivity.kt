package com.antigravity.wpalarm

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.antigravity.wpalarm.ui.edit.AlarmEditScreen
import com.antigravity.wpalarm.ui.home.HomeScreen
import com.antigravity.wpalarm.ui.theme.WPAlarmTheme

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Android 13以降: 通知権限をリクエスト
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            WPAlarmTheme {
                val navController = rememberNavController()

                // 正確なアラーム権限チェック（Android 12以降）
                var showAlarmPermissionDialog by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val alarmManager = getSystemService(android.app.AlarmManager::class.java)
                        if (!alarmManager.canScheduleExactAlarms()) {
                            showAlarmPermissionDialog = true
                        }
                    }
                }

                if (showAlarmPermissionDialog) {
                    AlertDialog(
                        onDismissRequest = { showAlarmPermissionDialog = false },
                        title = { Text("権限が必要です") },
                        text = { Text("正確な時刻にアラームを鳴らすには「正確なアラームのスケジュール設定」権限が必要です。") },
                        confirmButton = {
                            TextButton(onClick = {
                                showAlarmPermissionDialog = false
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:$packageName")
                                        }
                                    )
                                }
                            }) { Text("設定を開く") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showAlarmPermissionDialog = false }) {
                                Text("後で")
                            }
                        }
                    )
                }

                Scaffold(
                    topBar = {
                        @OptIn(ExperimentalMaterial3Api::class)
                        TopAppBar(title = { Text("WP Alarm") })
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "home",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable("home") {
                            HomeScreen(
                                onAddAlarm = { navController.navigate("edit/-1") },
                                onEditAlarm = { id -> navController.navigate("edit/$id") }
                            )
                        }
                        composable(
                            route = "edit/{alarmId}",
                            arguments = listOf(navArgument("alarmId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val alarmId = backStackEntry.arguments?.getInt("alarmId") ?: -1
                            AlarmEditScreen(
                                alarmId = alarmId,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
