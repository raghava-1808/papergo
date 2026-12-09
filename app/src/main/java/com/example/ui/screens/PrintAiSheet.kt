package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.PrintJobSpec
import com.example.data.PrintShop
import com.example.ui.theme.ActionOrange
import com.example.ui.theme.ActionOrangeSoft
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardWhite
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfaceBackground
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AiChatUiState
import com.example.ui.viewmodel.AiRecommendUiState
import com.example.ui.viewmodel.PrintAiViewModel
import com.example.ui.viewmodel.PrintRecommendation

private val QUICK_SCENARIOS = listOf(
    "College Lab Record",
    "Job Resume",
    "Final Year Project Report",
    "Lecture Notes (Budget)",
    "Certificate / ID Copy"
)

private val QUICK_QUESTIONS = listOf(
    "How do I save most on 50 pages?",
    "Spiral vs Soft Cover binding?",
    "Best settings for colour charts?"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PrintAiAdvisorSheet(
    aiViewModel: PrintAiViewModel,
    currentSpec: PrintJobSpec,
    selectedShop: PrintShop,
    onApplyRecommendation: (PrintRecommendation) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val recommendState by aiViewModel.recommendState.collectAsStateWithLifecycle()
    val chatState by aiViewModel.chatState.collectAsStateWithLifecycle()
    val chatMessages by aiViewModel.chatMessages.collectAsStateWithLifecycle()

    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var purposeInput by rememberSaveable { mutableStateOf("") }
    var chatInput by rememberSaveable { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ActionOrangeSoft,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = ActionOrange,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Gemini Print Advisor",
                            style = MaterialTheme.typography.titleLarge,
                            color = NavyPrimary
                        )
                        Text(
                            text = "Tailored for ${selectedShop.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_sheet_close_btn")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close AI Advisor", tint = TextSecondary)
                }
            }

            TabRow(
                selectedTabIndex = activeTab,
                containerColor = SurfaceBackground,
                contentColor = NavyPrimary
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("Smart Preset", fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("ai_tab_preset")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("Ask AI", fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("ai_tab_chat")
                )
            }

            if (activeTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Tell Gemini what you are printing to get instant recommended settings:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        QUICK_SCENARIOS.forEach { scenario ->
                            FilterChip(
                                selected = purposeInput == scenario,
                                onClick = {
                                    purposeInput = scenario
                                    aiViewModel.recommendPrintSettings(scenario, currentSpec, selectedShop)
                                },
                                label = { Text(scenario, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ActionOrangeSoft,
                                    selectedLabelColor = NavyDeep
                                ),
                                modifier = Modifier.testTag("ai_scenario_${scenario.lowercase().replace(' ', '_')}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = purposeInput,
                        onValueChange = { purposeInput = it },
                        label = { Text("Describe your document or need") },
                        placeholder = { Text("e.g. 30-page BTech seminar report, keep cost low") },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NavyPrimary,
                            unfocusedBorderColor = BorderSubtle
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_purpose_input")
                    )

                    Button(
                        onClick = {
                            aiViewModel.recommendPrintSettings(purposeInput, currentSpec, selectedShop)
                        },
                        enabled = purposeInput.isNotBlank() &&
                            recommendState !is AiRecommendUiState.Loading &&
                            recommendState !is AiRecommendUiState.Streaming,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NavyPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ai_recommend_btn")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Recommend Best Settings", fontWeight = FontWeight.SemiBold)
                    }

                    when (val state = recommendState) {
                        AiRecommendUiState.Idle -> Unit
                        AiRecommendUiState.Loading, is AiRecommendUiState.Streaming -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceBackground,
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp,
                                        color = ActionOrange
                                    )
                                    Text(
                                        text = if (state is AiRecommendUiState.Streaming) state.statusLabel else "Analyzing shop rates & paper options...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NavyPrimary
                                    )
                                }
                            }
                        }
                        is AiRecommendUiState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ErrorRed.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = ErrorRed)
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ErrorRed,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            aiViewModel.recommendPrintSettings(purposeInput, currentSpec, selectedShop)
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = "Retry", tint = ErrorRed)
                                    }
                                }
                            }
                        }
                        is AiRecommendUiState.Success -> {
                            val rec = state.recommendation
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SurfaceBackground,
                                border = BorderStroke(1.dp, ActionOrange.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Recommended Spec",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = NavyPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(shape = RoundedCornerShape(6.dp), color = SuccessGreenSoft) {
                                            Text(
                                                text = "Ready to Apply",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SuccessGreen,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SpecBadge(if (rec.colorMode == "COLOR") "Colour" else "B&W")
                                        SpecBadge(rec.paperSize)
                                        SpecBadge(if (rec.duplex) "Double-Sided" else "Single-Sided")
                                        SpecBadge(rec.orientation.lowercase().replaceFirstChar { it.uppercase() })
                                        if (rec.bindingType != "NONE") {
                                            SpecBadge(rec.bindingType.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() })
                                        }
                                        if (rec.lamination) SpecBadge("Lamination")
                                    }

                                    Text(
                                        text = rec.rationale,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ActionOrangeSoft,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = Color(0xFFC25915), modifier = Modifier.size(16.dp))
                                            Text(
                                                text = rec.proTip,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NavyDeep
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            onApplyRecommendation(rec)
                                            onDismiss()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ActionOrange,
                                            contentColor = NavyDeep
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("ai_apply_spec_btn")
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Apply Settings to Print Studio", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Interactive Streaming Chat Tab
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (chatMessages.isEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            QUICK_QUESTIONS.forEach { q ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SurfaceBackground,
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    modifier = Modifier.clickable {
                                        aiViewModel.sendChatMessage(q, currentSpec, selectedShop)
                                    }
                                ) {
                                    Text(
                                        text = q,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NavyPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { aiViewModel.clearChat() }) {
                                Text("Clear chat", color = TextSecondary)
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(chatMessages, key = { it.id }) { msg ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (msg.isUser) NavyPrimary else SurfaceBackground,
                                    border = if (msg.isUser) null else BorderStroke(1.dp, BorderSubtle),
                                    modifier = Modifier.fillMaxWidth(0.88f)
                                ) {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (msg.isUser) Color.White else TextPrimary,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }

                        if (chatState is AiChatUiState.Loading) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ActionOrange)
                                    Text("Gemini is thinking...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        } else if (chatState is AiChatUiState.Streaming) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SurfaceBackground,
                                    border = BorderStroke(1.dp, ActionOrange.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth(0.92f)
                                ) {
                                    Text(
                                        text = (chatState as AiChatUiState.Streaming).partialReply,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        } else if (chatState is AiChatUiState.Error) {
                            item {
                                Text(
                                    text = (chatState as AiChatUiState.Error).message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ErrorRed
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = BorderSubtle)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            placeholder = { Text("Ask about paper, binding, or cost...", color = TextMuted) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_chat_input")
                        )
                        IconButton(
                            onClick = {
                                val text = chatInput
                                chatInput = ""
                                aiViewModel.sendChatMessage(text, currentSpec, selectedShop)
                            },
                            enabled = chatInput.isNotBlank() &&
                                chatState !is AiChatUiState.Loading &&
                                chatState !is AiChatUiState.Streaming,
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    color = if (chatInput.isNotBlank()) ActionOrange else SurfaceBackground,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .testTag("ai_chat_send_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send question",
                                tint = if (chatInput.isNotBlank()) NavyDeep else TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = NavyPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
