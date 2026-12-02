package com.ibra.downloader.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.ibra.downloader.R
import com.ibra.downloader.ui.theme.NeonColors
import com.ibra.downloader.util.AudioSynthesizer
import com.ibra.downloader.util.NeonCanvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.BugReport

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val audioSynthesizer = remember { AudioSynthesizer() }
    val soundEnabled = remember { mutableStateOf(true) }
    val notificationsEnabled = remember { mutableStateOf(true) }
    val maxConcurrent = remember { mutableStateOf(3) }
    val downloadPath = remember { mutableStateOf("Download/IBRA_Downloader") }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Top
    ) {
        // Neon background
        Box(modifier = Modifier.fillMaxSize()) {
            NeonCanvas(modifier = Modifier.fillMaxSize())
        }

        // Top App Bar
        TopAppBar(
            title = { Text("الإعدادات", fontWeight = FontWeight.Bold, color = NeonColors.Cyan) },
            navigationIcon = {
                androidx.compose.material3.IconButton(onClick = {
                    if (soundEnabled.value) audioSynthesizer.playClick()
                    onBack()
                }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = NeonColors.Cyan)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = NeonColors.Dark.copy(alpha = 0.9f),
                titleContentColor = NeonColors.Cyan,
                navigationIconContentColor = NeonColors.Cyan
            )
        )

        // Settings List
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Audio Section
            SettingsSection(title = "الأصوات والمؤثرات", icon = Icons.Default.VolumeUp) {
                SettingsRow(
                    title = "أصوات تفاعلية",
                    subtitle = "أصوات النقر، التنبيهات، والاحتفال عند اكتمال التحميل",
                    icon = Icons.Default.VolumeUp,
                    trailing = {
                        Switch(
                            checked = soundEnabled.value,
                            onCheckedChange = { soundEnabled.value = it },
                            colors = androidx.compose.material3.SwitchDefaults.colors(
                                checkedThumbColor = NeonColors.Cyan,
                                checkedTrackColor = NeonColors.Cyan.copy(alpha = 0.5f),
                                uncheckedThumbColor = NeonColors.Muted,
                                uncheckedTrackColor = NeonColors.DividerNeon
                            )
                        )
                    }
                )
            }

            // Notifications Section
            SettingsSection(title = "الإشعارات", icon = Icons.Default.Notifications) {
                SettingsRow(
                    title = "إشعارات حية",
                    subtitle = "عرض تقدم التحميلات في شريط الإشعارات",
                    icon = Icons.Default.Notifications,
                    trailing = {
                        Switch(
                            checked = notificationsEnabled.value,
                            onCheckedChange = { notificationsEnabled.value = it },
                            colors = androidx.compose.material3.SwitchDefaults.colors(
                                checkedThumbColor = NeonColors.Green,
                                checkedTrackColor = NeonColors.Green.copy(alpha = 0.5f),
                                uncheckedThumbColor = NeonColors.Muted,
                                uncheckedTrackColor = NeonColors.DividerNeon
                            )
                        )
                    }
                )
            }

            // Download Settings Section
            SettingsSection(title = "التحميلات", icon = Icons.Default.Folder) {
                SettingsRow(
                    title = "مسار التحميل",
                    subtitle = downloadPath.value,
                    icon = Icons.Default.Folder,
                    trailing = {
                        Text("غير قابل للتغيير", fontSize = 12.sp, color = NeonColors.Muted)
                    }
                )

                SettingsRow(
                    title = "أقصى تحميلات متزامنة",
                    subtitle = "عدد التحميلات التي تعمل في نفس الوقت (1-5)",
                    icon = Icons.Default.Speed,
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = {
                                if (maxConcurrent.value > 1) {
                                    maxConcurrent.value--
                                    if (soundEnabled.value) audioSynthesizer.playClick()
                                }
                            }) {
                                Icon(Icons.Default.Remove, contentDescription = "تقليل", tint = NeonColors.Cyan, size = 20.dp)
                            }
                            Text("${maxConcurrent.value}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = NeonColors.White, modifier = Modifier.padding(horizontal = 16.dp))
                            IconButton(onClick = {
                                if (maxConcurrent.value < 5) {
                                    maxConcurrent.value++
                                    if (soundEnabled.value) audioSynthesizer.playClick()
                                }
                            }) {
                                Icon(Icons.Default.Add, contentDescription = "زيادة", tint = NeonColors.Cyan, size = 20.dp)
                            }
                        }
                    }
                )
            }

            // About Section
            SettingsSection(title = "حول التطبيق", icon = Icons.Default.Info) {
                SettingsRow(
                    title = "IBRA-DOWNLOADER PRO",
                    subtitle = "الإصدار 2.0 PRO Edition",
                    icon = Icons.Default.Info,
                    trailing = {}
                )

                SettingsRow(
                    title = "المطور",
                    subtitle = "إبراهيم الوزاني (EL-OUAZZANI BRAHIM)",
                    icon = Icons.Default.Person,
                    trailing = {}
                )

                SettingsRow(
                    title = "الترخيص",
                    subtitle = "نسخة خاصة مطورة بالكامل",
                    icon = Icons.Default.Badge,
                    trailing = {}
                )

                SettingsRow(
                    title = "المميزات",
                    subtitle = "محرك تحميل شامل (1500+ موقع) • طابور 10 تحميلات • إشعارات حية • واجهة نيون 60fps",
                    icon = Icons.Default.Star,
                    trailing = {}
                )
            }

            // Debug Section
            SettingsSection(title = "مطور", icon = Icons.Default.BugReport) {
                SettingsRow(
                    title = "مسح قاعدة البيانات",
                    subtitle = "حذف جميع بيانات التحميلات (لا يحذف الملفات)",
                    icon = Icons.Default.Delete,
                    trailing = {
                        androidx.compose.material3.Button(
                            onClick = {
                                if (soundEnabled.value) audioSynthesizer.playClick()
                                // TODO: Implement clear database
                            },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = NeonColors.Red.copy(alpha = 0.2f),
                                contentColor = NeonColors.Red
                            )
                        ) {
                            Text("مسح", fontSize = 12.sp)
                        }
                    }
                )

                SettingsRow(
                    title = "اختبار الأصوات",
                    subtitle = "تشغيل جميع المؤثرات الصوتية",
                    icon = Icons.Default.VolumeUp,
                    trailing = {
                        androidx.compose.material3.Button(
                            onClick = {
                                audioSynthesizer.playClick()
                                kotlinx.coroutines.GlobalScope.launch {
                                    kotlinx.coroutines.delay(200)
                                    audioSynthesizer.playSuccess()
                                    kotlinx.coroutines.delay(200)
                                    audioSynthesizer.playError()
                                    kotlinx.coroutines.delay(200)
                                    audioSynthesizer.playCelebration()
                                }
                            },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = NeonColors.Pink.copy(alpha = 0.2f),
                                contentColor = NeonColors.Pink
                            )
                        ) {
                            Text("اختبار", fontSize = 12.sp)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun SettingsSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // Section header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = "", tint = NeonColors.Cyan, size = 20.dp)
            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(8.dp))
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = NeonColors.Cyan)
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.CardDefaults.cardColors(
                containerColor = NeonColors.SurfaceCard.copy(alpha = 0.9f)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            content()
        }
    }
}

@Composable
fun SettingsRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(NeonColors.Cyan.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
            ) {
                Icon(icon, contentDescription = "", tint = NeonColors.Cyan, modifier = Modifier.align(Alignment.Center))
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = NeonColors.White)
                Text(subtitle, fontSize = 12.sp, color = NeonColors.Muted, maxLines = 2, overflow = androidx.compose.ui.text.TextOverflow.Ellipsis)
            }
        }

        trailing()
    }
}

// Missing import
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Delete