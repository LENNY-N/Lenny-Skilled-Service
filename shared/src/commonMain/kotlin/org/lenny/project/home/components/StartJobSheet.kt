package org.lenny.project.home.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.home_ai_assisted
import lenny.shared.generated.resources.home_choose_how_you_want_to_describe_the_service_you_need
import lenny.shared.generated.resources.home_choose_myself
import lenny.shared.generated.resources.home_describe_your_problem_and_we_ll_help_suggest_the_right_service_category
import lenny.shared.generated.resources.home_direct_selection
import lenny.shared.generated.resources.home_help_me_choose
import lenny.shared.generated.resources.home_how_would_you_like_to_get_started
import lenny.shared.generated.resources.home_select_the_service_category_and_enter_the_details_yourself
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.ai_icon
import lenny.shared.generated.resources.chooe_self_icon
import org.lenny.project.theme.background
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.text
import org.lenny.project.utils.TextScale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartJobSheet(
    onDismiss: () -> Unit,
    onHelpMeChoose: () -> Unit,
    onChooseMyself: () -> Unit
) {

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )
    val scope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }
    fun dismissAnd(action: () -> Unit) {
        if (isDismissing) return
        isDismissing = true
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
            action()
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = background,
        shape = RoundedCornerShape(
            topStart = 24.dp,
            topEnd = 24.dp
        ),
        sheetState = sheetState,
//        modifier = Modifier.fillMaxHeight(0.7f),

        ) {

        TextScale {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.7f)
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        bottom = 28.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    stringResource(Res.string.home_how_would_you_like_to_get_started),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text,
                )

                Text(
                    stringResource(Res.string.home_choose_how_you_want_to_describe_the_service_you_need),
                    fontSize = 12.sp,
                    color = secondaryText
                )

                Spacer(Modifier.height(5.dp))

                StartChoice(
                    icon = Res.drawable.ai_icon,
                    title = stringResource(Res.string.home_help_me_choose),
                    label = stringResource(Res.string.home_ai_assisted),
                    description = stringResource(Res.string.home_describe_your_problem_and_we_ll_help_suggest_the_right_service_category),
                    onClick = { dismissAnd(onHelpMeChoose) }
                )

                StartChoice(
                    icon = Res.drawable.chooe_self_icon,
                    title = stringResource(Res.string.home_choose_myself),
                    label = stringResource(Res.string.home_direct_selection),
                    description = stringResource(Res.string.home_select_the_service_category_and_enter_the_details_yourself),
                    onClick = { dismissAnd(onChooseMyself) }
                )
            }
        }
    }
}
