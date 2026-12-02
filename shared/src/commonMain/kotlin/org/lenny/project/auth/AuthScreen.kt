package org.lenny.project.auth

import androidx.compose.ui.text.input.KeyboardCapitalization
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.auth_by_continuing_you_agree_to_lenny_s_terms_of_service_and
import lenny.shared.generated.resources.auth_icon
import lenny.shared.generated.resources.auth_password_visible_icon
import lenny.shared.generated.resources.auth_privacy_policy
import lenny.shared.generated.resources.auth_right_icon
import lenny.shared.generated.resources.auth_terms_of_service
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.not_visible_icon
import lenny.shared.generated.resources.right_main_icon
import lenny.shared.generated.resources.visible_icon
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.background
import org.lenny.project.theme.border
import org.lenny.project.theme.errorRed
import org.lenny.project.theme.lightRed
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.softSurface
import org.lenny.project.theme.text
import org.lenny.project.theme.text_gray
import org.lenny.project.utils.TopBar

val FieldShape = RoundedCornerShape(9.dp)
val CardShape = RoundedCornerShape(12.dp)


@Composable
fun AuthLayout(
    title: String,
    heading: String,
    description: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
    ) {
        TopBar(title = title, onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 24.dp, bottom = 32.dp)
        ) {
            Text(
                text = heading,
                fontSize = 23.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold,
                color = text
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = description,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = text_gray
            )

            Spacer(Modifier.height(24.dp))

            content()
        }
    }
}

@Composable
fun FieldLabel(
    label: String,
    trailing: String? = null,
    onTrailingClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = text
        )

        if (trailing != null) {
            Text(
                text = trailing,
                fontSize = 11.sp,
                color = primary,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable(onClick = onTrailingClick)
            )
        }
    }

    Spacer(Modifier.height(7.dp))
}

@Composable
fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: DrawableResource,
    isPassword: Boolean = false,
    isError: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    enabled: Boolean = true
) {
    var passwordVisible by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(FieldShape)
            .background(
                if (isError) lightRed
                else softSurface
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painter = painterResource(icon),
            stringResource(Res.string.auth_icon),
            modifier= Modifier.size(16.dp),
            tint = if (isError) errorRed else secondaryText)

        Spacer(Modifier.width(12.dp))

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
                fontSize = 13.sp,
                color = text
            ),
            cursorBrush = SolidColor(primary),
            visualTransformation = if (isPassword && !passwordVisible) {
                PasswordVisualTransformation()
            } else{
                VisualTransformation.None
            },
            keyboardOptions = KeyboardOptions(
                capitalization = if (!isPassword && keyboardType == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
                keyboardType = if (isPassword) {
                    KeyboardType.Password
                } else {
                    keyboardType
                }
            ),
            modifier = Modifier.weight(1f),
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontSize = 13.sp,
                            color = text_gray
                        )
                    }
                    innerTextField()
                }
            }
        )

        if (isPassword) {

            Icon(
                painter = painterResource(if(passwordVisible) Res.drawable.visible_icon else Res.drawable.not_visible_icon),
                stringResource(Res.string.auth_password_visible_icon),
                modifier = Modifier.size(20.dp).clickable(){
                    passwordVisible = !passwordVisible
                },
                tint = secondaryText
            )
        } else if (value.isNotEmpty() && !isError) {

            Icon(
                painterResource(Res.drawable.right_main_icon),
                stringResource(Res.string.auth_right_icon),
                tint = primary,
                modifier = Modifier.size(10.dp)
            )
        }
    }
}

@Composable
fun ErrorMessage(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FieldShape)
            .background(lightRed)
            .padding(11.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "ⓘ",
            color = errorRed,
            fontSize = 14.sp
        )

        Spacer(Modifier.width(7.dp))

        Text(
            text = message,
            color = errorRed,
            fontSize = 11.sp,
            lineHeight = 15.sp
        )
    }
}

@Composable
fun PrimaryButton(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = primary,
            contentColor = Color.White,
            disabledContainerColor = primary.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = Color.White
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun AuthFooter(
    onTermsClick: () -> Unit = {},
    onPrivacyClick: () -> Unit = {}
) {
    Spacer(Modifier.height(20.dp))

    Text(
        text = stringResource(Res.string.auth_by_continuing_you_agree_to_lenny_s_terms_of_service_and),
        fontSize = 10.sp,
        color = text_gray,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(Res.string.auth_terms_of_service),
            fontSize = 10.sp,
            color = primary,
            modifier = Modifier.clickable(onClick = onTermsClick)
        )

        Text(
            text = "   •   ",
            fontSize = 10.sp,
            color = text_gray
        )

        Text(
            text = stringResource(Res.string.auth_privacy_policy),
            fontSize = 10.sp,
            color = primary,
            modifier = Modifier.clickable(onClick = onPrivacyClick)
        )
    }
}







@Composable
fun OtpInput(
    code: String,
    onCodeChange: (String) -> Unit,
    enabled: Boolean = true
) {
    val focusRequester = remember { FocusRequester() }

    BasicTextField(
        value = code,
        enabled = enabled,
        onValueChange = {
            onCodeChange(it.filter(Char::isDigit).take(6))
        },
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword
        ),
        singleLine = true,
        textStyle = TextStyle(
            fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
            color = Color.Transparent,
            fontSize = 1.sp
        ),
        cursorBrush = SolidColor(
            Color.Transparent
        ),
        decorationBox = { innerTextField ->
            Box {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repeat(6) { index ->
                        val digit = code.getOrNull(index)?.toString() ?: ""
                        val active = index == code.length && code.length < 6

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (active) Color(0xFFE7EFED)
                                    else softSurface
                                )
                                .border(
                                    width = if (active) 1.dp else 0.dp,
                                    color = if (active) primary else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (digit.isNotEmpty()) {
                                    digit
                                } else if (active) {
                                    "▁"
                                } else {
                                    "•"
                                },
                                color = if (digit.isNotEmpty()) {
                                    text
                                } else if (active) {
                                    primary
                                } else {
                                    border
                                },
                                fontSize = if (digit.isNotEmpty()) 24.sp else 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Keep the actual text field focusable
                Box(
                    modifier = Modifier.size(1.dp)
                ) {
                    innerTextField()
                }
            }
        }
    )
}

@Composable
fun FeatureCard(
    title: String,
    description: String,
    icon: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CardShape)
            .background(softSurface)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = icon,
            fontSize = 17.sp,
            color = primary
        )

        Spacer(Modifier.width(9.dp))

        Column {
            Text(
                text = title,
                fontSize = 11.sp,
                color = text,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )

            Text(
                text = description,
                fontSize = 9.sp,
                color = text_gray,
                maxLines = 2,
                lineHeight = 12.sp
            )
        }
    }
}
fun maskPhoneNumber(phone: String): String {
    if (phone.length < 7) return phone

    return phone.take(5) + " ••• ••" + phone.takeLast(2)
}
