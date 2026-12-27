package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GatewayProfile
import com.example.ui.components.BoseTechLogo
import com.example.ui.components.ConsolePrimaryButton
import com.example.ui.theme.BoseTechThemeTokens
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun SignInScreen(
    initialAddress: String,
    initialUsername: String,
    isConnecting: Boolean,
    errorMessage: String?,
    sslPromptProfile: GatewayProfile?,
    onConnect: (address: String, fallbackAddress: String, username: String, password: String) -> Unit,
    onTrustSslAndRetry: () -> Unit,
    onClearError: () -> Unit
) {
    val p = BoseTechThemeTokens.palette
    var address by remember(initialAddress) { mutableStateOf(initialAddress) }
    var showFallback by remember { mutableStateOf(false) }
    var fallbackAddress by remember { mutableStateOf("") }
    var username by remember(initialUsername) { mutableStateOf(initialUsername.ifBlank { "root" }) }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }

    val submit = {
        onConnect(address.trim(), if (showFallback) fallbackAddress.trim() else "", username.trim(), password)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (p.isDark) listOf(p.bar, p.canvas, p.bar)
                    else listOf(p.bar, p.canvas, p.card)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            BoseTechLogo(size = 56.dp)
            Spacer(Modifier.height(14.dp))
            Text(
                text = "BOSETECH",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 28.sp,
                letterSpacing = 2.sp,
                color = p.textPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Connect to your router",
                style = MaterialTheme.typography.bodyLarge,
                color = p.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(28.dp))

            Surface(
                color = p.card,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, p.border),
                shadowElevation = if (p.isDark) 0.dp else 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(22.dp)
                ) {
                    // Router Address
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it; onClearError() },
                            label = { Text("Router Address") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Router,
                                    contentDescription = null,
                                    tint = p.accent
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = p.textPrimary,
                                fontFamily = JetBrainsMonoFamily
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = p.inputBg,
                                unfocusedContainerColor = p.inputBg,
                                focusedBorderColor = p.accent,
                                unfocusedBorderColor = p.border,
                                focusedLabelColor = p.accent,
                                unfocusedLabelColor = p.textMuted,
                                cursorColor = p.accent,
                                focusedTextColor = p.textPrimary,
                                unfocusedTextColor = p.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("router_address_input")
                        )
                        Text(
                            text = "e.g. 192.168.1.1, router.local:8080, https://192.168.1.1",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }

                    // Optional fallback address toggle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                showFallback = !showFallback
                                if (!showFallback) fallbackAddress = ""
                            }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (showFallback) Icons.Rounded.Remove else Icons.Rounded.Add,
                            contentDescription = null,
                            tint = p.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (showFallback) "Remove fallback address" else "Add fallback address",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.accent
                        )
                    }

                    AnimatedVisibility(visible = showFallback) {
                        OutlinedTextField(
                            value = fallbackAddress,
                            onValueChange = { fallbackAddress = it; onClearError() },
                            label = { Text("Fallback Address") },
                            placeholder = { Text("Optional backup IP or host", color = p.textMuted, fontSize = 13.sp) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Router,
                                    contentDescription = null,
                                    tint = p.textMuted
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = p.textPrimary,
                                fontFamily = JetBrainsMonoFamily
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = p.inputBg,
                                unfocusedContainerColor = p.inputBg,
                                focusedBorderColor = p.accent,
                                unfocusedBorderColor = p.border,
                                focusedLabelColor = p.accent,
                                unfocusedLabelColor = p.textMuted,
                                cursorColor = p.accent,
                                focusedTextColor = p.textPrimary,
                                unfocusedTextColor = p.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Username
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it; onClearError() },
                            label = { Text("Username") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = p.textSecondary
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = p.textPrimary,
                                fontFamily = JetBrainsMonoFamily
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = p.inputBg,
                                unfocusedContainerColor = p.inputBg,
                                focusedBorderColor = p.accent,
                                unfocusedBorderColor = p.border,
                                focusedLabelColor = p.accent,
                                unfocusedLabelColor = p.textMuted,
                                cursorColor = p.accent,
                                focusedTextColor = p.textPrimary,
                                unfocusedTextColor = p.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("username_input")
                        )
                        Text(
                            text = "Default is usually root",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }

                    // Password
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it; onClearError() },
                            label = { Text("Password") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = p.textSecondary
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showPassword) "Hide password" else "Show password",
                                        tint = p.textSecondary
                                    )
                                }
                            },
                            singleLine = true,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = p.textPrimary,
                                fontFamily = JetBrainsMonoFamily
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { submit() }),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = p.inputBg,
                                unfocusedContainerColor = p.inputBg,
                                focusedBorderColor = p.accent,
                                unfocusedBorderColor = p.border,
                                focusedLabelColor = p.accent,
                                unfocusedLabelColor = p.textMuted,
                                cursorColor = p.accent,
                                focusedTextColor = p.textPrimary,
                                unfocusedTextColor = p.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("password_input")
                        )
                        Text(
                            text = "Your router admin password",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(p.danger.copy(alpha = 0.14f))
                                .border(1.dp, p.danger.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = errorMessage,
                                color = p.danger,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            if (sslPromptProfile != null) {
                                TextButton(
                                    onClick = onTrustSslAndRetry,
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text(
                                        text = "Trust & Connect",
                                        color = p.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = submit,
                        enabled = !isConnecting,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.accent,
                            contentColor = p.onAccent,
                            disabledContainerColor = p.pill,
                            disabledContentColor = p.textMuted
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_button")
                    ) {
                        if (isConnecting) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = p.onAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Connecting…", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Login,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Connect", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            TextButton(onClick = { showHelpDialog = true }) {
                Text(
                    text = "Need help?",
                    color = p.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "Made by BoseTech",
                style = MaterialTheme.typography.bodySmall,
                color = p.textMuted
            )
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = p.card,
            title = { Text("Connection Help", color = p.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "• Connect your phone to your router's Wi-Fi network.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.textSecondary
                    )
                    Text(
                        "• Enter the router IP address (such as 192.168.1.1) or full URL with port.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.textSecondary
                    )
                    Text(
                        "• If your router uses HTTPS with a local certificate, tap Trust & Connect when prompted.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.textSecondary
                    )
                }
            },
            confirmButton = {
                ConsolePrimaryButton("Got it", { showHelpDialog = false })
            }
        )
    }
}
