package com.example.finalproject

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.finalproject.ui.theme.*
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordDetailScreen(record: Record?, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            Surface(color = PrimaryBlue) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = null, tint = Color.White)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("Record Detail", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PageBackground)
                .padding(inner)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(12.dp))

            // Patient summary card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = record?.patientName ?: "-", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Spacer(Modifier.height(4.dp))
                            Text(text = "ID: ${record?.patientId ?: "-"}", color = TextGray, fontSize = 14.sp)
                        }
                        val (bg, fg, label) = when (record?.status) {
                            RecordStatus.URGENT -> Triple(Color(0xFFFFF5F5), Color(0xFFDC2626), "Urgent")
                            RecordStatus.FOLLOW_UP -> Triple(Color(0xFFFFFBF0), Color(0xFFD97706), "Follow-up")
                            RecordStatus.RESOLVED -> Triple(Color(0xFFE8F5E9), Color(0xFF388E3C), "Resolved")
                            else -> Triple(Color(0xFFE5E7EB), TextGray, "-")
                        }
                        Surface(color = bg, shape = RoundedCornerShape(16.dp)) {
                            Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        InfoItem(icon = Icons.Filled.DateRange, label = "Assessment Date", value = record?.dateTime?.substringBefore(' ') ?: "-")
                        InfoItem(icon = Icons.Filled.Schedule, label = "Time", value = record?.dateTime?.substringAfter(' ') ?: "-")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        InfoItem(icon = Icons.Filled.Person, label = "Age / Gender", value = "${record?.age ?: 0} years / Female")
                        InfoItem(icon = Icons.Filled.Assessment, label = "Weight", value = "18.5 kg")
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Vital Signs
            SectionCard(title = "Vital Signs") { VitalSignsGrid() }

    // Assessment Details
    AssessmentDetailsSection()

            // Recorded Media（已保留下方专用模块，删除此处重复）

            // Follow-up Notes removed per request

            Spacer(Modifier.height(12.dp))

            // Bottom actions removed per request
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
            content()
        }
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun InfoItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(color = Color(0xFFE9F0FF), shape = RoundedCornerShape(16.dp)) {
            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(16.dp))
            }
        }
        Column {
            Text(label, color = TextGray, fontSize = 12.sp)
            Text(value, color = TextDark, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun VitalSignsGrid() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            VitalSignCardNew(
                title = "Heart Rate",
                value = "98",
                unit = "bpm",
                normalRange = "Normal: 80-120 bpm",
                status = VitalStatus.NORMAL,
                icon = Icons.Filled.Favorite,
                modifier = Modifier.weight(1f)
            )
            VitalSignCardNew(
                title = "Respiratory Rate",
                value = "32",
                unit = "breaths/min",
                normalRange = "Normal: 20-30 breaths/min",
                status = VitalStatus.ELEVATED,
                icon = Icons.Filled.Air,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            VitalSignCardNew(
                title = "Temperature",
                value = "37.1",
                unit = "°C",
                normalRange = "Normal: 36.5-37.5 °C",
                status = VitalStatus.NORMAL,
                icon = Icons.Filled.Thermostat,
                modifier = Modifier.weight(1f)
            )
            VitalSignCardNew(
                title = "Oxygen Saturation",
                value = "92",
                unit = "%",
                normalRange = "Normal: 95-100%",
                status = VitalStatus.LOW,
                icon = Icons.Filled.Opacity,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private enum class VitalStatus { NORMAL, ELEVATED, LOW }

@Composable
private fun VitalSignCardNew(
    title: String,
    value: String,
    unit: String,
    normalRange: String,
    status: VitalStatus,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    val (statusLabel, statusColor, statusIcon) = when (status) {
        VitalStatus.NORMAL -> Triple("Normal", Color(0xFF22C55E), Icons.Filled.ArrowForward)
        VitalStatus.ELEVATED -> Triple("Elevated", Color(0xFFF59E0B), Icons.Filled.ArrowUpward)
        VitalStatus.LOW -> Triple("Low", Color(0xFFEF4444), Icons.Filled.ArrowDownward)
    }

    Card(
        modifier = modifier.height(160.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = statusColor.copy(alpha = 0.15f), shape = RoundedCornerShape(12.dp)) {
                        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, tint = statusColor)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(statusIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(statusLabel, color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(title, color = TextDark, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(value, color = TextDark, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(4.dp))
                    Text(unit, color = TextGray, fontSize = 11.sp)
                }
                Spacer(Modifier.height(6.dp))
                Text(normalRange, color = TextGray, fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
            Box(modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(statusColor.copy(alpha = 0.9f)))
        }
    }
}

@Composable
private fun AssessmentDetailsSection() {
    // Symptoms & Findings (collapsible style)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
    ) {
        var expanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color(0xFFE9F0FF), shape = RoundedCornerShape(16.dp)) {
                        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.HealthAndSafety, contentDescription = null, tint = PrimaryBlue)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("Symptoms & Findings", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, tint = TextGray)
                }
            }
            if (expanded) {
                Divider(color = Color(0xFFF1F5F9))
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BulletRow("Persistent cough for 3 days, worse at night")
                    BulletRow("Increased work of breathing with visible chest retractions")
                    BulletRow("Wheezing detected during auscultation")
                    BulletRow("Poor feeding since yesterday")
                    BulletRow("No fever reported", icon = Icons.Filled.CheckCircle, tint = Color(0xFF22C55E))
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Spacer(Modifier.height(12.dp))

    // Diagnosis (collapsible style like reference)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
    ) {
        var expanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color(0xFFE9F0FF), shape = RoundedCornerShape(16.dp)) {
                        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Psychology, contentDescription = null, tint = PrimaryBlue)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("Diagnosis", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, tint = TextGray)
                }
            }
            if (expanded) {
                Divider(color = Color(0xFFF1F5F9))
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LabelChip("Primary", bg = Color(0xFFFDE8E8), fg = Color(0xFFB91C1C), fontSize = 11.sp)
                        Spacer(Modifier.width(8.dp))
                        Text("Acute Bronchiolitis", fontWeight = FontWeight.Bold, color = TextDark, fontSize = 14.sp)
                    }
                    Text(
                        "Viral infection of the lower respiratory tract causing inflammation and obstruction of small airways.",
                        color = TextGray,
                        fontSize = 12.sp
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LabelChip("Secondary", bg = Color(0xFFFEF3C7), fg = Color(0xFFB45309), fontSize = 11.sp)
                        Spacer(Modifier.width(8.dp))
                        Text("Moderate Respiratory Distress", fontWeight = FontWeight.Bold, color = TextDark, fontSize = 14.sp)
                    }
                    Text(
                        "Increased work of breathing with retractions and decreased oxygen saturation.",
                        color = TextGray,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))

    // Treatment Plan (collapsible with icon list)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
    ) {
        var expanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color(0xFFE9F0FF), shape = RoundedCornerShape(16.dp)) {
                        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.MedicalServices, contentDescription = null, tint = PrimaryBlue)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("Treatment Plan", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, tint = TextGray)
                }
            }
            if (expanded) {
                Divider(color = Color(0xFFF1F5F9))
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TreatmentRow(icon = Icons.Filled.Medication, title = "Salbutamol (Albuterol)", desc = "2 puffs every 4-6 hours via spacer for 3 days")
                    TreatmentRow(icon = Icons.Filled.Medication, title = "Oral Prednisolone", desc = "10mg once daily for 3 days")
                    TreatmentRow(icon = Icons.Filled.WaterDrop, title = "Nasal Saline Drops", desc = "2 drops in each nostril before feeds and sleep")
                    TreatmentRow(icon = Icons.Filled.Opacity, title = "Hydration", desc = "Encourage frequent small amounts of fluids")
                }
            }
        }
    }
    // 与下一个 Follow-up Plan 之间增加外边距
    Spacer(Modifier.height(12.dp))

    // Follow-up Plan (collapsible with icon list)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
    ) {
        var expanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color(0xFFE9F0FF), shape = RoundedCornerShape(16.dp)) {
                        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.DateRange, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("Follow-up Plan", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, tint = TextGray)
                }
            }
            if (expanded) {
                Divider(color = Color(0xFFF1F5F9))
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FollowUpRow(icon = Icons.Filled.Apartment, title = "Pediatric Clinic Follow-up", desc = "Schedule appointment within 48 hours")
                    FollowUpRow(icon = Icons.Filled.DateRange, title = "Community Health Worker Visit", desc = "Home visit tomorrow at 2:00 PM")
                    FollowUpRow(icon = Icons.Filled.Call, title = "Phone Check-in", desc = "Tonight at 8:00 PM to assess symptoms")
                    FollowUpRow(icon = Icons.Filled.Warning, title = "Warning Signs", desc = "Seek immediate care if breathing worsens, lips turn blue, or child becomes lethargic", iconTint = Color(0xFFEF4444))
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))

    // Recorded Media compact card under Follow-up Plan
    MediaCompactCard(
        title = "Recorded Media",
        thumbTitle = "Chest Examination",
        timeText = "May 26, 10:15 AM",
        duration = "0:32"
    )
}

@Composable
private fun SubSectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Color(0xFFE9F0FF), shape = RoundedCornerShape(12.dp)) {
                    Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, tint = PrimaryBlue)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
            }
            content()
        }
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun BulletRow(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Filled.Cancel, tint: Color = Color(0xFFEF4444)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = TextDark, fontSize = 13.sp)
    }
}

@Composable
private fun LabelChip(text: String, bg: Color, fg: Color, fontSize: androidx.compose.ui.unit.TextUnit = 12.sp) {
    Surface(color = bg, shape = RoundedCornerShape(12.dp)) {
        Text(text, color = fg, fontSize = fontSize, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

@Composable
private fun PlanRow(title: String, detail: String) {
    Column {
        Text(title, fontWeight = FontWeight.Bold, color = TextDark, fontSize = 13.sp)
        Text(detail, color = TextGray, fontSize = 13.sp)
    }
}

@Composable
private fun TreatmentRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, desc: String) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, color = TextDark, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.padding(start = 26.dp)) {
            Text(desc, color = TextGray, fontSize = 12.sp)
        }
    }
}

@Composable
private fun FollowUpRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String,
    iconTint: Color = PrimaryBlue
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, color = TextDark, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.padding(start = 26.dp)) {
            Text(desc, color = TextGray, fontSize = 12.sp)
        }
    }
}

@Composable
private fun RecordedMediaSection() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Recorded Media", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
            TextButton(onClick = { /* view all */ }) { Text("View All", color = PrimaryBlue) }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MediaThumb(title = "Chest Examination", duration = "0:32", modifier = Modifier.weight(1f))
            MediaThumb(title = "Lung Sounds", duration = "0:15", modifier = Modifier.weight(1f))
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(modifier = Modifier.weight(1f), onClick = { /* download */ }) {
                Icon(Icons.Filled.Download, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Download Report")
            }
            OutlinedButton(modifier = Modifier.weight(1f), onClick = { /* share */ }) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Share with Provider")
            }
        }
    }
}

@Composable
private fun MediaCompactCard(
    title: String,
    thumbTitle: String,
    timeText: String,
    duration: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = TextDark, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Box(Modifier.fillMaxSize()) {
                    // 缩略图背景使用 drawable/detail.png
                    Image(
                        painter = painterResource(id = R.drawable.detail),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    // 中央播放按钮
                    Surface(color = Color.White.copy(alpha = 0.7f), shape = RoundedCornerShape(999.dp), modifier = Modifier
                        .size(40.dp)
                        .align(Alignment.Center)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = PrimaryBlue)
                        }
                    }
                    // 右下角时长
                    Surface(color = Color.Black.copy(alpha = 0.6f), shape = RoundedCornerShape(topStart = 8.dp), modifier = Modifier
                        .align(Alignment.BottomEnd)) {
                        Text(duration, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(thumbTitle, color = TextDark, fontSize = 14.sp)
            Text(timeText, color = TextGray, fontSize = 12.sp)
        }
    }
}

@Composable
private fun MediaThumb(title: String, duration: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
                Surface(color = Color.Black.copy(alpha = 0.4f), shape = RoundedCornerShape(topStart = 8.dp)) {
                    Text(duration, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(title, color = TextGray, fontSize = 12.sp)
    }
}

@Composable
private fun FollowUpNotesSection() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NoteCard(
            author = "Dr. Sarah Williams",
            role = "Pediatrician",
            time = "Today, 11:45 AM",
            text = "Patient shows signs of acute bronchiolitis. Prescribed bronchodilator therapy and oral steroids. Oxygen saturation needs close monitoring. Follow-up in 48 hours to assess improvement."
        )
        NoteCard(
            author = "Nurse Robert Chen",
            role = "Community Health Worker",
            time = "Today, 10:30 AM",
            text = "Initial assessment completed. Patient has increased work of breathing with audible wheezing. Parents report poor sleep last night due to coughing. Caregiver educated on proper use of inhaler with spacer."
        )

        // New note composer (simple)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Add New Note", fontWeight = FontWeight.Bold, color = TextDark)
                OutlinedTextField(value = "", onValueChange = {}, placeholder = { Text("Type your notes here...") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { /* save note */ }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue), modifier = Modifier.align(Alignment.End)) {
                    Text("Save Note", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun NoteCard(author: String, role: String, time: String, text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(author, fontWeight = FontWeight.Bold, color = TextDark)
                    Text(role, color = TextGray, fontSize = 12.sp)
                }
                Text(time, color = TextGray, fontSize = 12.sp)
            }
            Text(text, color = TextDark, fontSize = 13.sp)
        }
    }
}


