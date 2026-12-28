package fi.pomeranssi.bookline.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StarHalf
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.ui.theme.BooklineTheme
import java.text.NumberFormat
import kotlin.math.roundToInt

/**
 * Shows [rating] to the nearest half star, and tells it to screen readers. [showEmptyStars] fills the
 * row up to five stars.
 */
@Composable
fun RatingStars(
    rating: Double,
    starSize: Dp,
    tint: Color,
    modifier: Modifier = Modifier,
    showEmptyStars: Boolean = false,
) {
    val halves = (rating * 2).roundToInt().coerceIn(0, 10)
    val stars =
        buildList {
            repeat(halves / 2) { add(Icons.Default.Star) }
            if (halves % 2 == 1) add(Icons.AutoMirrored.Filled.StarHalf)
            if (showEmptyStars) {
                while (size < 5) add(Icons.Default.StarBorder)
            }
        }
    val description = ratingText(rating)
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        stars.forEach { star ->
            Icon(
                imageVector = star,
                contentDescription = null,
                modifier = Modifier.size(starSize),
                tint = tint,
            )
        }
    }
}

/** The rating in words, such as "3.5 stars". */
@Composable
internal fun ratingText(rating: Double): String {
    val number = NumberFormat.getInstance(LocalConfiguration.current.locales[0]).format(rating)
    return pluralStringResource(R.plurals.rating_stars, if (rating == 1.0) 1 else 2, number)
}

@Preview(showBackground = true)
@Composable
private fun RatingStarsPreview() {
    BooklineTheme(dynamicColor = false) {
        Column {
            RatingStars(rating = 3.5, starSize = 20.dp, tint = MaterialTheme.colorScheme.primary)
            RatingStars(
                rating = 4.32,
                starSize = 14.dp,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                showEmptyStars = true,
            )
        }
    }
}
