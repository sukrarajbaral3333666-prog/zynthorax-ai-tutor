package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.ui.components.CreatorHighlightBanner
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NovaIndigoPrimary
import com.example.ui.theme.SuccessGreen

data class StudyGroupItem(
    val id: String,
    val name: String,
    val subject: String,
    val membersCount: Int,
    val topic: String,
    val isJoined: Boolean = false
)

data class DiscussionPost(
    val id: String,
    val author: String,
    val role: String, // e.g. "Peer", "Teacher"
    val timeAgo: String,
    val subject: String,
    val title: String,
    val content: String,
    val repliesCount: Int,
    val isModerated: Boolean = true
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollaborationScreen(
    onBack: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("👥 Study Groups", "💬 Q&A Forum", "🛡️ Privacy & Safety")

    val studyGroups = remember {
        mutableStateListOf(
            StudyGroupItem("g1", "Calculus & Limits Sprint", "Mathematics", 18, "Mastering L'Hopital & Chain Rule", true),
            StudyGroupItem("g2", "Organic Reaction Mechanisms", "Chemistry", 24, "SN1 vs SN2 reaction pathways & practice", false),
            StudyGroupItem("g3", "Newtonian Mechanics & Vectors", "Physics", 31, "FBDs and circular motion problem solving", false),
            StudyGroupItem("g4", "SAT Math 800 Prep Squad", "SAT Prep", 12, "Desmos graphing speed tricks & hard algebra", false)
        )
    }

    val forumPosts = remember {
        mutableStateListOf(
            DiscussionPost(
                "p1", "Aarav S.", "Peer", "20m ago", "Physics",
                "Why is work done in a circular orbit zero?",
                "Since gravitational force is perpendicular to velocity at every instant (F · dr = 0), no work is done by gravity on a circular satellite orbit.",
                5, true
            ),
            DiscussionPost(
                "p2", "Ms. Rodriguez (Verified Teacher)", "Teacher", "2h ago", "Mathematics",
                "Assignment: Quadratic Optimization Problems",
                "Please review Chapter 4 word problems on vertex form maximum revenue before tomorrow's live quiz session.",
                14, true
            ),
            DiscussionPost(
                "p3", "Priya K.", "Peer", "4h ago", "Biology",
                "Mnemonic for stages of Mitosis?",
                "Remember: 'PMAT' -> Prophase, Metaphase, Anaphase, Telophase!",
                8, true
            )
        )
    }

    var privateModeOnly by remember { mutableStateOf(false) }
    var allowTeacherAssignments by remember { mutableStateOf(true) }
    var filterInappropriateContent by remember { mutableStateOf(true) }
    var hideMyProfileFromStrangers by remember { mutableStateOf(true) }

    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showNewQuestionDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("collaboration_screen")
    ) {
        // Top Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("button_back_collab")) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🤝 Collaborative Learning",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Study groups, peer forums & teacher assignments",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Tabs
        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTabIndex == index,
                    onClick = { selectedTabIndex = index },
                    text = { Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        when (selectedTabIndex) {
            0 -> {
                // Study Groups Tab
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Active Subject Study Pods",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Button(
                                onClick = { showCreateGroupDialog = true },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Create Group", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Pod", fontSize = 12.sp)
                            }
                        }
                    }

                    items(studyGroups) { group ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = group.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        color = NovaIndigoPrimary.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = group.subject,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = NovaIndigoPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "🎯 ${group.topic}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "👥 ${group.membersCount} students studying together",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = {
                                            val idx = studyGroups.indexOfFirst { it.id == group.id }
                                            if (idx != -1) {
                                                val current = studyGroups[idx]
                                                studyGroups[idx] = current.copy(
                                                    isJoined = !current.isJoined,
                                                    membersCount = if (current.isJoined) current.membersCount - 1 else current.membersCount + 1
                                                )
                                                onToast(if (!current.isJoined) "Joined ${current.name}!" else "Left group.")
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (group.isJoined) SuccessGreen else MaterialTheme.colorScheme.primary
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(if (group.isJoined) "Joined ✓" else "Join Pod", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        CreatorHighlightBanner()
                        Spacer(modifier = Modifier.height(40.dp))
                    }
                }
            }

            1 -> {
                // Q&A Forum Tab
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Academic Discussions",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Button(
                                onClick = { showNewQuestionDialog = true },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Forum, contentDescription = "Ask Question", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Ask Doubt", fontSize = 12.sp)
                            }
                        }
                    }

                    items(forumPosts) { post ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (post.role == "Teacher") SuccessGreen else NovaIndigoPrimary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (post.role == "Teacher") Icons.Default.School else Icons.Default.Person,
                                            contentDescription = "Avatar",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = post.author,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${post.timeAgo} • ${post.subject}",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (post.isModerated) {
                                        Surface(
                                            color = SuccessGreen.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "Moderated ✓",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SuccessGreen,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = post.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = post.content,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "💬 ${post.repliesCount} peer responses",
                                        fontSize = 11.sp,
                                        color = NovaIndigoPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TextButton(onClick = { onToast("Reported for moderator review.") }) {
                                            Icon(Icons.Default.Flag, contentDescription = "Report", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text("Report", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(40.dp))
                    }
                }
            }

            2 -> {
                // Privacy and Safety Tab
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Shield, contentDescription = "Safety", tint = SuccessGreen, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Student Safety & Privacy Guard", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Private student notes and AI tutor chats remain completely private to you. Collaboration features are optional and strictly moderated.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Solo / Private Study Only", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text("Disable all peer visibility and group invites for distraction-free study.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(checked = privateModeOnly, onCheckedChange = {
                                        privateModeOnly = it
                                        onToast(if (it) "Private Mode active" else "Peer features enabled")
                                    })
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Accept Teacher Assignments", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text("Receive official classroom study tasks and practice quizzes from verified teachers.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(checked = allowTeacherAssignments, onCheckedChange = { allowTeacherAssignments = it })
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Automated Safety Filter", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text("AI proactively shields against harassment, spam, and non-academic content.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(checked = filterInappropriateContent, onCheckedChange = { filterInappropriateContent = it })
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Incognito Profile", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text("Keep name, streak, and grade hidden from public rankings.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(checked = hideMyProfileFromStrangers, onCheckedChange = { hideMyProfileFromStrangers = it })
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }
    }

    if (showCreateGroupDialog) {
        var groupName by remember { mutableStateOf("") }
        var groupTopic by remember { mutableStateOf("") }
        var groupSubject by remember { mutableStateOf("General") }

        AlertDialog(
            onDismissRequest = { showCreateGroupDialog = false },
            title = { Text("Create Study Pod") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text("Pod Name (e.g. Physics Problem Squad)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = groupTopic,
                        onValueChange = { groupTopic = it },
                        label = { Text("Focus Topic (e.g. Newton's 2nd Law)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = groupSubject,
                        onValueChange = { groupSubject = it },
                        label = { Text("Subject (e.g. Physics, Math)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (groupName.isNotBlank()) {
                            studyGroups.add(
                                0,
                                StudyGroupItem(
                                    id = "g_${System.currentTimeMillis()}",
                                    name = groupName,
                                    subject = groupSubject,
                                    membersCount = 1,
                                    topic = groupTopic.ifBlank { "Collaborative problem solving" },
                                    isJoined = true
                                )
                            )
                            onToast("Study Pod '$groupName' created!")
                            showCreateGroupDialog = false
                        }
                    },
                    enabled = groupName.isNotBlank()
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateGroupDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showNewQuestionDialog) {
        var qTitle by remember { mutableStateOf("") }
        var qContent by remember { mutableStateOf("") }
        var qSubject by remember { mutableStateOf("Physics") }

        AlertDialog(
            onDismissRequest = { showNewQuestionDialog = false },
            title = { Text("Ask Academic Doubt") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = qTitle,
                        onValueChange = { qTitle = it },
                        label = { Text("Question summary") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = qSubject,
                        onValueChange = { qSubject = it },
                        label = { Text("Subject") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = qContent,
                        onValueChange = { qContent = it },
                        label = { Text("Explain your doubt in detail...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        maxLines = 5
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (qTitle.isNotBlank()) {
                            forumPosts.add(
                                0,
                                DiscussionPost(
                                    id = "p_${System.currentTimeMillis()}",
                                    author = "You",
                                    role = "Peer",
                                    timeAgo = "Just now",
                                    subject = qSubject,
                                    title = qTitle,
                                    content = qContent,
                                    repliesCount = 0,
                                    isModerated = true
                                )
                            )
                            onToast("Doubt posted to academic forum!")
                            showNewQuestionDialog = false
                        }
                    },
                    enabled = qTitle.isNotBlank()
                ) {
                    Text("Post")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewQuestionDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
