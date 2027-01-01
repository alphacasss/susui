package id.zoldy.susui.ui.encyclopedia

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.zoldy.susui.encyclopedia.ArticleSection
import id.zoldy.susui.encyclopedia.CardItem
import id.zoldy.susui.encyclopedia.DosItem
import id.zoldy.susui.encyclopedia.DosKind
import id.zoldy.susui.encyclopedia.Step
import id.zoldy.susui.ui.components.AppIcons
import id.zoldy.susui.ui.components.Illustration
import id.zoldy.susui.ui.components.Pill
import id.zoldy.susui.ui.components.PrimaryButton
import id.zoldy.susui.ui.theme.colors

/** Renders one article section. The first warning of an emergency article is drawn as the red hero instead. */
@Composable
fun ArticleSectionView(
    section: ArticleSection,
    emergency: Boolean,
    modifier: Modifier = Modifier
) {
    when (section) {
        is ArticleSection.Paragraph -> ParagraphSection(section, modifier)
        is ArticleSection.Steps -> StepsSection(section, modifier)
        is ArticleSection.Cards -> CardsSection(section, emergency, modifier)
        is ArticleSection.Dos -> DosSection(section, modifier)
        is ArticleSection.Reassure -> ReassureSection(section, modifier)
        is ArticleSection.Warning -> WarningSection(section, modifier)
        is ArticleSection.Checklist -> ChecklistSection(section, modifier)
    }
}

@Composable
private fun ParagraphSection(section: ArticleSection.Paragraph, modifier: Modifier) {
    Text(
        text = section.text,
        style = MaterialTheme.typography.bodyLarge,
        color = colors.ink,
        modifier = modifier.fillMaxWidth().padding(bottom = 14.dp)
    )
}

@Composable
private fun StepsSection(section: ArticleSection.Steps, modifier: Modifier) {
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        section.items.forEachIndexed { index, step ->
            StepView(number = index + 1, step = step)
        }
    }
}

@Composable
private fun StepView(number: Int, step: Step) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(colors.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 13.sp),
                color = colors.onPrimaryContainer
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = step.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink
            )
            Text(
                text = step.text,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink.copy(alpha = 0.82f),
                modifier = Modifier.padding(top = 3.dp)
            )
            when (step.visual) {
                "latch_compare" -> {
                    Spacer(Modifier.height(10.dp))
                    LatchCompare()
                }
                null, "", "none" -> Unit
                else -> {
                    Spacer(Modifier.height(10.dp))
                    Illustration(
                        id = step.visual,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surfaceVariant)
                    )
                }
            }
        }
    }
}

/** Two-panel comparison used by the latch steps: SALAH on the left, BENAR on the right. */
@Composable
fun LatchCompare(modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LatchPanel(
            id = "latch_salah",
            label = "SALAH",
            labelBackground = colors.dangerContainer,
            labelColor = colors.onDangerContainer,
            modifier = Modifier.weight(1f)
        )
        LatchPanel(
            id = "latch_benar",
            label = "BENAR",
            labelBackground = colors.sageContainer,
            labelColor = colors.onSageContainer,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun LatchPanel(
    id: String,
    label: String,
    labelBackground: Color,
    labelColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(118.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surfaceVariant)
                .border(1.dp, colors.outline, RoundedCornerShape(16.dp))
        ) {
            Illustration(id = id, modifier = Modifier.fillMaxSize().padding(4.dp))
        }
        Spacer(Modifier.height(6.dp))
        Pill(text = label, container = labelBackground, content = labelColor)
    }
}

@Composable
private fun CardsSection(section: ArticleSection.Cards, emergency: Boolean, modifier: Modifier) {
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        section.items.forEach { item ->
            if (section.letters) LetterCard(item) else FactCard(item, emergency)
        }
    }
}

@Composable
private fun LetterCard(item: CardItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = item.label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = colors.onPrimaryContainer
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text = item.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
            Text(
                text = item.text,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                color = colors.ink.copy(alpha = 0.78f),
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}

@Composable
private fun FactCard(item: CardItem, emergency: Boolean) {
    val badgeBackground = if (emergency) colors.dangerContainer else colors.primaryContainer
    val badgeContent = if (emergency) colors.onDangerContainer else colors.onPrimaryContainer
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Pill(text = item.label, container = badgeBackground, content = badgeContent)
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            text = item.text,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.ink.copy(alpha = 0.8f),
            modifier = Modifier.padding(top = 3.dp)
        )
    }
}

@Composable
private fun DosSection(section: ArticleSection.Dos, modifier: Modifier) {
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        section.items.forEach { item -> DosRow(item) }
    }
}

@Composable
private fun DosRow(item: DosItem) {
    val isDo = item.kind == DosKind.DO
    val pillBackground = if (isDo) colors.sageContainer else colors.roseContainer
    val pillContent = if (isDo) colors.onSageContainer else colors.rose
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, colors.outline, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.Top
    ) {
        Pill(text = if (isDo) "LAKUKAN" else "HINDARI", container = pillBackground, content = pillContent)
        Spacer(Modifier.width(10.dp))
        Text(
            text = item.text,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.ink,
            modifier = Modifier.weight(1f).padding(top = 2.dp)
        )
    }
}

@Composable
private fun ReassureSection(section: ArticleSection.Reassure, modifier: Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(colors.sageContainer)
            .padding(16.dp)
    ) {
        Text(
            text = section.title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSageContainer
        )
        Spacer(Modifier.height(6.dp))
        section.items.forEach { item ->
            Row(modifier = Modifier.padding(top = 4.dp)) {
                Box(
                    modifier = Modifier
                        .padding(top = 7.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(colors.onSageContainer)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = item,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSageContainer.copy(alpha = 0.94f),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun WarningSection(section: ArticleSection.Warning, modifier: Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(colors.warningContainer)
            .border(1.dp, colors.warningBorder, RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = AppIcons.Warning,
                contentDescription = null,
                tint = colors.warning,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = section.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.warning
            )
        }
        Text(
            text = section.text,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.warning.copy(alpha = 0.92f),
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun ChecklistSection(section: ArticleSection.Checklist, modifier: Modifier) {
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        section.items.forEach { item ->
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = AppIcons.CheckCircle,
                    contentDescription = null,
                    tint = colors.sage,
                    modifier = Modifier.padding(top = 1.dp).size(19.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = item,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/** Red hero for emergency articles: title, guidance, and a dialer button for 119 (never auto-dials). */
@Composable
fun EmergencyHero(
    title: String,
    text: String,
    onCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.dangerContainer)
            .border(1.dp, colors.danger.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = AppIcons.Warning,
                contentDescription = null,
                tint = colors.danger,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onDangerContainer
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onDangerContainer.copy(alpha = 0.94f),
            modifier = Modifier.padding(top = 8.dp)
        )
        Spacer(Modifier.height(14.dp))
        PrimaryButton(
            text = "Telepon 119",
            onClick = onCall,
            modifier = Modifier.fillMaxWidth(),
            icon = AppIcons.Phone,
            container = colors.danger,
            contentColor = colors.onDanger
        )
        Text(
            text = "Tombol ini membuka aplikasi telepon. Susui tidak menelepon otomatis.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onDangerContainer.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
        )
    }
}

/** Small helper shared by empty search results. */
@Composable
fun EncyclopediaEmptyNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.muted,
        modifier = modifier.padding(vertical = 8.dp)
    )
}

@Suppress("unused")
private val PreviewPadding = PaddingValues(16.dp)
