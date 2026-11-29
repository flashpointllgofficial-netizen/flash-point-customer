package com.flashpoint.customer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Uses res/drawable/google_logo.png if you add the official asset; otherwise draws a simple multi-colour G. */
@Composable
fun GoogleMark(boxSize: Dp) {
    val ctx = LocalContext.current
    val id = remember { ctx.resources.getIdentifier("google_logo", "drawable", ctx.packageName) }
    if (id != 0) {
        Image(painterResource(id), "Google", Modifier.size(boxSize))
        return
    }
    Canvas(Modifier.size(boxSize)) {
        val sw = size.minDimension * 0.2f
        val inset = sw / 2
        val arcSize = Size(size.width - sw, size.height - sw)
        val tl = Offset(inset, inset)
        fun arc(c: Color, start: Float, sweep: Float) = drawArc(c, start, sweep, false, tl, arcSize, style = Stroke(sw))
        arc(Color(0xFFEA4335), 222f, 98f)
        arc(Color(0xFFFBBC05), 138f, 84f)
        arc(Color(0xFF34A853), 42f, 96f)
        arc(Color(0xFF4285F4), 0f, 42f)
        drawLine(Color(0xFF4285F4), Offset(size.width / 2, size.height / 2), Offset(size.width - inset, size.height / 2), strokeWidth = sw)
    }
}

@Composable
fun GoogleButton(onClick: () -> Unit, enabled: Boolean = true, text: String = "Continue with Google") {
    Button(
        onClick, Modifier.fillMaxWidth().height(52.dp), enabled = enabled, shape = RoundedCornerShape(26.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFEDEDED), contentColor = Color(0xFF1F1F1F),
            disabledContainerColor = Color(0xFFBDBDBD), disabledContentColor = Color(0xFF616161)),
    ) {
        GoogleMark(22.dp)
        Spacer(Modifier.width(12.dp))
        Text(text, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun OrDivider() {
    Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f))
        Text("  OR  ", style = MaterialTheme.typography.labelMedium)
        HorizontalDivider(Modifier.weight(1f))
    }
}

@Composable
fun SellerAvatar(url: String, name: String, boxSize: Dp) {
    if (url.isNotBlank()) {
        coil.compose.AsyncImage(url, name, Modifier.size(boxSize).clip(androidx.compose.foundation.shape.CircleShape),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop)
    } else {
        Box(Modifier.size(boxSize).clip(androidx.compose.foundation.shape.CircleShape).background(MaterialTheme.colorScheme.primary), Alignment.Center) {
            Text(name.firstOrNull()?.uppercase() ?: "S", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
        }
    }
}
