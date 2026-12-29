package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DocType
import com.example.data.TemplateId
import com.example.data.parseHexColor
import com.example.ui.components.A1LogoImage

@Composable
fun TemplatesScreen(
    onSelectTemplate: (TemplateId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text("Templates", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Start faster with curated A1 Pro documents, sheets & decks.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            DocType.entries.forEach { type ->
                val list = TemplateId.entries.filter { it.type == type }
                item(key = type.name) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            A1LogoImage(
                                resId = type.logoRes,
                                contentDescription = type.displayName,
                                size = 34.dp,
                                cornerRadius = 9.dp,
                            )
                            Column {
                                Text(
                                    text = "A1 ${type.displayName}",
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Text(
                                    text = "${list.size} templates · Exports .${type.extension} & PDF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = type.accent,
                                )
                            }
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(list, key = { it.name }) { template ->
                                TemplatePreviewCard(
                                    template = template,
                                    onClick = { onSelectTemplate(template) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplatePreviewCard(
    template: TemplateId,
    onClick: () -> Unit,
) {
    val accent = parseHexColor(template.accentHex, template.type.accent)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .width(172.dp)
            .clickable(onClick = onClick),
    ) {
        Column {
            // Crisp Mini Visual Wireframe Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .background(accent.copy(alpha = 0.09f))
                    .padding(14.dp),
            ) {
                when (template.type) {
                    DocType.WORD -> {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White,
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(Modifier.fillMaxWidth(0.55f).height(7.dp).clip(RoundedCornerShape(3.dp)).background(accent))
                                Box(Modifier.fillMaxWidth(0.9f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFCBD5E1)))
                                Box(Modifier.fillMaxWidth(0.78f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFCBD5E1)))
                                Spacer(Modifier.height(2.dp))
                                Box(Modifier.fillMaxWidth(0.85f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFE2E8F0)))
                                Box(Modifier.fillMaxWidth(0.65f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFE2E8F0)))
                            }
                        }
                    }
                    DocType.EXCEL -> {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White,
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Column(modifier = Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                                    repeat(3) {
                                        Box(Modifier.weight(1f).height(11.dp).clip(RoundedCornerShape(2.dp)).background(accent))
                                    }
                                }
                                repeat(3) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                                        repeat(3) {
                                            Box(Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFE8F5EE)))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    DocType.PPT -> {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White,
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Row(Modifier.fillMaxSize()) {
                                Box(Modifier.width(6.dp).fillMaxSize().background(accent))
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(10.dp),
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Box(Modifier.fillMaxWidth(0.75f).height(8.dp).clip(RoundedCornerShape(3.dp)).background(accent))
                                    Spacer(Modifier.height(6.dp))
                                    Box(Modifier.fillMaxWidth(0.55f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF94A3B8)))
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(Modifier.size(16.dp).clip(RoundedCornerShape(3.dp)).background(accent.copy(alpha = 0.25f)))
                                        Box(Modifier.size(16.dp).clip(RoundedCornerShape(3.dp)).background(accent.copy(alpha = 0.15f)))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = template.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = template.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
