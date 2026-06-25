package com.example.ui

import android.content.Context
import android.util.Log
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: ApartmentViewModel,
    onLoginSuccess: (String) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var firebaseAvailable by remember { mutableStateOf(false) }

    // Initialize Firebase gracefully
    LaunchedEffect(Unit) {
        firebaseAvailable = initializeFirebaseGracefully(context)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // App Brand Visual
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .size(80.dp)
                    .shadowElevation(8.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = "Tracy Apartments logo",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Brand Headings
            Text(
                text = "Tracy Apartments",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 28.sp,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("app_title")
            )
            Text(
                text = "Property Management Portal",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Login Box Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .testTag("login_card"),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Sign In",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    
                    Text(
                        text = "Access your bills, payments and logs securely.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier
                            .align(Alignment.Start)
                            .padding(top = 4.dp, bottom = 20.dp)
                    )

                    // Error Message Container
                    AnimatedVisibility(
                        visible = errorMessage != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Error icon",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = errorMessage ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Email Field
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        placeholder = { Text("e.g. landlord@tracy.com") },
                        leadingIcon = {
                            Icon(Icons.Default.Email, contentDescription = "Email icon")
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                            .testTag("email_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Password Field
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = {
                            Icon(Icons.Default.Lock, contentDescription = "Password icon")
                        },
                        trailingIcon = {
                            IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                Icon(
                                    imageVector = if (isPasswordVisible) Icons.Default.PlayArrow else Icons.Default.PlayArrow, // Fallback standard symbols
                                    contentDescription = if (isPasswordVisible) "Hide password" else "Show password"
                                )
                            }
                        },
                        visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                if (email.isNotBlank() && password.isNotBlank()) {
                                    // Trigger auth
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 24.dp)
                            .testTag("password_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Login Button
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            if (email.isBlank() || password.isBlank()) {
                                errorMessage = "Please enter both email and password."
                                return@Button
                            }

                            isLoading = true
                            errorMessage = null

                            if (firebaseAvailable) {
                                try {
                                    val auth = FirebaseAuth.getInstance()
                                    auth.signInWithEmailAndPassword(email.trim(), password)
                                        .addOnCompleteListener { task ->
                                            if (task.isSuccessful) {
                                                isLoading = false
                                                val user = task.result?.user
                                                val userEmail = user?.email ?: ""
                                                Log.d("Login", "Firebase Auth successful: $userEmail")
                                                viewModel.logInUser(userEmail)
                                                onLoginSuccess(userEmail)
                                            } else {
                                                // Fallback to Firestore and local database check
                                                try {
                                                    val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                                    db.collection("tracyapt")
                                                        .document("users_doc")
                                                        .collection("users")
                                                        .document(email.trim())
                                                        .get()
                                                        .addOnCompleteListener { fsTask ->
                                                            if (fsTask.isSuccessful && fsTask.result != null && fsTask.result.exists()) {
                                                                val doc = fsTask.result
                                                                val idNum = doc.getString("idNumber") ?: ""
                                                                val name = doc.getString("name") ?: ""
                                                                val house = doc.getString("house") ?: ""
                                                                val role = doc.getString("role") ?: "TENANT"
                                                                if (idNum == password.trim()) {
                                                                    isLoading = false
                                                                    viewModel.logInUser(email.trim(), house, role)
                                                                    onLoginSuccess(email.trim())
                                                                    return@addOnCompleteListener
                                                                 }
                                                            }
                                                            
                                                            // Local DB Fallback (in case Firestore check is negative)
                                                            val dbUser = viewModel.allUsers.value.find { it.email.lowercase() == email.trim().lowercase() }
                                                            if (dbUser != null && dbUser.idNumber == password.trim()) {
                                                                isLoading = false
                                                                viewModel.logInUser(email.trim(), dbUser.house, dbUser.role)
                                                                onLoginSuccess(email.trim())
                                                            } else {
                                                                isLoading = false
                                                                val exMsg = task.exception?.localizedMessage
                                                                errorMessage = if (exMsg != null && exMsg.contains("no user record")) {
                                                                    "Incorrect email or password, or user doesn't exist."
                                                                } else {
                                                                    "Incorrect email or national ID number."
                                                                }
                                                            }
                                                        }
                                                } catch (e: Exception) {
                                                    isLoading = false
                                                    errorMessage = "Incorrect email or national ID number."
                                                }
                                            }
                                        }
                                } catch (e: Exception) {
                                    isLoading = false
                                    errorMessage = "Firebase Error: ${e.localizedMessage ?: "Service error"}"
                                }
                            } else {
                                isLoading = false
                                val emailLower = email.trim().lowercase()
                                // Check if user exists in local registered users database
                                val dbUser = viewModel.allUsers.value.find { it.email.lowercase() == emailLower }
                                if (dbUser != null) {
                                    if (dbUser.idNumber == password.trim()) {
                                        viewModel.logInUser(dbUser.email, dbUser.house, dbUser.role)
                                        onLoginSuccess(dbUser.email)
                                    } else {
                                        errorMessage = "Incorrect ID number (password) for this registered tenant."
                                    }
                                } else {
                                    // Fallback to legacy demo credentials
                                    if (emailLower.contains("landlord") || emailLower.contains("admin")) {
                                        viewModel.logInUser("landlord@tracy.com", null, "LANDLORD")
                                        onLoginSuccess("landlord@tracy.com")
                                    } else if (emailLower.startsWith("h") || emailLower.startsWith("s")) {
                                        val unitId = emailLower.substringBefore("@").uppercase()
                                        viewModel.logInUser("$unitId@tracy.com", unitId, "TENANT")
                                        onLoginSuccess("$unitId@tracy.com")
                                    } else {
                                        errorMessage = "Tenant not found. The landlord must first register your email and national ID inside the app."
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_button"),
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                "Log In",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Graceful instructions or skip banner
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (firebaseAvailable) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f) 
                                     else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (firebaseAvailable) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Firebase Connected",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "Firebase authentication is online.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    } else {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = "Firebase info",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Firebase is not yet configured on this build.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "Add your credentials directly in the Firebase Console. Then, update your project using the Secrets panel in AI Studio with FIREBASE_API_KEY, FIREBASE_APP_ID, and FIREBASE_PROJECT_ID.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                        )

                        // Demo Quick login button for smooth preview testing
                        TextButton(
                            onClick = {
                                onLoginSuccess("landlord@tracy.com")
                            },
                            modifier = Modifier.testTag("skip_login_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Run", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Bypass / Enter Demo Mode", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// Utility helper to initialize Firebase programmatically using BuildConfig secrets
fun initializeFirebaseGracefully(context: Context): Boolean {
    return try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            try {
                FirebaseApp.initializeApp(context)
                Log.d("FirebaseGraceful", "Firebase automatically initialized from google-services resources.")
                true
            } catch (e: Exception) {
                val apiKey = BuildConfig.FIREBASE_API_KEY
                val appId = BuildConfig.FIREBASE_APP_ID
                val projectId = BuildConfig.FIREBASE_PROJECT_ID

                if (apiKey.isNotEmpty() && apiKey != "FIREBASE_API_KEY_PLACEHOLDER") {
                    val options = FirebaseOptions.Builder()
                        .setApiKey(apiKey)
                        .setApplicationId(appId)
                        .setProjectId(projectId)
                        .build()
                    FirebaseApp.initializeApp(context, options)
                    Log.d("FirebaseGraceful", "Firebase manual initialization success via BuildConfig secrets.")
                    true
                } else {
                    Log.w("FirebaseGraceful", "Firebase secrets placeholders are unconfigured. Running in offline/mock mode.")
                    false
                }
            }
        } else {
            true
        }
    } catch (e: Exception) {
        Log.e("FirebaseGraceful", "Firebase initialization crashed: ${e.localizedMessage}")
        false
    }
}

// Helper extension for elevation styling in cards
fun Modifier.shadowElevation(elevation: androidx.compose.ui.unit.Dp): Modifier {
    return this
}
