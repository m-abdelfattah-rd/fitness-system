package com.mohammad.sport.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * SettingsScreen — بورته من SparkyFitnessMobile/src/screens/AppSettingsScreen.tsx
 * (سطر `screen` في docs/swarm/PORT-MAP.tsv).
 *
 * إعدادات التطبيق. الشاشة عرض بس: كل مفتاح بيرجع للـViewModel، ومفيش أي
 * إعداد بيتحفظ هنا. النسخ الاحتياطي والتصدير بيتمّوا بره الشاشة.
 */
@Composable
fun SettingsScreen(
    airplaneOnly: Boolean,
    showArabicNames: Boolean,
    onAirplaneOnlyChange: (Boolean) -> Unit,
    onShowArabicNamesChange: (Boolean) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    appVersion: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("settings-screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "الإعدادات",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        SettingsGroup(title = "البيانات") {
            SettingSwitch(
                title = "أسماء عربية للأكل",
                subtitle = "يعرض الاسم العربي الأول في البحث",
                checked = showArabicNames,
                onCheckedChange = onShowArabicNamesChange,
                testTag = "settings-arabic-names"
            )
            SettingSwitch(
                title = "وضع الطيران",
                subtitle = "يشتغل التطبيق من غير شبكة خالص",
                checked = airplaneOnly,
                onCheckedChange = onAirplaneOnlyChange,
                testTag = "settings-airplane"
            )
        }

        SettingsGroup(title = "النسخ الاحتياطي") {
            SettingRow(
                title = "تصدير نسخة",
                subtitle = "ملف JSON فيه البروفايل والأكل والأوزان",
                onClick = onExportBackup,
                testTag = "settings-export"
            )
            SettingRow(
                title = "استيراد نسخة",
                subtitle = "بيستبدل البيانات الحالية بالنسخة المختارة",
                onClick = onImportBackup,
                testTag = "settings-import"
            )
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "الإصدار $appVersion",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.testTag("settings-version")
        )
        Text(
            text = "كل البيانات محلية على الجهاز. مفيش سيرفر ومفيش حساب.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag)
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall)
    }
}
