package org.lenny.project.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
fun IconText(
    icon: DrawableResource,
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    textColor: Color= Color.Unspecified,
    backGroundColor: Color= Color.Unspecified,
    fontSize: Int=10,
    overflow: TextOverflow= TextOverflow.Ellipsis,
    fontWeight: FontWeight= FontWeight.Normal,
    maxLines: Int=1

) {
    Row(modifier = modifier.background(backGroundColor,RoundedCornerShape(12.dp)).padding(horizontal = 5.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painterResource(icon),
            text,
            tint = tint
        )
        Spacer(modifier=Modifier.width(5.dp))
        Text(
            text,
            modifier = Modifier,
            color = textColor,
            fontSize=fontSize.sp,
            maxLines = maxLines,
            overflow=overflow,
            fontWeight=fontWeight

        )
    }


}
@Composable
fun IconTextRev(
    icon: DrawableResource,
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    textColor: Color= Color.Unspecified,
    backGroundColor: Color= Color.Unspecified,
    fontSize: Int=10,
    overflow: TextOverflow= TextOverflow.Ellipsis,
    fontWeight: FontWeight= FontWeight.Normal,
    iconModifier: Modifier= Modifier
) {
    Row(modifier = modifier.background(backGroundColor,RoundedCornerShape(12.dp)).padding(horizontal = 5.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(
            text,
            modifier = Modifier,
            color = textColor,
            fontSize=fontSize.sp,
            maxLines = 1,
            overflow=overflow,
            fontWeight=fontWeight

        )
        Spacer(modifier=Modifier.width(5.dp))

        Icon(
            painterResource(icon),
            text,
            tint = tint,
            modifier=iconModifier
        )

    }


}

