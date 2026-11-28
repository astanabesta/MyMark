package com.mymark.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mymark.app.data.brand.BrandRegistry
import com.mymark.app.data.brand.PhotoMeta
import com.mymark.app.data.template.TemplateLayout
import com.mymark.app.data.template.TemplateRegistry
import com.mymark.app.data.template.WatermarkTemplate
import com.mymark.app.data.template.adaptiveGeometry
import com.mymark.app.editor.EditorState
import com.mymark.app.editor.FilterChoice
import com.mymark.app.ui.components.WatermarkCanvas
import com.mymark.app.ui.components.previewSampleFor
import com.mymark.app.ui.theme.MyMarkGold
import com.mymark.app.ui.theme.MyMarkMotion
import com.mymark.app.ui.theme.fluidClickable

/** Templates that span the whole gallery width in the reference Home. */
private val FULL_SPAN_IDS = setOf("canon_gradient_side", "aurora_split_footer")

/** Cards carrying the little crown badge in the reference Home. */
private val HOME_PRO_IDS = setOf(
    "samsung_blue_rounded", "huawei_dark_gradient", "hasselblad_top_white",
    "oppo_side_gradient", "sony_side_pills", "canon_pill_bottom",
    "dji_fullbleed_center", "canon_gradient_side", "iphone_frosted_card",
    "polaroid_calendar", "sony_black_letterbox", "magazine_bloom",
    "location_ticket", "film_strip_fujifilm", "leica_dot_portrait",
    "blur_center_leica", "canon_dark_quote", "fujifilm_side_info",
    "nikon_shadow_card", "leica_q2_frosted", "fujifilm_photoby_overlay",
    "lumix_rounded_white", "metacam_giant_overlay", "metacam_quote_poster",
    "aurora_split_footer",
)

private data class HomeCard(
    val template: WatermarkTemplate,
    val aspect: Float,
    val demoState: EditorState,
    val showPro: Boolean,
)

/**
 * Home — rebuilt from the reference screenshots (21:31:54 top state and the
 * 21:32 scroll positions):
 *
 *  - a collapsing header: serif wordmark + metallic PRO pill at rest; on
 *    scroll the wordmark fades away and the Grid / PRO pills float over the
 *    gallery,
 *  - NO "Add a photo" hero and NO labels under cards — adding a photo lives
 *    on the bottom bar's Photos tab,
 *  - the gallery is a justified mosaic: templates are grouped into rows of
 *    (usually) two that share one height, widths allocated by each card's
 *    aspect, with a couple of featured full-width cards,
 *  - every card is the template itself, full-bleed with square corners and
 *    a 4dp black gutter, carrying the reference's pin (top-left) and crown
 *    (top-right, PRO) overlays,
 *  - the list ends with the ghosted "More templates coming soon" line.
 */
@Composable
fun HomeScreen(
    editorState: EditorState,
    gridColumns: Int = 2,
    onGridColumnsChange: (Int) -> Unit = {},
    onTemplateChosen: (String) -> Unit,
) {
    val listState = rememberLazyListState()
    val cards = remember(editorState.signature) {
        TemplateRegistry.templates.mapIndexed { index, template ->
            HomeCard(
                template = template,
                aspect = homeAspect(template),
                demoState = homeDemoState(editorState, template, index),
                showPro = template.id in HOME_PRO_IDS,
            )
        }
    }
    val rows = remember(cards, gridColumns) { buildHomeRows(cards, gridColumns.coerceIn(1, 3)) }
    val collapse by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 240f).coerceIn(0f, 1f)
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 158.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(rows, key = { row -> row.first().template.id }) { row ->
                HomeRow(
                    row = row,
                    onTemplateChosen = onTemplateChosen,
                    modifier = Modifier.animateItem(
                        fadeInSpec = MyMarkMotion.fadeInTween(),
                        placementSpec = MyMarkMotion.placement(),
                        fadeOutSpec = MyMarkMotion.fadeOutTween()
                    )
                )
            }
            item(key = "home_more_coming") {
                Box(
                    Modifier.fillMaxWidth().height(92.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "More templates coming soon",
                        color = Color.White.copy(alpha = 0.52f),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        HomeHeader(
            collapse = collapse,
            gridColumns = gridColumns.coerceIn(1, 3),
            onGridColumnsChange = onGridColumnsChange,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun HomeHeader(
    collapse: Float,
    gridColumns: Int,
    onGridColumnsChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val wordmarkShiftX = with(density) { (-14).dp.toPx() }
    val wordmarkShiftY = with(density) { (-5).dp.toPx() }
    var menuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .height(118.dp)
    ) {
        // Wordmark — fades/slides away as the gallery scrolls.
        Text(
            "MyMark",
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Normal,
            fontSize = 31.sp,
            color = Color(0xFFF3E7C9),
            modifier = Modifier
                .align(Alignment.TopStart)
                .graphicsLayer {
                    alpha = 1f - collapse
                    translationX = wordmarkShiftX * collapse
                    translationY = wordmarkShiftY * collapse
                }
        )

        // Metallic PRO pill — pinned top-right in both header states.
        Row(
            Modifier
                .align(Alignment.TopEnd)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFFB9892E), Color(0xFFF0D089), Color(0xFFC9973F))
                    )
                )
                .fluidClickable {
                    Toast.makeText(context, "Every template is included in MyMark", Toast.LENGTH_SHORT).show()
                }
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.WorkspacePremium,
                contentDescription = "Pro",
                tint = Color.Black,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text("PRO", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        // Layout pill — sits under the wordmark at rest, glides up beside
        // PRO as the header collapses.
        Box(
            Modifier
                .align(Alignment.TopStart)
                .offset(y = 64.dp * (1f - collapse))
        ) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF2B2721).copy(alpha = 0.9f))
                    .fluidClickable { menuExpanded = true }
                    .padding(horizontal = 15.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.GridView, contentDescription = null, tint = Color(0xFFF1E8D8), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(7.dp))
                Text("Grid", color = Color(0xFFF1E8D8), fontSize = 15.sp)
                Spacer(Modifier.width(5.dp))
                Icon(Icons.Filled.ExpandMore, contentDescription = "Change layout", tint = Color(0xFFF1E8D8), modifier = Modifier.size(17.dp))
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                listOf(
                    2 to "Mosaic gallery",
                    1 to "Large previews",
                    3 to "Compact — three across",
                ).forEach { (columns, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        trailingIcon = if (gridColumns == columns) {
                            { Icon(Icons.Filled.Check, contentDescription = null, tint = MyMarkGold) }
                        } else null,
                        onClick = {
                            onGridColumnsChange(columns)
                            menuExpanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeRow(
    row: List<HomeCard>,
    onTemplateChosen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Top
    ) {
        row.forEach { card ->
            val cardModifier = if (row.size == 1) {
                Modifier.fillMaxWidth().aspectRatio(card.aspect)
            } else {
                // Widths proportional to aspect inside a shared-height row.
                Modifier.weight(card.aspect).aspectRatio(card.aspect)
            }
            HomeTemplateCard(card, onTemplateChosen, cardModifier)
        }
    }
}

@Composable
private fun HomeTemplateCard(
    card: HomeCard,
    onTemplateChosen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pinned by remember(card.template.id) { mutableStateOf(true) }
    Box(
        modifier
            .background(Color.Black)
            .fluidClickable { onTemplateChosen(card.template.id) }
    ) {
        WatermarkCanvas(state = card.demoState, modifier = Modifier.fillMaxSize())

        // Pin affordance, top-left in the reference.
        Icon(
            Icons.Filled.PushPin,
            contentDescription = if (pinned) "Pinned template" else "Pin template",
            tint = Color.White.copy(alpha = if (pinned) 0.95f else 0.35f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .size(21.dp)
                .graphicsLayer { rotationZ = -18f }
                .fluidClickable { pinned = !pinned }
        )

        // Crown badge on PRO templates, top-right in the reference.
        if (card.showPro) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.42f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.WorkspacePremium,
                    contentDescription = "Pro template",
                    tint = MyMarkGold,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// ------------------------------------------------------------------ rows

private fun homeAspect(template: WatermarkTemplate): Float {
    val sampleAspect = previewSampleFor(template.layout, template.id).second
    return template.adaptiveGeometry(sampleAspect).canvasAspect.coerceIn(0.5f, 2.1f)
}

private fun buildHomeRows(cards: List<HomeCard>, columns: Int): List<List<HomeCard>> {
    if (columns == 1) return cards.map { listOf(it) }
    val rows = mutableListOf<List<HomeCard>>()
    var i = 0
    while (i < cards.size) {
        val first = cards[i]
        if (first.template.id in FULL_SPAN_IDS) {
            rows.add(listOf(first))
            i++
            continue
        }
        val row = cards.subList(i, minOf(i + columns, cards.size))
            .takeWhile { it.template.id !in FULL_SPAN_IDS }
        if (row.isEmpty()) { // defensive; the full-span check above covers it
            rows.add(listOf(first)); i++
        } else {
            rows.add(row); i += row.size
        }
    }
    return rows
}

// ------------------------------------------------------------------ demo content

/**
 * A static demo state per template, like the reference gallery: each card
 * carries its own brand/device/specs so the template reads instantly.
 * The user's signature is kept; everything else is preset sample data.
 */
private fun homeDemoState(base: EditorState, template: WatermarkTemplate, index: Int): EditorState {
    val brandId = demoBrandId(template)
    val logoId = when (template.layout) {
        TemplateLayout.CLASSIC_SCRIPT -> "leica_script"
        TemplateLayout.LEICA_SPLIT, TemplateLayout.LEICA_DOT_PORTRAIT,
        TemplateLayout.BLUR_CENTER, TemplateLayout.LEICA_TOP_HEADER -> "leica_dot"
        TemplateLayout.EMERALD_H_SPLIT, TemplateLayout.EMERALD_FRAMED -> "oppo_h"
        TemplateLayout.SONY_SIDE_PILLS -> "sony_alpha"
        else -> BrandRegistry.defaultLogoForBrand(brandId).id
    }
    val focal = listOf(23, 28, 35, 47, 50, 85)[index % 6]
    val aperture = listOf(1.8, 2.8, 1.5, 4.0)[index % 4]
    val shutterDenominator = listOf(100, 250, 125, 500)[index % 4]
    val iso = listOf(100, 200, 64, 50)[index % 4]
    val device = demoDevice(brandId)
    return EditorState(
        templateId = template.id,
        logoId = logoId,
        signature = base.signature.ifBlank { "sajjid.onstreet" },
        magazineTitle = when (template.id) {
            "magazine_golden" -> "GOLDEN"
            "magazine_bloom" -> "BLOOM"
            "metacam_giant_overlay" -> "GOLDEN" // canvas renders this as MYMARK
            else -> base.magazineTitle
        },
        locationName = when (template.id) {
            "canon_centered_location" -> "Sydney, Australia"
            "location_ticket" -> "Rio de Janeiro, Rio de Janeiro, Brasil"
            "dji_top_location" -> "Jönköping, Sweden"
            "lumix_rounded_white" -> "Götalands, Sverige"
            "aurora_split_footer" -> "Lofoten, Norway"
            else -> ""
        },
        filter = when {
            template.id == "leica_q2_split" -> FilterChoice.BW
            template.id.startsWith("vintage") -> FilterChoice.WARM
            else -> FilterChoice.NONE
        },
        meta = PhotoMeta(
            make = BrandRegistry.brand(brandId).displayName,
            model = device,
            deviceName = device,
            brandId = brandId,
            focalLengthMm = focal.toDouble(),
            focalLength35mm = focal,
            aperture = aperture,
            shutterSeconds = 1.0 / shutterDenominator,
            iso = iso,
            dateDisplay = "28.11.2026",
            dateTimeDisplay = "2026.11.28 15:48",
        )
    )
}

private fun demoBrandId(template: WatermarkTemplate): String = when {
    template.id.startsWith("emerald") -> BrandRegistry.OPPO
    template.id.startsWith("samsung") -> BrandRegistry.SAMSUNG
    template.id.startsWith("huawei") -> BrandRegistry.HUAWEI
    template.id.startsWith("hasselblad") -> BrandRegistry.HASSELBLAD
    template.id.startsWith("oppo") -> BrandRegistry.OPPO
    template.id.startsWith("sony") -> BrandRegistry.SONY
    template.id.startsWith("canon") -> BrandRegistry.CANON
    template.id.startsWith("dji") -> BrandRegistry.DJI
    template.id.startsWith("iphone") -> BrandRegistry.APPLE
    template.id.startsWith("polaroid") -> BrandRegistry.POLAROID
    template.id == "magazine_bloom" -> BrandRegistry.FUJIFILM
    template.id.startsWith("magazine") -> BrandRegistry.CANON
    template.id.startsWith("fujifilm") || template.id.startsWith("film_strip") -> BrandRegistry.FUJIFILM
    template.id.startsWith("nikon") -> BrandRegistry.NIKON
    template.id.startsWith("lumix") -> BrandRegistry.PANASONIC
    template.id.startsWith("location") -> BrandRegistry.CANON
    template.id.startsWith("mini_inset") -> BrandRegistry.XIAOMI
    template.id.startsWith("metacam_giant") -> BrandRegistry.SONY
    template.id.startsWith("metacam_quote") -> BrandRegistry.FUJIFILM
    template.id.startsWith("aurora") -> BrandRegistry.CANON
    else -> BrandRegistry.LEICA
}

private fun demoDevice(brandId: String): String = when (brandId) {
    BrandRegistry.CANON -> "EOS R5"
    BrandRegistry.NIKON -> "Nikon D500"
    BrandRegistry.SONY -> "ILCE-6700"
    BrandRegistry.FUJIFILM -> "FUJIFILM X-T4"
    BrandRegistry.PANASONIC -> "LUMIX S5II"
    BrandRegistry.HASSELBLAD -> "X2D 100C"
    BrandRegistry.DJI -> "FC220"
    BrandRegistry.APPLE -> "iPhone 15"
    BrandRegistry.SAMSUNG -> "Galaxy S25 Ultra"
    BrandRegistry.HUAWEI -> "HUAWEI Pura 80 Ultra"
    BrandRegistry.OPPO -> "OPPO Find X9 Pro"
    BrandRegistry.POLAROID -> "Polaroid Now"
    BrandRegistry.XIAOMI -> "Xiaomi 13"
    else -> "LEICA Q2"
}
