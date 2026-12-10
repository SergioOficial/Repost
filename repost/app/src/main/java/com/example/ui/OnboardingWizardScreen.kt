package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AccountType
import com.example.model.PendingRegistrationDraft
import com.example.model.RpostCategories
import com.example.model.RpostLanguage
import com.example.ui.theme.BadgeGreen
import com.example.viewmodel.UsernameAvailability
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingWizardScreen(
    initialDraft: PendingRegistrationDraft? = null,
    googleEmailHint: String = "",
    googleDisplayNameHint: String = "",
    usernameAvailability: UsernameAvailability,
    isSubmitting: Boolean,
    isAgeValid: (String) -> Boolean,
    onCheckUsername: (String) -> Unit,
    onCompleteRegistration: (
        username: String,
        displayName: String,
        bio: String,
        birthDateIso: String,
        avatarUri: String,
        accountType: AccountType,
        defaultLanguage: RpostLanguage,
        interestCategories: List<String>
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }

    val initialBirthParts = remember(initialDraft?.birthDateIso) {
        (initialDraft?.birthDateIso ?: "2000-05-15").split("-")
    }

    // Step 1
    var username by remember(initialDraft?.username) { mutableStateOf(initialDraft?.username.orEmpty()) }
    var displayName by remember(initialDraft?.displayName, googleDisplayNameHint) {
        mutableStateOf(
            initialDraft?.displayName?.takeIf { it.isNotBlank() } ?: googleDisplayNameHint.take(50)
        )
    }
    var accountType by remember(initialDraft?.accountType) {
        mutableStateOf(initialDraft?.accountType ?: AccountType.USER)
    }

    // Step 2
    var birthYear by remember { mutableStateOf(initialBirthParts.getOrNull(0) ?: "2000") }
    var birthMonth by remember { mutableStateOf(initialBirthParts.getOrNull(1) ?: "05") }
    var birthDay by remember { mutableStateOf(initialBirthParts.getOrNull(2) ?: "15") }
    var bio by remember(initialDraft?.bio) { mutableStateOf(initialDraft?.bio.orEmpty()) }
    var avatarUri by remember(initialDraft?.avatarUri) { mutableStateOf(initialDraft?.avatarUri.orEmpty()) }

    // Step 3
    var selectedLanguage by remember(initialDraft?.defaultLanguage) {
        mutableStateOf(initialDraft?.defaultLanguage ?: RpostLanguage.ES)
    }
    var selectedCategories by remember(initialDraft?.interestCategories) {
        mutableStateOf(
            initialDraft?.interestCategories?.takeIf { it.isNotEmpty() }?.toSet()
                ?: setOf("Tecnología", "Ciencia", "Actualidad")
        )
    }

    if (step > 1) {
        BackHandler { step -= 1 }
    }

    val birthDateIso = remember(birthYear, birthMonth, birthDay) {
        val y = birthYear.trim().padStart(4, '0')
        val m = birthMonth.trim().padStart(2, '0')
        val d = birthDay.trim().padStart(2, '0')
        "$y-$m-$d"
    }
    val ageOk = isAgeValid(birthDateIso)

    // Debounced real-time username availability check
    LaunchedEffect(username) {
        if (username.isNotBlank()) {
            delay(350)
            onCheckUsername(username)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            avatarUri = uri.toString()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 520.dp)) {
            Text(
                text = "Completa tu perfil en RPOST",
                style = MaterialTheme.typography.headlineMedium
            )
            if (googleEmailHint.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Cuenta vinculada: $googleEmailHint",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Paso $step de 3",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { step / 3f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
            Spacer(modifier = Modifier.height(20.dp))

            when (step) {
                1 -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("1. Identidad y tipo de cuenta", style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Elige un @usuario único sin espacios (letras, números o _).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedTextField(
                                value = username,
                                onValueChange = { input ->
                                    username = input.replace(" ", "")
                                },
                                label = { Text("Nombre de usuario") },
                                prefix = { Text("@") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_username_input")
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            when (usernameAvailability) {
                                UsernameAvailability.Checking -> Text(
                                    "Verificando disponibilidad...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                UsernameAvailability.Available -> Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = BadgeGreen, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Disponible", style = MaterialTheme.typography.labelSmall, color = BadgeGreen)
                                }
                                UsernameAvailability.Taken -> Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Ese usuario ya está ocupado", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                }
                                is UsernameAvailability.Invalid -> Text(
                                    usernameAvailability.reason,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                UsernameAvailability.Idle -> Unit
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { if (it.length <= 50) displayName = it },
                                label = { Text("Nombre") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_displayname_input")
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            Text("Tipo de cuenta", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            AccountTypeSelectorRow(
                                selected = accountType,
                                onSelect = { accountType = it }
                            )

                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = { step = 2 },
                                enabled = usernameAvailability == UsernameAvailability.Available && displayName.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("onboarding_next_1")
                            ) {
                                Text("Siguiente: Información personal")
                            }
                        }
                    }
                }

                2 -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("2. Información personal", style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                RpostAvatar(
                                    avatarUri = avatarUri,
                                    displayName = displayName.ifBlank { username },
                                    size = 64.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                OutlinedButton(
                                    onClick = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("onboarding_pick_avatar")
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Foto de perfil (opcional)")
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                "Fecha de nacimiento (mínimo 13 años)",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = birthDay,
                                    onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) birthDay = it },
                                    label = { Text("Día") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = birthMonth,
                                    onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) birthMonth = it },
                                    label = { Text("Mes") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = birthYear,
                                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) birthYear = it },
                                    label = { Text("Año") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.3f)
                                )
                            }
                            if (!ageOk) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Debes tener al menos 13 años válidos para continuar.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedTextField(
                                value = bio,
                                onValueChange = { if (it.length <= 160) bio = it },
                                label = { Text("Descripción de tu perfil (${bio.length}/160)") },
                                minLines = 3,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_bio_input")
                            )

                            Spacer(modifier = Modifier.height(18.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { step = 1 },
                                    modifier = Modifier.weight(1f).height(50.dp)
                                ) {
                                    Text("Atrás")
                                }
                                Button(
                                    onClick = { step = 3 },
                                    enabled = ageOk,
                                    modifier = Modifier
                                        .weight(1.5f)
                                        .height(50.dp)
                                        .testTag("onboarding_next_2")
                                ) {
                                    Text("Siguiente: Preferencias")
                                }
                            }
                        }
                    }
                }

                3 -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Language, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("3. Idioma e intereses", style = MaterialTheme.typography.titleLarge)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "Idioma predeterminado (traducción automática en 9 idiomas):",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RpostLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = selectedLanguage == lang,
                                        onClick = { selectedLanguage = lang },
                                        label = { Text("${lang.displayName} (${lang.nativeName})") }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Categorías de interés para tu feed \"Para ti\":",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RpostCategories.generalCategories.forEach { cat ->
                                    val selected = cat in selectedCategories
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            selectedCategories = if (selected && selectedCategories.size > 1) {
                                                selectedCategories - cat
                                            } else {
                                                selectedCategories + cat
                                            }
                                        },
                                        label = { Text(cat) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Al crear tu cuenta seguirás automáticamente a @RpostOficial y evaluaremos si obtienes la insignia Verde Fundador (primeros 50 usuarios).",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { step = 2 },
                                    enabled = !isSubmitting,
                                    modifier = Modifier.weight(1f).height(50.dp)
                                ) {
                                    Text("Atrás")
                                }
                                Button(
                                    onClick = {
                                        onCompleteRegistration(
                                            username,
                                            displayName,
                                            bio,
                                            birthDateIso,
                                            avatarUri,
                                            accountType,
                                            selectedLanguage,
                                            selectedCategories.toList()
                                        )
                                    },
                                    enabled = !isSubmitting && selectedCategories.isNotEmpty(),
                                    modifier = Modifier
                                        .weight(1.5f)
                                        .height(50.dp)
                                        .testTag("onboarding_finish_button")
                                ) {
                                    if (isSubmitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Text("Finalizar registro")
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
fun AccountTypeSelectorRow(
    selected: AccountType,
    onSelect: (AccountType) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AccountTypeOptionCard(
            title = "Usuario",
            subtitle = "Hasta 280 car. por post",
            icon = Icons.Rounded.Person,
            isSelected = selected == AccountType.USER,
            onClick = { onSelect(AccountType.USER) },
            modifier = Modifier
                .weight(1f)
                .testTag("account_type_user")
        )
        AccountTypeOptionCard(
            title = "Profesional",
            subtitle = "1000 car. · Stats · Promos",
            icon = Icons.Rounded.WorkOutline,
            isSelected = selected == AccountType.PROFESSIONAL,
            onClick = { onSelect(AccountType.PROFESSIONAL) },
            modifier = Modifier
                .weight(1f)
                .testTag("account_type_professional")
        )
    }
}

@Composable
private fun AccountTypeOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
