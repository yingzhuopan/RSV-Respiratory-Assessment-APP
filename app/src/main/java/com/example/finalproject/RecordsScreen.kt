package com.example.finalproject

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.BorderStroke
import com.example.finalproject.ui.theme.*

// 记录状态枚举
enum class RecordStatus {
    URGENT, FOLLOW_UP, RESOLVED
}

// 记录数据类
data class Record(
    val id: String,
    val patientName: String,
    val age: Int,
    val patientId: String,
    val dateTime: String,
    val status: RecordStatus
)

// 过滤器类型
enum class FilterType {
    ALL, URGENT, FOLLOW_UP
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordsScreen(
    onViewDetails: (Record) -> Unit = {}
) {
    var selectedFilter by remember { mutableStateOf(FilterType.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    
    // 模拟数据
    val records = remember {
        listOf(
            Record("1", "Emily Johnson", 4, "P001", "2024-05-01 14:30", RecordStatus.URGENT),
            Record("2", "Michael Chen", 7, "P002", "2024-05-01 13:15", RecordStatus.FOLLOW_UP),
            Record("3", "Sarah Williams", 3, "P003", "2024-05-01 12:45", RecordStatus.RESOLVED),
            Record("4", "David Brown", 6, "P004", "2024-05-01 11:20", RecordStatus.URGENT),
            Record("5", "Lisa Davis", 5, "P005", "2024-05-01 10:30", RecordStatus.FOLLOW_UP),
            Record("6", "James Wilson", 8, "P006", "2024-05-01 09:15", RecordStatus.RESOLVED)
        )
    }
    
    // 根据过滤器和搜索查询筛选记录
    val filteredRecords = when (selectedFilter) {
        FilterType.ALL -> records
        FilterType.URGENT -> records.filter { it.status == RecordStatus.URGENT }
        FilterType.FOLLOW_UP -> records.filter { it.status == RecordStatus.FOLLOW_UP }
    }.filter { record ->
        searchQuery.isEmpty() || 
        record.patientName.contains(searchQuery, ignoreCase = true) ||
        record.patientId.contains(searchQuery, ignoreCase = true) ||
        record.age.toString().contains(searchQuery)
    }
    
    Scaffold(
        topBar = { 
            Column {
                RecordsAppBar()
                SearchBar(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8F9FA))
                .padding(innerPadding)
        ) {
            // 过滤器行
            FilterRow(
                selectedFilter = selectedFilter,
                onFilterSelected = { selectedFilter = it }
            )
            
            // 记录列表
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredRecords) { record ->
                    RecordCard(
                        record = record,
                        onClick = { onViewDetails(record) }
                    )
                }
            }
        }
    }
}

// App Bar
@Composable
fun RecordsAppBar() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(0.dp),
                spotColor = Color(0x1A000000)
            ),
        color = PrimaryBlue
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 30.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Past Records",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// 搜索栏
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        color = Color.White
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = TextGray,
                modifier = Modifier.size(18.dp)
            )
            
            Spacer(modifier = Modifier.width(8.dp))
            
            androidx.compose.material3.TextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search by patient name, ID, or age...", fontSize = 12.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = androidx.compose.material3.TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                ),
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontSize = 12.sp,
                    color = TextDark
                )
            )
        }
    }
}

@Composable
fun FilterRow(
    selectedFilter: FilterType,
    onFilterSelected: (FilterType) -> Unit
) {
    val filters = listOf(
        Triple("All Records", FilterType.ALL, selectedFilter == FilterType.ALL),
        Triple("Urgent Cases", FilterType.URGENT, selectedFilter == FilterType.URGENT),
        Triple("Follow-ups", FilterType.FOLLOW_UP, selectedFilter == FilterType.FOLLOW_UP)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        filters.forEach { (label, type, isSelected) ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isSelected) Color(0xFFE3F2FD) else Color.White,
                shadowElevation = if (isSelected) 0.dp else 1.dp,
                border = if (!isSelected)
                    BorderStroke(1.dp, Color(0xFFE0E0E0))
                else
                    null,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clickable { onFilterSelected(type) }
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (isSelected) Color(0xFF1976D2) else TextGray
                    )
                }
            }
        }
    }
}

// 记录卡片
@Composable
fun RecordCard(
    record: Record,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
    ) {
        // 主卡片
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.CenterEnd)
                .clickable { onClick() },
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(2.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${record.patientName}, ${record.age} yrs",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Text(
                        text = "ID: ${record.patientId}",
                        fontSize = 14.sp,
                        color = TextGray
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = TextGray,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = record.dateTime,
                            fontSize = 14.sp,
                            color = TextGray
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusChip(status = record.status)
                    Text(
                        text = "View Details >",
                        fontSize = 14.sp,
                        color = PrimaryBlue,
                        modifier = Modifier.clickable { onClick() }
                    )
                }
            }
        }

        // 彩色竖条（贴合左边 + 圆角匹配）
        Box(
            modifier = Modifier
                .width(8.dp)
                .height(55.dp)
                .align(Alignment.CenterStart)
                .offset(x = 0.dp) // 向右偏移，避免看起来“突兀”
                .offset(y = (-25).dp)
                .background(
                    color = when (record.status) {
                        RecordStatus.URGENT -> Color(0xFFFF4D4D)
                        RecordStatus.FOLLOW_UP -> Color(0xFFFFD54F)
                        RecordStatus.RESOLVED -> Color(0xFF4CAF50)
                    },
                    shape = RoundedCornerShape(
                        topStart = 40.dp,
                        bottomStart = 0.dp,
                    )
                )
        )
        Box(
            modifier = Modifier
                .width(8.dp)
                .height(55.dp)
                .align(Alignment.CenterStart)
                .offset(x = 0.dp) // 向右偏移，避免看起来“突兀”
                .offset(y = 27.dp)
                .background(
                    color = when (record.status) {
                        RecordStatus.URGENT -> Color(0xFFFF4D4D)
                        RecordStatus.FOLLOW_UP -> Color(0xFFFFD54F)
                        RecordStatus.RESOLVED -> Color(0xFF4CAF50)
                    },
                    shape = RoundedCornerShape(
                        topStart = 0.dp,
                        bottomStart = 50.dp,
                    )
                )
        )
    }
}

// 状态芯片
@Composable
fun StatusChip(status: RecordStatus) {
    val (backgroundColor, textColor, text) = when (status) {
        RecordStatus.URGENT -> Triple(
            Color(0xFFFFF5F5), // 与首页一致：浅红色背景
            Color(0xFFDC2626), // 与首页一致：红色文字
            "Urgent"
        )
        RecordStatus.FOLLOW_UP -> Triple(
            Color(0xFFFFFBF0), // 与首页一致：浅黄色背景
            Color(0xFFD97706), // 与首页一致：橙色文字
            "Follow-up"
        )
        RecordStatus.RESOLVED -> Triple(
            Color(0xFFE8F5E9), // 浅绿色背景
            Color(0xFF388E3C), // 绿色文字
            "Resolved"
        )
    }
    
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

// 快速查询对话框
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickSearchDialog(
    onDismiss: () -> Unit,
    onSearch: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Quick Search",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Search by patient name, ID, or age:",
                    fontSize = 14.sp,
                    color = TextGray
                )
                
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Enter search term...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryBlue,
                        unfocusedBorderColor = BorderGray
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSearch(searchQuery) }
            ) {
                Text("Search", color = PrimaryBlue)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text("Cancel", color = TextGray)
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(12.dp)
    )
}

// Preview
@Preview(showBackground = true)
@Composable
fun RecordsScreenPreview() {
    FinalProjectTheme {
        RecordsScreen()
    }
} 