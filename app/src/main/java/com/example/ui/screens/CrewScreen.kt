package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ShiftType
import com.example.data.local.UserRole
import com.example.data.remote.UserAccountDoc
import com.example.data.util.ReportFormatter
import com.example.ui.MineQuardUiState
import com.example.ui.components.OfflineEmptyState
import com.example.ui.components.RefCodePill
import com.example.ui.components.RoleBadge
import com.example.ui.components.SafetyCard
import com.example.ui.theme.MineQuardThemeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrewScreen(
    uiState: MineQuardUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val safety = MineQuardThemeExtras.safety
    val settings = uiState.settings
    val team = uiState.siteTeam

    var query by remember { mutableStateOf("") }
    var shiftFilter by remember { mutableStateOf<ShiftType?>(null) }

    val filtered = remember(team, query, shiftFilter) {
        val q = query.trim().lowercase()
        team.filter { member ->
            val matchesShift = shiftFilter == null || member.defaultShift == shiftFilter?.name
            val matchesQuery = q.isEmpty() ||
                member.displayName.lowercase().contains(q) ||
                member.badgeId.lowercase().contains(q) ||
                member.jobTitle.lowercase().contains(q) ||
                member.phoneNumber.lowercase().contains(q)
            matchesShift && matchesQuery
        }.sortedWith(
            compareBy<UserAccountDoc> { it.role != UserRole.SUPERVISOR.name }
                .thenBy { it.displayName.lowercase() },
        )
    }

    val workersCount = remember(team) { team.count { it.role != UserRole.SUPERVISOR.name } }
    val supervisorsCount = remember(team) { team.count { it.role == UserRole.SUPERVISOR.name } }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Crew Roster (${team.size})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        if (settings.mineSiteName.isNotBlank()) {
                            Text(
                                text = settings.mineSiteName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("crew_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .testTag("crew_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    SafetyCard(
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("crew_site_invite_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Mine Site Invite Code",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Share with underground workers so they link to your site.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                RefCodePill(settings.siteCode.ifBlank { "—" })
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.SupervisorAccount,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "$supervisorsCount Supervisor",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.Engineering,
                                            contentDescription = null,
                                            tint = safety.info,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "$workersCount Mine Workers",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                            if (settings.siteCode.isNotBlank()) {
                                FilledTonalButton(
                                    onClick = {
                                        val siteLabel = settings.mineSiteName.ifBlank { "MineQuard Alter Site" }
                                        ReportFormatter.shareText(
                                            context = context,
                                            subject = "MineQuard Alter Site Code",
                                            body = "Join $siteLabel on MineQuard Alter using Site Code: ${settings.siteCode}",
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("crew_share_site_code_button"),
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Share Site Code (${settings.siteCode})")
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search crew name, badge ID, job title") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search crew") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("crew_search_input"),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = shiftFilter == null,
                                onClick = { shiftFilter = null },
                                label = { Text("All Shifts (${team.size})") },
                            )
                            ShiftType.entries.forEach { shift ->
                                val count = team.count { it.defaultShift == shift.name }
                                FilterChip(
                                    selected = shiftFilter == shift,
                                    onClick = { shiftFilter = if (shiftFilter == shift) null else shift },
                                    label = { Text("${shift.label} ($count)") },
                                )
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        OfflineEmptyState(
                            title = if (team.isEmpty()) "No Crew Members Linked" else "No Matching Crew",
                            subtitle = if (team.isEmpty()) {
                                "Share your Site Code with workers when they sign up as Mine Workers."
                            } else {
                                "Try clearing your search or shift filter."
                            },
                        )
                    }
                } else {
                    items(filtered, key = { it.userId.ifBlank { it.id.ifBlank { "${it.displayName}_${it.badgeId}" } } }) { member ->
                        CrewMemberCard(member = member)
                    }
                }
            }
        }
    }
}

@Composable
private fun CrewMemberCard(member: UserAccountDoc) {
    val safety = MineQuardThemeExtras.safety
    val isSup = member.role == UserRole.SUPERVISOR.name
    SafetyCard(
        borderColor = if (isSup) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else safety.borderSubtle,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("crew_member_${member.userId.ifBlank { member.id }}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = member.displayName.ifBlank { "Unnamed Member" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = listOfNotNull(
                        member.jobTitle.takeIf { it.isNotBlank() },
                        "${ShiftType.from(member.defaultShift).label} Shift",
                    ).joinToString(" • ")
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                RoleBadge(member.role)
            }

            if (member.badgeId.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Filled.Badge,
                        contentDescription = "Badge ID",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text("Badge: ${member.badgeId}", style = MaterialTheme.typography.bodySmall)
                }
            }

            if (member.phoneNumber.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Filled.Call,
                        contentDescription = "Phone number",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(member.phoneNumber, style = MaterialTheme.typography.bodySmall)
                }
            }

            if (member.contactEmail.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Filled.Email,
                        contentDescription = "Email",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(member.contactEmail, style = MaterialTheme.typography.bodySmall)
                }
            }

            if (member.emergencyContact.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Filled.Emergency,
                        contentDescription = "Emergency contact",
                        modifier = Modifier.size(16.dp),
                        tint = safety.danger,
                    )
                    Text(
                        text = "ICE: ${member.emergencyContact}",
                        style = MaterialTheme.typography.bodySmall,
                        color = safety.danger,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}
