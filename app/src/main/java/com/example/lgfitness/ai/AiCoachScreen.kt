package com.example.lgfitness.ai

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lgfitness.BuildConfig
import com.example.lgfitness.MainViewModel
import com.example.lgfitness.ui.theme.NeonGreen
import com.example.lgfitness.ui.theme.SurfaceGray

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiCoachScreen(
    mainViewModel: MainViewModel,
    onBack: () -> Unit,
    aiCoachViewModel: AiCoachViewModel = viewModel(
        factory = AiCoachViewModelFactory(
            LocalContext.current.applicationContext as Application,
            BuildConfig.GROK_API_KEY
        )
    )
) {
    val uiState by aiCoachViewModel.uiState.collectAsState()
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val userId = mainViewModel.authResponse?._id
    LaunchedEffect(userId) {
        userId?.let { aiCoachViewModel.initialize(it) }
    }

    LaunchedEffect(uiState.messages.size, uiState.isLoading) {
        val targetIndex = uiState.messages.size - 1 + if (uiState.isLoading) 1 else 0
        if (targetIndex >= 0) {
            kotlinx.coroutines.yield()
            runCatching { listState.scrollToItem(targetIndex) }
        }
    }

    Scaffold(
        containerColor = Color.Black,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("🤖 Anup Fitness AI Coach", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Powered by xAI Grok", color = Color.Gray, fontSize = 11.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonGreen)
                    }
                },
                actions = {
                    IconButton(onClick = { aiCoachViewModel.clearChat() }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear chat", tint = NeonGreen)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black)
            )
        },
        bottomBar = {
            Surface(color = SurfaceGray, tonalElevation = 4.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Ask your coach…", color = Color.Gray) },
                        enabled = uiState.inputEnabled,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = NeonGreen,
                            unfocusedBorderColor = Color.DarkGray,
                            cursorColor = NeonGreen
                        ),
                        shape = RoundedCornerShape(16.dp),
                        maxLines = 4
                    )
                    Spacer(Modifier.width(8.dp))
                    FilledIconButton(
                        onClick = {
                            val context = AiCoachUserContext.fromMainViewModel(mainViewModel)
                            aiCoachViewModel.sendMessage(inputText, context)
                            inputText = ""
                        },
                        enabled = uiState.inputEnabled && inputText.isNotBlank(),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = NeonGreen,
                            contentColor = Color.Black,
                            disabledContainerColor = Color.DarkGray,
                            disabledContentColor = Color.Gray
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            uiState.error?.let { error ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF3A1515)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            error,
                            color = Color(0xFFFF8A80),
                            modifier = Modifier.weight(1f),
                            fontSize = 13.sp,
                            maxLines = 3
                        )
                        TextButton(onClick = { aiCoachViewModel.dismissError() }) {
                            Text("Dismiss", color = NeonGreen)
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                items(uiState.messages, key = { it.id }) { message ->
                    ChatBubble(message = message)
                }

                if (uiState.isLoading) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SurfaceGray
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = NeonGreen,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text("Anup Fitness AI Coach is thinking…", color = Color.Gray, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val isUser = message.isUser
    val alignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    val bubbleColor = when {
        message.isError -> Color(0xFF3A1515)
        isUser -> NeonGreen.copy(alpha = 0.18f)
        else -> SurfaceGray
    }
    val textColor = when {
        message.isError -> Color(0xFFFF8A80)
        isUser -> Color.White
        else -> Color.White
    }
    val borderColor = if (isUser) NeonGreen.copy(alpha = 0.5f) else Color.Transparent

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = alignment) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = bubbleColor,
            border = if (borderColor != Color.Transparent) {
                androidx.compose.foundation.BorderStroke(1.dp, borderColor)
            } else null,
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Text(
                text = message.text,
                color = textColor,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                lineHeight = 20.sp,
                fontSize = 14.sp,
                maxLines = if (message.isError) 4 else Int.MAX_VALUE
            )
        }
    }
}
