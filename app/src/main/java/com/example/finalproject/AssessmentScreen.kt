package com.example.finalproject

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.ui.draw.shadow
import androidx.compose.material.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex

import com.example.finalproject.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssessmentScreen(
    onContinueToVideo: () -> Unit = {}
) {
    var childName by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var patientId by remember { mutableStateOf("") }
    var caregiverName by remember { mutableStateOf("") }
    var relationship by remember { mutableStateOf("") }
    var contactNumber by remember { mutableStateOf("") }
    var symptomDuration by remember { mutableStateOf("") }
    
    // 症状选择状态
    var cough by remember { mutableStateOf(false) }
    var fever by remember { mutableStateOf(false) }
    var difficultyBreathing by remember { mutableStateOf(false) }
    var wheezing by remember { mutableStateOf(false) }
    var poorFeeding by remember { mutableStateOf(false) }
    var lethargy by remember { mutableStateOf(false) }
    
    // 下拉菜单展开状态
    var genderExpanded by remember { mutableStateOf(false) }
    var relationshipExpanded by remember { mutableStateOf(false) }
    var durationExpanded by remember { mutableStateOf(false) }
    
    val focusManager = LocalFocusManager.current
    
    Scaffold(
        topBar = { AssessmentAppBar() }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PageBackground)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            // 进度条
            ProgressIndicator()

            Spacer(modifier = Modifier.height(0.dp))
            
            // 表单内容
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        // 点击表单区域外部关闭所有下拉框
                        genderExpanded = false
                        relationshipExpanded = false
                        durationExpanded = false
                    },
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Basic Information 卡片
                BasicInformationCard(
                    childName = childName,
                    onChildNameChange = { childName = it },
                    age = age,
                    onAgeChange = { age = it },
                    gender = gender,
                    onGenderChange = { gender = it },
                    genderExpanded = genderExpanded,
                    onGenderExpandedChange = { genderExpanded = it },
                    patientId = patientId,
                    onPatientIdChange = { patientId = it }
                )
                
                // Caregiver Information 卡片
                CaregiverInformationCard(
                    caregiverName = caregiverName,
                    onCaregiverNameChange = { caregiverName = it },
                    relationship = relationship,
                    onRelationshipChange = { relationship = it },
                    relationshipExpanded = relationshipExpanded,
                    onRelationshipExpandedChange = { relationshipExpanded = it },
                    contactNumber = contactNumber,
                    onContactNumberChange = { contactNumber = it }
                )
                
                // Current Symptoms 卡片
                CurrentSymptomsCard(
                    cough = cough,
                    onCoughChange = { cough = it },
                    fever = fever,
                    onFeverChange = { fever = it },
                    difficultyBreathing = difficultyBreathing,
                    onDifficultyBreathingChange = { difficultyBreathing = it },
                    wheezing = wheezing,
                    onWheezingChange = { wheezing = it },
                    poorFeeding = poorFeeding,
                    onPoorFeedingChange = { poorFeeding = it },
                    lethargy = lethargy,
                    onLethargyChange = { lethargy = it },
                    symptomDuration = symptomDuration,
                    onSymptomDurationChange = { symptomDuration = it },
                    durationExpanded = durationExpanded,
                    onDurationExpandedChange = { durationExpanded = it }
                )
                
                // 按钮区域
                BottomButtons(
                    onCancel = { /* 取消操作 */ },
                    onContinue = onContinueToVideo
                )

            }
        }
    }
}

@Composable
fun ProgressIndicator() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val labels = listOf("Info", "Video", "Results")
            val currentStep = 1 // 当前在第1步
            
            repeat(3) { index ->
                val step = index + 1
                StepCircle(
                    step = step,
                    label = labels[index],
                    isActive = currentStep == step,
                    isCompleted = step < currentStep
                )
                if (step != 3) {
                    StepConnector(isActive = step < currentStep)
                }
            }
        }
    }
}

@Composable
fun StepCircle(
    step: Int,
    label: String,
    isActive: Boolean,
    isCompleted: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(
                    color = if (isActive) PrimaryBlue else Color(0xFFE0E0E0),
                    shape = androidx.compose.foundation.shape.CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = step.toString(),
                color = if (isActive) Color.White else TextGray,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
        
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (isActive) PrimaryBlue else TextGray,
            fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal
        )
    }
}

@Composable
fun StepConnector(isActive: Boolean) {
    Box(
        modifier = Modifier
            .width(40.dp)
            .height(2.dp)
            .background(
                color = if (isActive) PrimaryBlue else Color(0xFFE0E0E0),
                shape = RoundedCornerShape(1.dp)
            )
    )
}

@Composable
fun BasicInformationCard(
    childName: String,
    onChildNameChange: (String) -> Unit,
    age: String,
    onAgeChange: (String) -> Unit,
    gender: String,
    onGenderChange: (String) -> Unit,
    genderExpanded: Boolean,
    onGenderExpandedChange: (Boolean) -> Unit,
    patientId: String,
    onPatientIdChange: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Basic Information",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            
            // Child's Full Name
            OutlinedTextField(
                value = childName,
                onValueChange = onChildNameChange,
                label = { Text("Child's Full Name") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryBlue,
                    unfocusedBorderColor = BorderGray,
                    focusedLabelColor = PrimaryBlue,
                    unfocusedLabelColor = TextGray
                )
            )
            
            // Age and Gender Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Age
                OutlinedTextField(
                    value = age,
                    onValueChange = onAgeChange,
                    label = { Text("Age") },
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryBlue,
                        unfocusedBorderColor = BorderGray,
                        focusedLabelColor = PrimaryBlue,
                        unfocusedLabelColor = TextGray
                    )
                )
                
                // Gender Dropdown
                ModernDropdown(
                    value = gender,
                    onValueChange = onGenderChange,
                    label = "Gender",
                    placeholder = "gender",
                    options = listOf("Male", "Female", "Other"),
                    expanded = genderExpanded,
                    onExpandedChange = onGenderExpandedChange,
                    modifier = Modifier.weight(1f)
                )
            }
            
            // Patient ID (Optional)
            OutlinedTextField(
                value = patientId,
                onValueChange = onPatientIdChange,
                label = { Text("Patient ID (Optional)") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryBlue,
                    unfocusedBorderColor = BorderGray,
                    focusedLabelColor = PrimaryBlue,
                    unfocusedLabelColor = TextGray
                )
            )
        }
    }
}

@Composable
fun CaregiverInformationCard(
    caregiverName: String,
    onCaregiverNameChange: (String) -> Unit,
    relationship: String,
    onRelationshipChange: (String) -> Unit,
    relationshipExpanded: Boolean,
    onRelationshipExpandedChange: (Boolean) -> Unit,
    contactNumber: String,
    onContactNumberChange: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Caregiver Information",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            
            // Caregiver's Name
            OutlinedTextField(
                value = caregiverName,
                onValueChange = onCaregiverNameChange,
                label = { Text("Caregiver's Name") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryBlue,
                    unfocusedBorderColor = BorderGray,
                    focusedLabelColor = PrimaryBlue,
                    unfocusedLabelColor = TextGray
                )
            )
            
            // Relationship Dropdown
            ModernDropdown(
                value = relationship,
                onValueChange = onRelationshipChange,
                label = "Relationship to Child",
                placeholder = "Select relationship",
                options = listOf(
                    "Mother",
                    "Father",
                    "Step-parent",
                    "Grandparent",
                    "Legal guardian",
                    "Sibling",
                    "Other relative",
                    "Non-relative caregiver",
                    "Other"
                ),
                expanded = relationshipExpanded,
                onExpandedChange = onRelationshipExpandedChange,
                modifier = Modifier.fillMaxWidth()
            )
            
            // Contact Number
            OutlinedTextField(
                value = contactNumber,
                onValueChange = onContactNumberChange,
                label = { Text("Contact Number") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryBlue,
                    unfocusedBorderColor = BorderGray,
                    focusedLabelColor = PrimaryBlue,
                    unfocusedLabelColor = TextGray
                )
            )
        }
    }
}

@Composable
fun CurrentSymptomsCard(
    cough: Boolean,
    onCoughChange: (Boolean) -> Unit,
    fever: Boolean,
    onFeverChange: (Boolean) -> Unit,
    difficultyBreathing: Boolean,
    onDifficultyBreathingChange: (Boolean) -> Unit,
    wheezing: Boolean,
    onWheezingChange: (Boolean) -> Unit,
    poorFeeding: Boolean,
    onPoorFeedingChange: (Boolean) -> Unit,
    lethargy: Boolean,
    onLethargyChange: (Boolean) -> Unit,
    symptomDuration: String,
    onSymptomDurationChange: (String) -> Unit,
    durationExpanded: Boolean,
    onDurationExpandedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Current Symptoms",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            
            // Symptoms Checkboxes
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = cough,
                        onCheckedChange = onCoughChange,
                        colors = CheckboxDefaults.colors(
                            checkedColor = PrimaryBlue,
                            uncheckedColor = BorderGray
                        )
                    )
                    Text(
                        text = "Cough",
                        fontSize = 16.sp,
                        color = TextDark,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = fever,
                        onCheckedChange = onFeverChange,
                        colors = CheckboxDefaults.colors(
                            checkedColor = PrimaryBlue,
                            uncheckedColor = BorderGray
                        )
                    )
                    Text(
                        text = "Fever",
                        fontSize = 16.sp,
                        color = TextDark,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = difficultyBreathing,
                        onCheckedChange = onDifficultyBreathingChange,
                        colors = CheckboxDefaults.colors(
                            checkedColor = PrimaryBlue,
                            uncheckedColor = BorderGray
                        )
                    )
                    Text(
                        text = "Difficulty breathing",
                        fontSize = 16.sp,
                        color = TextDark,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = wheezing,
                        onCheckedChange = onWheezingChange,
                        colors = CheckboxDefaults.colors(
                            checkedColor = PrimaryBlue,
                            uncheckedColor = BorderGray
                        )
                    )
                    Text(
                        text = "Wheezing",
                        fontSize = 16.sp,
                        color = TextDark,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = poorFeeding,
                        onCheckedChange = onPoorFeedingChange,
                        colors = CheckboxDefaults.colors(
                            checkedColor = PrimaryBlue,
                            uncheckedColor = BorderGray
                        )
                    )
                    Text(
                        text = "Poor feeding",
                        fontSize = 16.sp,
                        color = TextDark,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = lethargy,
                        onCheckedChange = onLethargyChange,
                        colors = CheckboxDefaults.colors(
                            checkedColor = PrimaryBlue,
                            uncheckedColor = BorderGray
                        )
                    )
                    Text(
                        text = "Lethargy",
                        fontSize = 16.sp,
                        color = TextDark,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
            
            // Symptom Duration Dropdown
            ModernDropdown(
                value = symptomDuration,
                onValueChange = onSymptomDurationChange,
                label = "Symptom Duration",
                placeholder = "Select duration",
                options = listOf("Less than 24 hours", "1-3 days", "3-7 days", "More than 7 days"),
                expanded = durationExpanded,
                onExpandedChange = onDurationExpandedChange,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun BottomButtons(
    onCancel: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = TextGray
            )
        ) {
            Text(
                text = "Cancel",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
        
        Button(
            onClick = onContinue,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryBlue
            )
        ) {
            Text(
                text = "Continue",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
        }
    }
}

@Composable
fun AssessmentAppBar() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp),
        color = PrimaryBlue
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { /* 返回操作 */ }) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.padding(top = 15.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = "Assessment",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 15.dp)
            )
        }
    }
}

// ExposedDropdownMenu 组件
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModernDropdown(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    options: List<String>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { onExpandedChange(!expanded) },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = if (value.isEmpty()) "" else value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryBlue,
                unfocusedBorderColor = if (expanded) PrimaryBlue else BorderGray,
                focusedLabelColor = PrimaryBlue,
                unfocusedLabelColor = if (expanded) PrimaryBlue else TextGray,
                focusedPlaceholderColor = TextGray,
                unfocusedPlaceholderColor = TextGray,
                focusedTextColor = TextDark,
                unfocusedTextColor = if (value.isEmpty()) TextGray else TextDark
            )
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onValueChange(option)
                        onExpandedChange(false)
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AssessmentScreenPreview() {
    FinalProjectTheme {
        AssessmentScreen()
    }
} 