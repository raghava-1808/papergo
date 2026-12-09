package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Patterns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.example.data.UserProfile
import com.example.data.signOut
import com.example.ui.theme.ActionOrange
import com.example.ui.theme.ActionOrangeSoft
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardWhite
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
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
fun ContactVerificationScreen(
    profile: UserProfile?,
    onCompleteVerification: (email: String, emailVerified: Boolean, phone: String, phoneVerified: Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val firebaseUser = Firebase.auth.currentUser

    val initialPhone = profile?.phone?.takeIf { it.isNotBlank() }
        ?: firebaseUser?.phoneNumber?.takeIf { it.isNotBlank() }.orEmpty()
    val initialPhoneVerified = profile?.phoneVerified == true ||
        (!firebaseUser?.phoneNumber.isNullOrBlank() && firebaseUser?.phoneNumber == initialPhone)

    var emailInput by remember { mutableStateOf(profile?.email.orEmpty()) }
    var emailVerified by remember { mutableStateOf(profile?.emailVerified == true) }
    var emailStatusNote by remember { mutableStateOf<String?>(null) }
    var emailSentWaitingCheck by remember { mutableStateOf(false) }
    var emailLoading by remember { mutableStateOf(false) }

    var phoneInput by remember { mutableStateOf(initialPhone) }
    var phoneVerified by remember { mutableStateOf(initialPhoneVerified) }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var phoneLoading by remember { mutableStateOf(false) }
    var phoneStatusNote by remember {
        mutableStateOf(
            if (initialPhoneVerified) "Mobile number verified during OTP sign-in." else null
        )
    }

    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun normalizePhoneE164(raw: String): String {
        val cleaned = raw.replace(Regex("[\\s\\-()]"), "")
        return when {
            cleaned.startsWith("+") -> cleaned
            cleaned.length == 10 && cleaned.all { it.isDigit() } -> "+91$cleaned"
            cleaned.startsWith("91") && cleaned.length == 12 -> "+$cleaned"
            else -> cleaned
        }
    }

    fun applyVerifiedPhoneCredential(credential: PhoneAuthCredential, normalizedPhone: String) {
        val user = Firebase.auth.currentUser ?: return
        scope.launch {
            phoneLoading = true
            errorMessage = null
            try {
                user.updatePhoneNumber(credential).await()
                phoneVerified = true
                phoneLoading = false
                phoneStatusNote = "Mobile number verified via OTP."
                if (emailVerified || Patterns.EMAIL_ADDRESS.matcher(emailInput.trim()).matches()) {
                    val trimmed = emailInput.trim()
                    if (trimmed.isNotBlank() && emailVerified) {
                        onCompleteVerification(trimmed, true, normalizedPhone, true)
                    }
                }
            } catch (e: Exception) {
                phoneLoading = false
                errorMessage = e.localizedMessage ?: "Failed to verify OTP credential."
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with PaprGo mark and Switch Account
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_paprgo_mark),
                            contentDescription = BrandConfig.BRAND_NAME,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(3.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Verify Your Account", style = MaterialTheme.typography.titleLarge, color = NavyPrimary)
                        Text("Required before opening ${BrandConfig.BRAND_NAME}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
                TextButton(
                    onClick = { signOut(credentialManager, scope) },
                    modifier = Modifier.testTag("verification_sign_out_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sign Out", color = ErrorRed, style = MaterialTheme.typography.labelMedium)
                }
            }

            // Step 1: Email ID & Email Verification
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, if (emailVerified) SuccessGreen.copy(alpha = 0.4f) else BorderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Email, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("1. Email ID Verification", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                        }
                        StatusBadge(verified = emailVerified)
                    }

                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { next ->
                            emailInput = next
                            val userEmail = Firebase.auth.currentUser?.email
                            val userVerified = Firebase.auth.currentUser?.isEmailVerified == true
                            emailVerified = userVerified && next.trim().equals(userEmail, ignoreCase = true)
                            emailSentWaitingCheck = false
                            emailStatusNote = null
                        },
                        label = { Text("Email Address") },
                        placeholder = { Text("you@example.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NavyPrimary,
                            unfocusedBorderColor = BorderSubtle
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("verify_email_input")
                    )

                    Text(
                        text = if (phoneVerified) {
                            "Required for order receipts (link verification optional since Mobile OTP is verified)"
                        } else {
                            "Verify your email ID via Google or verification link"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    if (emailStatusNote != null) {
                        Text(
                            text = emailStatusNote!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (emailVerified) SuccessGreen else NavyPrimary
                        )
                    }

                    if (!emailVerified) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val trimmed = emailInput.trim()
                                    if (!Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
                                        errorMessage = "Please enter a valid email address."
                                        return@Button
                                    }
                                    val user = Firebase.auth.currentUser
                                    if (user == null) {
                                        errorMessage = "Please sign in with Google first."
                                        return@Button
                                    }
                                    errorMessage = null
                                    emailLoading = true
                                    scope.launch {
                                        try {
                                            user.reload().await()
                                            if (user.email.equals(trimmed, ignoreCase = true) && user.isEmailVerified) {
                                                emailVerified = true
                                                emailSentWaitingCheck = false
                                                emailStatusNote = "Email verified via your account."
                                            } else if (user.email.equals(trimmed, ignoreCase = true)) {
                                                user.sendEmailVerification().await()
                                                emailSentWaitingCheck = true
                                                emailStatusNote = "Verification email sent to $trimmed. Open the link and tap Check Status."
                                            } else {
                                                user.verifyBeforeUpdateEmail(trimmed).await()
                                                emailSentWaitingCheck = true
                                                emailStatusNote = "Verification link sent to $trimmed. Open the link and tap Check Status."
                                            }
                                        } catch (e: Exception) {
                                            errorMessage = e.localizedMessage ?: "Failed to verify email address."
                                        } finally {
                                            emailLoading = false
                                        }
                                    }
                                },
                                enabled = !emailLoading,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("verify_email_btn")
                            ) {
                                if (emailLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ActionOrange, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Filled.MarkEmailRead, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (emailSentWaitingCheck) "Resend Link" else "Verify Email")
                                }
                            }

                            if (emailSentWaitingCheck) {
                                OutlinedButton(
                                    onClick = {
                                        val user = Firebase.auth.currentUser ?: return@OutlinedButton
                                        emailLoading = true
                                        scope.launch {
                                            try {
                                                user.reload().await()
                                                if (user.isEmailVerified && user.email.equals(emailInput.trim(), ignoreCase = true)) {
                                                    emailVerified = true
                                                    emailSentWaitingCheck = false
                                                    emailStatusNote = "Email verified!"
                                                } else {
                                                    emailStatusNote = "Still pending. Please click the verification link in your inbox."
                                                }
                                            } catch (e: Exception) {
                                                errorMessage = e.localizedMessage ?: "Could not check verification status."
                                            } finally {
                                                emailLoading = false
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("check_email_status_btn")
                                ) {
                                    Text("Check Status")
                                }
                            }
                        }
                    }
                }
            }

            // Step 2: Phone Number & OTP Verification
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, if (phoneVerified) SuccessGreen.copy(alpha = 0.4f) else BorderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("2. Mobile & OTP Verification", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                        }
                        StatusBadge(verified = phoneVerified)
                    }

                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { next ->
                            phoneInput = next
                            val normalized = normalizePhoneE164(next)
                            val linked = Firebase.auth.currentUser?.phoneNumber
                            phoneVerified = !linked.isNullOrBlank() && linked == normalized
                            verificationId = null
                            otpCode = ""
                            phoneStatusNote = null
                        },
                        label = { Text("Mobile Number") },
                        placeholder = { Text("+91 9876543210") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NavyPrimary,
                            unfocusedBorderColor = BorderSubtle
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("verify_phone_input")
                    )

                    if (emailVerified && !phoneVerified) {
                        Text(
                            text = "Enter your 10-digit mobile number for pickup alerts. You can verify via OTP or continue directly with your verified email.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    if (phoneStatusNote != null) {
                        Text(
                            text = phoneStatusNote!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (phoneVerified) SuccessGreen else NavyPrimary
                        )
                    }

                    if (!phoneVerified) {
                        Button(
                            onClick = {
                                val normalized = normalizePhoneE164(phoneInput)
                                if (!Regex("^\\+[1-9]\\d{7,14}$").matches(normalized)) {
                                    errorMessage = "Enter a valid 10-digit Indian mobile number or +country code."
                                    return@Button
                                }
                                val activity = context.findActivity()
                                if (activity == null) {
                                    errorMessage = "Unable to access Activity for OTP verification."
                                    return@Button
                                }
                                errorMessage = null
                                phoneLoading = true
                                val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                                    override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                                        applyVerifiedPhoneCredential(credential, normalized)
                                    }

                                    override fun onVerificationFailed(e: FirebaseException) {
                                        phoneLoading = false
                                        val code = (e as? FirebaseAuthException)?.errorCode
                                        errorMessage = if (code == "ERROR_OPERATION_NOT_ALLOWED") {
                                            "Phone OTP sign-in is not enabled yet in Firebase Console (Authentication → Sign-in method → Phone) for this project."
                                        } else {
                                            e.localizedMessage ?: "Failed to send OTP."
                                        }
                                    }

                                    override fun onCodeSent(
                                        verId: String,
                                        token: PhoneAuthProvider.ForceResendingToken
                                    ) {
                                        verificationId = verId
                                        resendToken = token
                                        phoneLoading = false
                                        phoneStatusNote = "OTP sent to $normalized."
                                    }
                                }
                                val optionsBuilder = PhoneAuthOptions.newBuilder(Firebase.auth)
                                    .setPhoneNumber(normalized)
                                    .setTimeout(60L, TimeUnit.SECONDS)
                                    .setActivity(activity)
                                    .setCallbacks(callbacks)
                                resendToken?.let { optionsBuilder.setForceResendingToken(it) }
                                PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
                            },
                            enabled = !phoneLoading,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("send_otp_btn")
                        ) {
                            if (phoneLoading && verificationId == null) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ActionOrange, strokeWidth = 2.dp)
                            } else {
                                Text(if (verificationId == null) "Send OTP" else "Resend OTP")
                            }
                        }

                        if (verificationId != null) {
                            HorizontalDivider(color = BorderSubtle, thickness = 0.8.dp)
                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = { if (it.length <= 6 && it.all { ch -> ch.isDigit() }) otpCode = it },
                                label = { Text("Enter 6-Digit OTP") },
                                leadingIcon = { Icon(Icons.Filled.Pin, contentDescription = null, tint = NavyPrimary) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NavyPrimary,
                                    unfocusedBorderColor = BorderSubtle
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("otp_code_input")
                            )

                            Button(
                                onClick = {
                                    val verId = verificationId ?: return@Button
                                    val code = otpCode.trim()
                                    if (code.length != 6) {
                                        errorMessage = "Please enter the 6-digit OTP code."
                                        return@Button
                                    }
                                    val credential = PhoneAuthProvider.getCredential(verId, code)
                                    applyVerifiedPhoneCredential(credential, normalizePhoneE164(phoneInput))
                                },
                                enabled = !phoneLoading && otpCode.length == 6,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ActionOrange, contentColor = NavyDeep),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("verify_otp_btn")
                            ) {
                                if (phoneLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NavyDeep, strokeWidth = 2.dp)
                                } else {
                                    Text("Verify OTP", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ErrorRedSoft,
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            val validEmailReady = Patterns.EMAIL_ADDRESS.matcher(emailInput.trim()).matches()
            val validPhoneReady = Regex("^\\+[1-9]\\d{7,14}$").matches(normalizePhoneE164(phoneInput))
            val canProceedToApp = validEmailReady && validPhoneReady && (emailVerified || phoneVerified)

            Button(
                onClick = {
                    val trimmedEmail = emailInput.trim()
                    val normalizedPhone = normalizePhoneE164(phoneInput)
                    if (!Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
                        errorMessage = "Please enter a valid email address."
                        return@Button
                    }
                    if (!Regex("^\\+[1-9]\\d{7,14}$").matches(normalizedPhone)) {
                        errorMessage = "Please enter a valid 10-digit mobile number or +country code."
                        return@Button
                    }
                    if (!emailVerified && !phoneVerified) {
                        errorMessage = "Please verify at least your email ID or your mobile number via OTP."
                        return@Button
                    }
                    errorMessage = null
                    onCompleteVerification(trimmedEmail, emailVerified, normalizedPhone, phoneVerified)
                },
                enabled = canProceedToApp,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ActionOrange,
                    contentColor = NavyDeep,
                    disabledContainerColor = BorderSubtle,
                    disabledContentColor = TextSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("continue_after_verification_btn")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Continue to ${BrandConfig.BRAND_NAME}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun StatusBadge(verified: Boolean) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (verified) SuccessGreenSoft else ActionOrangeSoft
    ) {
        Text(
            text = if (verified) "Verified" else "Required",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (verified) SuccessGreen else Color(0xFFC25915),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
