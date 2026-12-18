package com.example.ui.components

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Banner
import com.example.ui.theme.ApnaGreen
import com.example.ui.theme.ApnaInk
import com.example.viewer3d.parseHexColor

fun bannerDrawableFor(artworkKey: String): Int = when (artworkKey.lowercase()) {
    "snacks" -> R.drawable.img_banner_snacks
    "home" -> R.drawable.img_banner_home
    else -> R.drawable.img_banner_fresh
}

@Composable
fun PromoBannerCarousel(
    banners: List<Banner>,
    onBannerClick: (Banner) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBanners = banners.filter { it.active }
    if (activeBanners.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { activeBanners.size })

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 14.dp),
            pageSpacing = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .testTag("promo_banner_pager")
        ) { page ->
            val banner = activeBanners[page]
            val bgColor = parseHexColor(banner.bgColorHex, ApnaGreen)
            val txtColor = parseHexColor(banner.textColorHex, Color.White)

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = bgColor,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onBannerClick(banner) }
                    .testTag("promo_banner_${banner.id}")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(bannerDrawableFor(banner.artworkKey)),
                        contentDescription = banner.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Scrim on left for razor-sharp copy contrast
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0f to bgColor.copy(alpha = 0.94f),
                                    0.48f to bgColor.copy(alpha = 0.78f),
                                    0.72f to Color.Transparent
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .align(Alignment.CenterStart)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (banner.badgeText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = txtColor.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = banner.badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = txtColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = banner.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = txtColor,
                            maxLines = 2
                        )
                        Text(
                            text = banner.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = txtColor.copy(alpha = 0.9f),
                            maxLines = 2
                        )
                        if (banner.promoCode.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.White
                            ) {
                                Text(
                                    text = "CODE: ${banner.promoCode}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ApnaInk,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (activeBanners.size > 1) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(activeBanners.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(5.dp)
                            .width(if (active) 16.dp else 5.dp)
                            .clip(CircleShape)
                            .background(if (active) ApnaGreen else ApnaInk.copy(alpha = 0.2f))
                    )
                }
            }
        }
    }
}
