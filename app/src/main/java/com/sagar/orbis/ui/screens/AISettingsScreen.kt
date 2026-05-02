package com.sagar.orbis.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sagar.orbis.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AISettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val apiKey by viewModel.geminiApiKey.collectAsState()
    val currentModel by viewModel.geminiModel.collectAsState()
    val verificationResult by viewModel.apiVerificationResult.collectAsState()
    val availableModels by viewModel.availableGeminiModels.collectAsState()
    
    var apiKeyInput by remember { mutableStateOf(apiKey) }
    var showModelPicker by remember { mutableStateOf(false) }

    val matrixGreen = Color(0xFF00FF41)
    val matrixGreenDark = Color(0xFF008F11)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("NEURAL CONFIG", fontWeight = FontWeight.Bold, letterSpacing = 4.sp, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = matrixGreen)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Black,
                    titleContentColor = matrixGreen
                )
            )
        },
        containerColor = Color.Black
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Matrix Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black)
                    .border(1.dp, matrixGreen.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                    .padding(20.dp)
            ) {
                Column {
                    Text(
                        "ORBIS CORE INTEGRATION",
                        color = matrixGreen,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Enter Gemini API key to activate the neural interface. This enables advanced reasoning and streaming intent parsing.",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                label = { Text("GEMINI_API_KEY", color = matrixGreen.copy(alpha = 0.5f), letterSpacing = 2.sp) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = matrixGreen,
                    unfocusedBorderColor = matrixGreen.copy(alpha = 0.3f),
                    cursorColor = matrixGreen
                ),
                shape = RoundedCornerShape(8.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { 
                        viewModel.updateGeminiApiKey(apiKeyInput)
                        showSaveConfirmation = true
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = matrixGreen),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("SAVE", color = Color.Black, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }

                Button(
                    onClick = { viewModel.verifyApiKey(apiKeyInput) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, matrixGreen)
                ) {
                    Text("VERIFY", color = matrixGreen, letterSpacing = 2.sp)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            verificationResult?.let { result ->
                val isSuccess = result.isSuccess
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSuccess) matrixGreen.copy(alpha = 0.1f) else Color.Red.copy(alpha = 0.1f))
                        .border(1.dp, if (isSuccess) matrixGreen.copy(alpha = 0.5f) else Color.Red.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (isSuccess) matrixGreen else Color.Red
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (isSuccess) "CONNECTION ESTABLISHED" else "VERIFICATION FAILED",
                        color = if (isSuccess) matrixGreen else Color.Red,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                "MODEL_SELECTOR",
                color = matrixGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black)
                    .border(1.dp, matrixGreen.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                    .clickable { showModelPicker = true }
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("ACTIVE_MODEL", color = matrixGreen.copy(alpha = 0.5f), fontSize = 10.sp, letterSpacing = 1.sp)
                        Text(currentModel.uppercase(), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("CHANGE", color = matrixGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showModelPicker) {
        AlertDialog(
            onDismissRequest = { showModelPicker = false },
            containerColor = Color.Black,
            titleContentColor = matrixGreen,
            textContentColor = Color.White,
            title = { Text("SELECT MODEL", letterSpacing = 2.sp) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    val models = availableModels.ifEmpty { 
                        listOf(
                            com.sagar.orbis.util.GenerativeAIEngine.ModelMetadata("gemini-1.5-flash", "Gemini 1.5 Flash", "Fast and efficient", true),
                            com.sagar.orbis.util.GenerativeAIEngine.ModelMetadata("gemini-1.5-pro", "Gemini 1.5 Pro", "Most capable", true)
                        )
                    }
                    models.forEach { model ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { 
                                    viewModel.updateGeminiModel(model.name)
                                    showModelPicker = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = model.name == currentModel, 
                                onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = matrixGreen, unselectedColor = matrixGreen.copy(alpha = 0.4f))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(model.displayName, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(model.description, fontSize = 10.sp, color = Color.White.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showModelPicker = false }) {
                    Text("CLOSE", color = matrixGreen)
                }
            },
            modifier = Modifier.border(1.dp, matrixGreen.copy(alpha = 0.5f), RoundedCornerShape(28.dp))
        )
    }
}
