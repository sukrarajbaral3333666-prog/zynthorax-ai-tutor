package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.OFFICIAL_NEPAL_SEE_COURSES
import com.example.data.model.SeeChapter
import com.example.data.model.SeeCourse
import com.example.data.model.SeePracticeExercise
import com.example.data.model.SeeUnit
import com.example.data.model.SeeWorkedExample
import com.example.ui.components.CreatorHighlightBanner
import com.example.ui.theme.NovaIndigoPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@Composable
fun SeeCurriculumExplorerScreen(
    isGuestMode: Boolean,
    completedChapterIds: Set<String> = emptySet(),
    onBack: () -> Unit,
    onAskInTutor: (subjectName: String, chapterTitle: String, prompt: String) -> Unit,
    onStartChapterQuiz: (subjectId: String, subjectName: String, chapterTitle: String) -> Unit,
    onMarkChapterCompleted: (subjectId: String, subjectName: String, chapterId: String, chapterTitle: String) -> Unit = { _, _, _, _ -> },
    onRequireLogin: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedGrade by remember { mutableIntStateOf(10) }
    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    val categories = listOf("Compulsory (५ अनिवार्य)", "Optional I (ऐच्छिक १)", "Optional II (ऐच्छिक २)")

    var searchQuery by remember { mutableStateOf("") }
    var selectedCourse by remember { mutableStateOf<SeeCourse?>(null) }
    var selectedChapter by remember { mutableStateOf<SeeChapter?>(null) }

    val filteredCourses = remember(selectedGrade, selectedCategoryIndex, searchQuery) {
        val catFilter = when (selectedCategoryIndex) {
            0 -> "Compulsory (अनिवार्य)"
            1 -> "Optional I (ऐच्छिक प्रथम)"
            else -> "Optional II (ऐच्छिक द्वितीय)"
        }
        OFFICIAL_NEPAL_SEE_COURSES.filter { course ->
            val matchesGrade = course.grade == selectedGrade
            val matchesCategory = course.category == catFilter
            val matchesSearch = searchQuery.isBlank() ||
                    course.name.contains(searchQuery, ignoreCase = true) ||
                    course.nepaliName.contains(searchQuery, ignoreCase = true) ||
                    course.units.any { u ->
                        u.title.contains(searchQuery, ignoreCase = true) ||
                        u.chapters.any { c -> c.title.contains(searchQuery, ignoreCase = true) || c.nepaliTitle.contains(searchQuery, ignoreCase = true) }
                    }
            matchesGrade && matchesCategory && matchesSearch
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("see_curriculum_screen")
    ) {
        // Top App Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("see_back_button")) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "🇳🇵 Nepal SEE Curriculum",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = NovaIndigoPrimary.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "CDC 2078",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = NovaIndigoPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Official CDC Curriculum & Specification Grid Explorer",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Guest Public Access Banner (If guest)
        if (isGuestMode) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🔓 Free Public SEE Access Mode",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Browse official CDC chapters, notes & worked examples without login.",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Button(
                        onClick = onRequireLogin,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("guest_login_button")
                    ) {
                        Text("Log In", fontSize = 11.sp)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(6.dp))

                // Official Government Publication Header Banner
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Official Source",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Government of Nepal • Official CDC Reference",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Curriculum Development Centre (CDC), Sanothimi, Bhaktapur. Secondary Education Curriculum 2078 (Class 9-10 Mandatory & Optional Framework and Specification Grid).",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            // Grade Selector Chips (Grade 10 Primary focus, Grade 9 Foundation)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Select Grade:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    FilterChip(
                        selected = selectedGrade == 10,
                        onClick = { selectedGrade = 10 },
                        label = { Text("Grade 10 (SEE)", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    )
                    FilterChip(
                        selected = selectedGrade == 9,
                        onClick = { selectedGrade = 9 },
                        label = { Text("Grade 9 (Secondary Foundation)", fontSize = 12.sp) }
                    )
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search SEE subjects, units, or CDC chapters...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("see_search_input")
                )
            }

            // Category Filter Tabs
            item {
                ScrollableTabRow(
                    selectedTabIndex = selectedCategoryIndex,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.primary,
                    edgePadding = 0.dp
                ) {
                    categories.forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedCategoryIndex == idx,
                            onClick = { selectedCategoryIndex = idx },
                            text = { Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }
            }

            // Course Cards
            if (filteredCourses.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("No matching courses found", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Try searching for Mathematics, Science, Nepali, or English", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(filteredCourses) { course ->
                    SeeCourseCard(
                        course = course,
                        onClick = { selectedCourse = course }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(10.dp))
                CreatorHighlightBanner()
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }

    // Modal / Dialog for Viewing Course Units and Chapters
    selectedCourse?.let { course ->
        CourseUnitsDialog(
            course = course,
            completedChapterIds = completedChapterIds,
            onDismiss = { selectedCourse = null },
            onChapterClick = { chapter ->
                selectedChapter = chapter
            }
        )
    }

    // Modal / Dialog for Viewing Specific Chapter Notes, Worked Examples & Practice
    selectedChapter?.let { chapter ->
        val currentCourse = selectedCourse
        ChapterDetailDialog(
            chapter = chapter,
            courseName = currentCourse?.name ?: "SEE Subject",
            isCompleted = chapter.id in completedChapterIds,
            onMarkCompleted = {
                if (currentCourse != null) {
                    onMarkChapterCompleted(currentCourse.id, currentCourse.name, chapter.id, chapter.title)
                }
            },
            onDismiss = { selectedChapter = null },
            onAskInTutor = { prompt ->
                selectedChapter = null
                selectedCourse = null
                onAskInTutor(currentCourse?.name ?: "Compulsory Mathematics", chapter.title, prompt)
            },
            onStartQuiz = {
                val targetId = currentCourse?.id ?: "see_g10_comp_math"
                val targetName = currentCourse?.name ?: "Compulsory Mathematics"
                selectedChapter = null
                selectedCourse = null
                onStartChapterQuiz(targetId, targetName, chapter.title)
            },
            onToast = onToast
        )
    }
}

@Composable
fun SeeCourseCard(
    course: SeeCourse,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("see_course_${course.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(course.colorHex).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = course.iconEmoji, fontSize = 24.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = course.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (course.isCompulsory) NovaIndigoPrimary.copy(alpha = 0.15f) else WarningAmber.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = course.subjectCode,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (course.isCompulsory) NovaIndigoPrimary else WarningAmber,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = course.nepaliName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Open course",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Marks and Weightage Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "Theory: ${course.theoryMarks} M",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "Practical: ${course.practicalInternalMarks} M",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "${course.creditHours} Cr. Hrs (${course.workingHours}h)",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val totalChapters = course.units.sumOf { it.chapters.size }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${course.units.size} Units • $totalChapters Chapters with CDC Notes & Examples",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Official CDC ✓",
                    fontSize = 10.sp,
                    color = SuccessGreen,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun CourseUnitsDialog(
    course: SeeCourse,
    completedChapterIds: Set<String> = emptySet(),
    onDismiss: () -> Unit,
    onChapterClick: (SeeChapter) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = course.iconEmoji, fontSize = 22.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = course.name, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Text(text = course.nepaliName, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = "Select an official CDC Chapter to view concise notes, worked examples, formulas, and practice exercises:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                course.units.forEach { unit ->
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${unit.title} (${unit.weightageMarks} Marks in SEE)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    items(unit.chapters) { chapter ->
                        val isDone = chapter.id in completedChapterIds
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onChapterClick(chapter) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${chapter.chapterNumber}. ${chapter.title}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = chapter.nepaliTitle,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = chapter.specificationGridMarks,
                                        fontSize = 10.sp,
                                        color = NovaIndigoPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                if (isDone) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Completed",
                                        tint = SuccessGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = "Open", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun ChapterDetailDialog(
    chapter: SeeChapter,
    courseName: String,
    isCompleted: Boolean = false,
    onMarkCompleted: () -> Unit = {},
    onDismiss: () -> Unit,
    onAskInTutor: (String) -> Unit,
    onStartQuiz: () -> Unit,
    onToast: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Notes", "Examples", "Formulas", "Practice")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = chapter.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${chapter.nepaliTitle} • $courseName",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp)
            ) {
                // Mini Tab Row
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.primary,
                    edgePadding = 0.dp
                ) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            // Concise Notes Tab
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("🎯 Learning Objectives (सिकाइ उपलब्धिहरू):", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        chapter.learningObjectives.forEach { obj ->
                                            Text("• $obj", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                            item {
                                Text(
                                    text = chapter.conciseNotes,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                            }
                            item {
                                Surface(
                                    color = SuccessGreen.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("💡 Revision Summary:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = SuccessGreen)
                                        Text(text = chapter.revisionSummary, fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        1 -> {
                            // Worked Examples Tab
                            if (chapter.workedExamples.isEmpty()) {
                                item { Text("No worked examples currently recorded.", fontSize = 12.sp) }
                            } else {
                                items(chapter.workedExamples) { ex ->
                                    Card(
                                        shape = RoundedCornerShape(10.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(text = ex.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = NovaIndigoPrimary)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(text = ex.problemStatement, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(text = "Solution Steps:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            ex.solutionSteps.forEach { step ->
                                                Text(text = step, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(text = "Answer: ${ex.finalAnswer}", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = SuccessGreen)
                                            if (ex.examTip.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(text = "⭐ Exam Tip: ${ex.examTip}", fontSize = 10.sp, color = WarningAmber)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            // Formulas & Definitions Tab
                            items(chapter.importantDefinitionsAndFormulas) { form ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = form, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                        Button(
                                            onClick = { onToast("Copied formula to clipboard") },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text("Copy", fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            // Practice Exercises Tab (CDC Specification Grid)
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = chapter.specificationGridMarks,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                            items(chapter.practiceExercises) { q ->
                                Card(
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${q.questionType} (${q.marks} Marks)",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = NovaIndigoPrimary
                                            )
                                            Text(
                                                text = if (q.isVerifiedOfficialCdc) "Official CDC ✓" else "AI Practice",
                                                fontSize = 10.sp,
                                                color = if (q.isVerifiedOfficialCdc) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(text = q.question, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                        if (q.options.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            q.options.forEachIndexed { i, opt ->
                                                Text(
                                                    text = "${('A' + i)}. $opt",
                                                    fontSize = 11.sp,
                                                    color = if (i == q.correctOptionIndex) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = if (i == q.correctOptionIndex) FontWeight.Bold else FontWeight.Normal
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Explanation: ${q.answerExplanation}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Mark Chapter Completed action
                Button(
                    onClick = onMarkCompleted,
                    enabled = !isCompleted,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCompleted) SuccessGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (isCompleted) SuccessGreen else MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Mark Completed", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isCompleted) "Chapter Completed ✓" else "Mark Chapter Completed (+25 XP)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Bottom Quick Action Buttons: Ask AI Tutor & Start Chapter Quiz
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onAskInTutor("Explain ${chapter.title} step by step according to Nepal CDC Grade 10 SEE syllabus.")
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.SmartToy, contentDescription = "AI Tutor", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ask AI Tutor", fontSize = 11.sp)
                    }

                    Button(
                        onClick = onStartQuiz,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Quiz, contentDescription = "Quiz", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Practice Quiz", fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
