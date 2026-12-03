package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.ArgentinaTimeUtils
import com.example.ui.components.BarberiaCard
import com.example.ui.components.BarberiaLogo
import com.example.ui.components.StarRatingSelector
import com.example.ui.theme.BarberiaPalette
import com.example.ui.viewmodel.RatingScreenState

@Composable
fun RatingDeepLinkScreen(
    state: RatingScreenState,
    logoPath: String?,
    onSubmitRating: (stars: Int, comment: String) -> Unit,
    onClose: () -> Unit
) {
    var selectedStars by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            BarberiaPalette.CrimsonContainer.copy(alpha = 0.45f),
            BarberiaPalette.ObsidianBg
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BarberiaLogo(logoPath = logoPath, size = 78.dp)

            when (state) {
                RatingScreenState.Idle,
                RatingScreenState.Loading -> {
                    CircularProgressIndicator(color = BarberiaPalette.CrimsonPrimary)
                    Text(
                        text = "Verificando enlace individual...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BarberiaPalette.TextSecondary
                    )
                }

                is RatingScreenState.Ready -> {
                    Text(
                        text = state.shopName.uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = BarberiaPalette.PureWhite
                    )
                    BarberiaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Califica tu atención",
                                style = MaterialTheme.typography.headlineSmall,
                                color = BarberiaPalette.PureWhite,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "¿Cómo fue tu experiencia en nuestra barbería?",
                                style = MaterialTheme.typography.bodyLarge,
                                color = BarberiaPalette.TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${state.appointment.clientNameSnapshot} · ${state.appointment.serviceNameSnapshot} (${ArgentinaTimeUtils.formatIsoToDisplay(state.appointment.dateIso)})",
                                style = MaterialTheme.typography.labelMedium,
                                color = BarberiaPalette.TextMuted,
                                textAlign = TextAlign.Center
                            )

                            StarRatingSelector(
                                selectedStars = selectedStars,
                                onSelect = { selectedStars = it },
                                starSize = 42.dp
                            )

                            OutlinedTextField(
                                value = comment,
                                onValueChange = { comment = it },
                                label = { Text("Comentario opcional") },
                                placeholder = { Text("Contanos qué te pareció la atención...") },
                                minLines = 3,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rating_comment_input")
                            )

                            Button(
                                onClick = { onSubmitRating(selectedStars, comment) },
                                colors = ButtonDefaults.buttonColors(containerColor = BarberiaPalette.CrimsonPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("rating_submit_button")
                            ) {
                                Text("Enviar Calificación", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }

                is RatingScreenState.AlreadyRated -> {
                    BarberiaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = BarberiaPalette.StatusConfirmed,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Servicio ya calificado",
                                style = MaterialTheme.typography.headlineSmall,
                                color = BarberiaPalette.PureWhite,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Este enlace individual ya fue utilizado. Solo se permite una calificación por servicio.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = BarberiaPalette.TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            state.existingRating?.let {
                                StarRatingSelector(
                                    selectedStars = it.stars,
                                    onSelect = {},
                                    starSize = 26.dp,
                                    interactive = false
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                                Text("Volver a la app")
                            }
                        }
                    }
                }

                is RatingScreenState.Submitted -> {
                    BarberiaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = BarberiaPalette.StatusConfirmed,
                                modifier = Modifier.size(52.dp)
                            )
                            Text(
                                text = "¡Muchas gracias, ${state.rating.clientName}!",
                                style = MaterialTheme.typography.headlineSmall,
                                color = BarberiaPalette.PureWhite,
                                textAlign = TextAlign.Center
                            )
                            StarRatingSelector(
                                selectedStars = state.rating.stars,
                                onSelect = {},
                                starSize = 28.dp,
                                interactive = false
                            )
                            Text(
                                text = "Tu calificación fue registrada en ${state.shopName}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = BarberiaPalette.TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = onClose,
                                colors = ButtonDefaults.buttonColors(containerColor = BarberiaPalette.CrimsonPrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Finalizar")
                            }
                        }
                    }
                }

                RatingScreenState.NotFound -> {
                    BarberiaCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = BarberiaPalette.StatusCancelled,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Enlace no válido o expirado",
                                style = MaterialTheme.typography.headlineSmall,
                                color = BarberiaPalette.PureWhite,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "No encontramos un turno pendiente de calificación para este enlace.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = BarberiaPalette.TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                                Text("Volver")
                            }
                        }
                    }
                }
            }
        }
    }
}
