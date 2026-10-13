package com.tech.stream.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.ui.theme.PrimaryBlue
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Slate900
import com.tech.stream.ui.theme.White
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.viewmodel.AuthViewModel

@Composable
fun EmailVerificationScreen(
    onVerified: () -> Unit,
    onSignOut: () -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    val authState = authViewModel.authState.collectAsStateWithLifecycle().value

    LaunchedEffect(authState.isLoggedIn, authState.requiresEmailVerification) {
        if (authState.isLoggedIn && !authState.requiresEmailVerification) {
            onVerified()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = White)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    Icons.Default.Email,
                    contentDescription = null,
                    tint = PrimaryBlue
                )
                Text(
                    text = "Verify your email",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Slate900,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "We sent a confirmation link to ${authState.userEmail.orEmpty()}. Confirm your email, then tap refresh to continue.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                if (authState.isRestoring || authState.isLoading) {
                    CircularProgressIndicator(color = PrimaryBlueSolid)
                }

                Button(
                    onClick = { authViewModel.checkVerificationStatus() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlueSolid),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = White)
                    Spacer(modifier = Modifier.height(0.dp))
                    Text("Refresh Status", color = White)
                }

                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Color.Gray)
                    Text("Back to Login")
                }
            }
        }
    }
}
