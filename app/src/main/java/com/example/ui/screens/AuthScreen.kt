package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.BrandConfig
import com.example.data.onGoogleSignInClicked
import com.example.ui.theme.ActionOrange
import com.example.ui.theme.ActionOrangeSoft
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardWhite
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusBlueSoft
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfaceBackground
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    // 0 = Email (Google Sign-In), 1 = Mobile OTP
    var authMethodTab by rememberSaveable { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var acceptedPolicies by remember { mutableStateOf(true) }

    var phoneInput by rememberSaveable { mutableStateOf("") }
    var otpInput by rememberSaveable { mutableStateOf("") }
    var verificationId by rememberSaveable { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var otpNotEnabledInConsole by remember { mutableStateOf(false) }

    fun normalizePhoneE164(raw: String): String {
        val cleaned = raw.replace(Regex("[\\s\\-()]"), "")
        return when {
            cleaned.startsWith("+") -> cleaned
            cleaned.length == 10 && cleaned.all { it.isDigit() } -> "+91$cleaned"
            cleaned.startsWith("91") && cleaned.length == 12 -> "+$cleaned"
            else -> cleaned
        }
    }

    fun signInWithPhoneCred(credential: PhoneAuthCredential) {
        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                Firebase.auth.signInWithCredential(credential).await()
                isLoading = false
                onAuthSuccess()
            } catch (e: Exception) {
                isLoading = false
                errorMessage = e.localizedMessage ?: "Failed to verify OTP code."
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBackground)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_paprgo_mark),
                                contentDescription = BrandConfig.BRAND_NAME,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = BrandConfig.BRAND_NAME,
                                style = MaterialTheme.typography.headlineMedium,
                                color = NavyPrimary
                            )
                            Text(
                                text = BrandConfig.TAGLINE,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Surface(shape = RoundedCornerShape(8.dp), color = ActionOrangeSoft) {
                        Text(
                            text = "Chennai Pilot",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFC25915),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner),
                    contentDescription = "PaprGo Print Before You Arrive",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp)
                        .clip(RoundedCornerShape(16.dp))
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Skip the Xerox queue.\nPrint before you arrive.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = NavyPrimary
                    )
                    Text(
                        text = "Sign in with Email or Mobile OTP. We collect your phone number for live pickup alerts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AuthFeatureRow(
                            icon = Icons.Filled.Timer,
                            tint = SuccessGreen,
                            bg = SuccessGreenSoft,
                            title = "30-Min Auto-Deletion",
                            caption = "Uploaded documents are permanently purged after pickup"
                        )
                        HorizontalDivider(color = BorderSubtle, thickness = 0.7.dp)
                        AuthFeatureRow(
                            icon = Icons.Filled.QrCode2,
                            tint = Color(0xFFC25915),
                            bg = ActionOrangeSoft,
                            title = "Express QR Pickup",
                            caption = "Single-use QR code & 6-digit OTP at the counter"
                        )
                        HorizontalDivider(color = BorderSubtle, thickness = 0.7.dp)
                        AuthFeatureRow(
                            icon = Icons.Filled.Lock,
                            tint = StatusBlue,
                            bg = StatusBlueSoft,
                            title = "Authorized Shop Access",
                            caption = "Access is revoked automatically if cancelled or rejected"
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = acceptedPolicies,
                        onCheckedChange = { acceptedPolicies = it },
                        colors = CheckboxDefaults.colors(checkedColor = NavyPrimary),
                        modifier = Modifier.testTag("terms_checkbox")
                    )
                    Text(
                        text = "I agree to the Terms, Privacy Policy & 30-min Document Retention Policy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                // Dual Sign-In Method Selector: Email vs Mobile OTP
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SurfaceBackground, RoundedCornerShape(12.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AuthMethodPill(
                                label = "Email",
                                icon = Icons.Filled.Email,
                                selected = authMethodTab == 0,
                                onClick = {
                                    authMethodTab = 0
                                    errorMessage = null
                                    statusMessage = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_tab_email")
                            )
                            AuthMethodPill(
                                label = "Mobile OTP",
                                icon = Icons.Filled.PhoneAndroid,
                                selected = authMethodTab == 1,
                                onClick = {
                                    authMethodTab = 1
                                    errorMessage = null
                                    statusMessage = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_tab_mobile_otp")
                            )
                        }

                        if (errorMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ErrorRedSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = errorMessage!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ErrorRed
                                    )
                                    if (otpNotEnabledInConsole) {
                                        TextButton(
                                            onClick = {
                                                authMethodTab = 0
                                                errorMessage = null
                                                otpNotEnabledInConsole = false
                                            }
                                        ) {
                                            Text(
                                                text = "Use Email Sign-In Instead",
                                                color = NavyPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (statusMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SuccessGreenSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = statusMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SuccessGreen,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (authMethodTab == 0) {
                            Text(
                                text = "Sign in with your Google Email. You will add your mobile number next for pickup alerts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Button(
                                onClick = {
                                    if (!acceptedPolicies) {
                                        errorMessage = "Please accept the Terms & Document Processing Policy to continue."
                                        return@Button
                                    }
                                    errorMessage = null
                                    isLoading = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isLoading = false
                                            onAuthSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = {
                                            isLoading = false
                                        }
                                    )
                                },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NavyPrimary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("google_sign_in_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = ActionOrange,
                                        strokeWidth = 2.5.dp
                                    )
                                } else {
                                    Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Sign in with Email (Google)",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = phoneInput,
                                onValueChange = { next ->
                                    phoneInput = next
                                    verificationId = null
                                    otpInput = ""
                                    statusMessage = null
                                    errorMessage = null
                                    otpNotEnabledInConsole = false
                                },
                                label = { Text("Mobile Number") },
                                placeholder = { Text("+91 9876543210") },
                                leadingIcon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = NavyPrimary) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NavyPrimary,
                                    unfocusedBorderColor = BorderSubtle
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_mobile_input")
                            )

                            Button(
                                onClick = {
                                    if (!acceptedPolicies) {
                                        errorMessage = "Please accept the Terms & Document Processing Policy to continue."
                                        return@Button
                                    }
                                    val normalized = normalizePhoneE164(phoneInput)
                                    if (!Regex("^\\+[1-9]\\d{7,14}$").matches(normalized)) {
                                        errorMessage = "Enter a valid 10-digit Indian mobile number or +country code."
                                        return@Button
                                    }
                                    val activity = context.findAuthActivity()
                                    if (activity == null) {
                                        errorMessage = "Unable to start OTP verification."
                                        return@Button
                                    }
                                    errorMessage = null
                                    otpNotEnabledInConsole = false
                                    isLoading = true
                                    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                                        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                                            signInWithPhoneCred(credential)
                                        }

                                        override fun onVerificationFailed(e: FirebaseException) {
                                            isLoading = false
                                            val code = (e as? FirebaseAuthException)?.errorCode
                                            if (code == "ERROR_OPERATION_NOT_ALLOWED") {
                                                otpNotEnabledInConsole = true
                                                errorMessage = "Mobile OTP sign-in is not yet enabled in Firebase Console (Authentication → Sign-in method → Phone). Enable it there or switch to Email sign-in."
                                            } else {
                                                errorMessage = e.localizedMessage ?: "Failed to send OTP."
                                            }
                                        }

                                        override fun onCodeSent(
                                            verId: String,
                                            token: PhoneAuthProvider.ForceResendingToken
                                        ) {
                                            verificationId = verId
                                            resendToken = token
                                            isLoading = false
                                            statusMessage = "6-digit OTP sent to $normalized"
                                        }
                                    }
                                    val options = PhoneAuthOptions.newBuilder(Firebase.auth)
                                        .setPhoneNumber(normalized)
                                        .setTimeout(60L, TimeUnit.SECONDS)
                                        .setActivity(activity)
                                        .setCallbacks(callbacks)
                                    resendToken?.let { options.setForceResendingToken(it) }
                                    PhoneAuthProvider.verifyPhoneNumber(options.build())
                                },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NavyPrimary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("auth_send_otp_btn")
                            ) {
                                if (isLoading && verificationId == null) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = ActionOrange,
                                        strokeWidth = 2.5.dp
                                    )
                                } else {
                                    Text(if (verificationId == null) "Send Mobile OTP" else "Resend OTP")
                                }
                            }

                            if (verificationId != null) {
                                OutlinedTextField(
                                    value = otpInput,
                                    onValueChange = { next ->
                                        if (next.length <= 6 && next.all { it.isDigit() }) {
                                            otpInput = next
                                        }
                                    },
                                    label = { Text("Enter 6-Digit OTP") },
                                    leadingIcon = { Icon(Icons.Filled.Pin, contentDescription = null, tint = NavyPrimary) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NavyPrimary,
                                        unfocusedBorderColor = BorderSubtle
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_otp_code_input")
                                )

                                Button(
                                    onClick = {
                                        val verId = verificationId ?: return@Button
                                        val code = otpInput.trim()
                                        if (code.length != 6) {
                                            errorMessage = "Please enter the 6-digit OTP code."
                                            return@Button
                                        }
                                        signInWithPhoneCred(PhoneAuthProvider.getCredential(verId, code))
                                    },
                                    enabled = !isLoading && otpInput.length == 6,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ActionOrange,
                                        contentColor = NavyDeep
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("auth_verify_otp_signin_btn")
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = NavyDeep,
                                            strokeWidth = 2.5.dp
                                        )
                                    } else {
                                        Text("Verify OTP & Sign In", fontWeight = FontWeight.Bold)
                                    }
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
private fun AuthMethodPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) NavyPrimary else Color.Transparent,
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) ActionOrange else TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else TextPrimary
            )
        }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    tint: Color,
    bg: Color,
    title: String,
    caption: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = bg,
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
            Text(caption, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

private tailrec fun Context.findAuthActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findAuthActivity()
    else -> null
}
