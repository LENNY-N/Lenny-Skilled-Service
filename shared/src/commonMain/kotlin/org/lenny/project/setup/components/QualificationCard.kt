package org.lenny.project.setup.components

import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.setup_edit_qualification
import lenny.shared.generated.resources.setup_issued_value
import lenny.shared.generated.resources.setup_remove_qualification
import lenny.shared.generated.resources.setup_view_document_pdf
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.delete_icon
import lenny.shared.generated.resources.edit_icon
import lenny.shared.generated.resources.visible_icon
import org.jetbrains.compose.resources.painterResource
import org.lenny.project.theme.border
import org.lenny.project.theme.primary
import org.lenny.project.theme.secondaryText
import org.lenny.project.theme.surface
import org.lenny.project.theme.text

@Composable
fun QualificationCard(
    title: String,
    issuer: String,
    issueYear: String,
    hasDocument: Boolean,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onViewDocument: () -> Unit,
    modifier: Modifier = Modifier,
    documentLabel: String = stringResource(Res.string.setup_view_document_pdf)
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = text,
                    lineHeight = 17.sp
                )

                Text(
                    text = issuer,
                    fontSize = 11.sp,
                    color = secondaryText,
                    lineHeight = 15.sp
                )

                if (issueYear.isNotBlank()) {
                    Text(
                        text = stringResource(Res.string.setup_issued_value, issueYear),
                        fontSize = 11.sp,
                        color = secondaryText
                    )
                }
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.edit_icon),
                    contentDescription = stringResource(Res.string.setup_edit_qualification),
                    tint = secondaryText,
                    modifier = Modifier.size(17.dp)
                )
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.delete_icon),
                    contentDescription = stringResource(Res.string.setup_remove_qualification),
                    tint = secondaryText,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        if (hasDocument) {
            HorizontalDivider(
                color = border,
                thickness = 1.dp
            )

            Row(
                modifier = Modifier
                    .clickable(onClick = onViewDocument)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.visible_icon),
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(16.dp)
                )

                Text(
                    text = documentLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = primary
                )
            }
        }
    }
}
