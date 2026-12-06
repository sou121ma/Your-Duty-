package com.soumajit.dutylite.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.soumajit.dutylite.R
import com.soumajit.dutylite.ui.components.LiteFooter
import com.soumajit.dutylite.ui.components.sanitizeDecimal
import com.soumajit.dutylite.ui.theme.DangerRed
import com.soumajit.dutylite.ui.theme.GreenDark
import com.soumajit.dutylite.ui.theme.GreenPrimary
import com.soumajit.dutylite.ui.theme.MintBackground
import com.soumajit.dutylite.ui.theme.PureWhite
import com.soumajit.dutylite.ui.theme.SoftGreenBorder
import com.soumajit.dutylite.ui.theme.TextMuted

@Composable
fun LiteRegistrationScreen(
    onRegister: (fullName: String, mobile: String, dailyWage: Double) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var dailyWage by remember { mutableStateOf("700") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MintBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.register_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = GreenDark
        )
        Text(
            text = stringResource(R.string.register_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = BorderStroke(1.dp, SoftGreenBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; error = null },
                    label = { Text(stringResource(R.string.label_full_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth().testTag("lite_reg_name")
                )
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it.filter(Char::isDigit).take(13); error = null },
                    label = { Text(stringResource(R.string.label_mobile)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("lite_reg_mobile")
                )
                OutlinedTextField(
                    value = dailyWage,
                    onValueChange = { dailyWage = sanitizeDecimal(it); error = null },
                    label = { Text(stringResource(R.string.label_daily_wages)) },
                    prefix = { Text("₹ ") },
                    supportingText = { Text("Default ₹700. Editable anytime in Settings.") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("lite_reg_wage")
                )

                if (error != null) {
                    Text(text = error!!, style = MaterialTheme.typography.bodySmall, color = DangerRed)
                }

                Button(
                    onClick = {
                        val name = fullName.trim()
                        val digits = mobile.filter(Char::isDigit)
                        val wage = dailyWage.toDoubleOrNull()
                        when {
                            name.length < 2 -> error = "Please enter your full name."
                            digits.length < 10 -> error = "Please enter a valid 10-digit mobile number."
                            wage == null || wage <= 0.0 -> error = "Enter a valid daily wage amount."
                            else -> onRegister(name, digits, wage)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("lite_reg_submit")
                ) {
                    Text(stringResource(R.string.action_get_started), fontWeight = FontWeight.Bold)
                }

                Text(
                    text = "100% offline • Saved securely on your device • No login required",
                    style = MaterialTheme.typography.labelSmall,
                    color = GreenPrimary
                )
            }
        }

        LiteFooter()
    }
}
