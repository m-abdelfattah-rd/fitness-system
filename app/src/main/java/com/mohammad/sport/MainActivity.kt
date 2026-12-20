package com.mohammad.sport

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mohammad.sport.data.AutoBackupScheduler
import com.mohammad.sport.ui.AppRoot
import com.mohammad.sport.ui.AppViewModel
import com.mohammad.sport.ui.SportTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // جدولة النسخة الاحتياطية الأسبوعية: النداء متكرر بأمان (getPendingJob guard).
        AutoBackupScheduler.schedule(applicationContext)
        setContent {
            SportTheme {
                val vm: AppViewModel = viewModel()
                AppRoot(vm)
            }
        }
    }
}
