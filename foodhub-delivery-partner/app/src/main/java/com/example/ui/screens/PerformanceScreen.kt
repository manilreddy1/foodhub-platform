package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BentoBgDark
import com.example.ui.theme.BentoBorder
import com.example.ui.theme.BentoCardAlt
import com.example.ui.theme.BentoCardDark
import com.example.ui.theme.BentoGreen
import com.example.ui.theme.BentoPurpleAccent
import com.example.ui.theme.BentoPurpleDark
import com.example.ui.theme.BentoTextMuted
import com.example.ui.theme.BentoTextWhite
import com.example.ui.viewmodel.PartnerViewModel

@Composable
fun PerformanceScreen(
    viewModel: PartnerViewModel
) {
    val profile by viewModel.partnerProfile.collectAsState()
    val leaderboard by viewModel.leaderboard.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Text("Performance & Leaderboard", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = BentoTextWhite)

        Spacer(modifier = Modifier.height(16.dp))

        // Performance Metrics Bento Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BentoBorder, RoundedCornerShape(28.dp)),
            colors = CardDefaults.cardColors(containerColor = BentoCardDark),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = BentoPurpleAccent, modifier = Modifier.size(20.dp))
                            Text(" ${profile.rating}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = BentoTextWhite)
                        }
                        Text("Rating", fontSize = 12.sp, color = BentoTextMuted)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("98%", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = BentoGreen)
                        Text("On-Time Rate", fontSize = 12.sp, color = BentoTextMuted)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("96%", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = BentoPurpleAccent)
                        Text("Acceptance", fontSize = 12.sp, color = BentoTextMuted)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Divider(color = BentoBorder)
                Spacer(modifier = Modifier.height(16.dp))

                // Daily Incentive Target Progress
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Daily Bonus Incentive", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BentoTextWhite)
                    Text("${profile.todayTrips}/10 Orders (₹250 Bonus)", fontWeight = FontWeight.Bold, color = BentoGreen, fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (profile.todayTrips / 10f).coerceAtMost(1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = BentoPurpleAccent,
                    trackColor = BentoPurpleDark
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Leaderboard, contentDescription = null, tint = BentoPurpleAccent)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Top Fleet Leaderboard", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BentoTextWhite)
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(leaderboard) { entry ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, if (entry.isCurrentUser) BentoPurpleAccent else BentoBorder, RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(
                        containerColor = if (entry.isCurrentUser) BentoPurpleDark else BentoCardDark
                    ),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (entry.rank == 1) BentoPurpleAccent else BentoCardAlt),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "#${entry.rank}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (entry.rank == 1) BentoPurpleDark else BentoTextWhite
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(entry.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BentoTextWhite)
                                Text("${entry.tripsCount} Deliveries • ${entry.rating}★", fontSize = 12.sp, color = BentoTextMuted)
                            }
                        }

                        Text("₹${entry.earnings.toInt()}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = BentoGreen)
                    }
                }
            }
        }
    }
}
