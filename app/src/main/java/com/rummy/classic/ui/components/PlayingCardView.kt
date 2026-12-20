package com.rummy.classic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rummy.classic.model.Card as RummyCard
import com.rummy.classic.model.Rank
import com.rummy.classic.ui.theme.CreamCard
import com.rummy.classic.ui.theme.GoldAccent

@Composable
fun PlayingCardView(
    card: RummyCard,
    wildRank: Rank? = null,
    isSelected: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val isWild = card.isWildJoker(wildRank)
    val inkColor = when {
        card.isPrintedJoker -> Color(0xFF6A1B9A)
        card.suit.isRed -> Color(0xFFC62828)
        else -> Color(0xFF1F2933)
    }

    Card(
        modifier = Modifier
            .width(56.dp)
            .height(82.dp)
            .offset(y = if (isSelected) (-10).dp else 0.dp)
            .let { if (onClick != null) it.clickable { onClick() } else it },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = CreamCard),
        border = BorderStroke(
            width = if (isSelected) 2.5.dp else if (isWild) 2.dp else 1.dp,
            color = when {
                isSelected -> GoldAccent
                isWild -> Color(0xFF00897B)
                else -> Color(0xFFCBD5E1)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 8.dp else 3.dp)
    ) {
        Box(modifier = Modifier.padding(4.dp)) {
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Text(
                    text = if (card.isPrintedJoker) "JK" else card.rank.label,
                    color = inkColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = card.suit.symbol,
                    color = inkColor,
                    fontSize = 14.sp
                )
            }

            if (isWild) {
                Text(
                    text = "J",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .background(Color(0xFF00897B), RoundedCornerShape(3.dp))
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                )
            }
        }
    }
}
