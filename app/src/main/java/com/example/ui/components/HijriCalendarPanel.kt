package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.AstronomicalPrayerCalculator
import java.util.Calendar
import java.util.Locale

@Composable
fun HijriCalendarFullPanel(
  isArabic: Boolean,
  hijriDateAr: String,
  hijriDateEn: String
) {
  val todayCal = remember { Calendar.getInstance() }
  val todayHijri = remember {
    AstronomicalPrayerCalculator.gregorianToHijri(
      todayCal.get(Calendar.YEAR),
      todayCal.get(Calendar.MONTH) + 1,
      todayCal.get(Calendar.DAY_OF_MONTH)
    )
  }

  var viewHijriYear by remember { mutableIntStateOf(todayHijri.year) }
  var viewHijriMonth by remember { mutableIntStateOf(todayHijri.month) }
  var selectedDay by remember { mutableIntStateOf(todayHijri.day) }
  var monthMenuExpanded by remember { mutableStateOf(false) }

  // Converter state (Hijri -> Gregorian)
  var convYear by remember { mutableIntStateOf(todayHijri.year) }
  var convMonth by remember { mutableIntStateOf(todayHijri.month) }
  var convDay by remember { mutableIntStateOf(todayHijri.day) }

  // Gregorian -> Hijri quick stepper state
  var gYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
  var gMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH) + 1) }
  var gDay by remember { mutableIntStateOf(todayCal.get(Calendar.DAY_OF_MONTH)) }

  val monthLength = AstronomicalPrayerCalculator.hijriMonthLength(viewHijriYear, viewHijriMonth)
  val safeSelectedDay = selectedDay.coerceIn(1, monthLength)
  val firstWeekday = AstronomicalPrayerCalculator.weekdayIndexOfHijri(viewHijriYear, viewHijriMonth, 1)
  val isSacred = AstronomicalPrayerCalculator.isSacredHijriMonth(viewHijriMonth)
  val monthName = if (isArabic) {
    AstronomicalPrayerCalculator.hijriMonthsAr.getOrElse(viewHijriMonth - 1) { "" }
  } else {
    AstronomicalPrayerCalculator.hijriMonthsEn.getOrElse(viewHijriMonth - 1) { "" }
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
      modifier = Modifier.fillMaxWidth().testTag("hijri_today_summary_card")
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text(
            text = if (isArabic) "التقويم الهجري الكامل (١٢ شهراً)" else "Complete Hijri Calendar",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
        }
        Text(
          text = if (isArabic) hijriDateAr.ifBlank { todayHijri.formatAr() } else hijriDateEn.ifBlank { todayHijri.formatEn() },
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = if (isArabic) {
            "الأشهر الحرم: ذو القعدة، ذو الحجة، محرم، ورجب • الأيام البيض: ١٣ و١٤ و١٥ من كل شهر"
          } else {
            "Sacred Months: Dhu al-Qi'dah, Dhu al-Hijjah, Muharram, Rajab • White Days: 13–15"
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer
        )
      }
    }

    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      modifier = Modifier.fillMaxWidth().testTag("hijri_month_grid_card")
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(
            onClick = {
              if (viewHijriMonth == 1) {
                viewHijriMonth = 12
                viewHijriYear -= 1
              } else {
                viewHijriMonth -= 1
              }
              selectedDay = 1
            },
            modifier = Modifier.testTag("hijri_prev_month_btn")
          ) {
            Icon(
              Icons.AutoMirrored.Filled.KeyboardArrowLeft,
              contentDescription = if (isArabic) "الشهر السابق" else "Previous Month"
            )
          }

          Box {
            OutlinedButton(
              onClick = { monthMenuExpanded = true },
              modifier = Modifier.testTag("hijri_month_picker_btn")
            ) {
              Text(
                text = "$monthName $viewHijriYear ${if (isArabic) "هـ" else "AH"}",
                fontWeight = FontWeight.Bold
              )
            }
            DropdownMenu(expanded = monthMenuExpanded, onDismissRequest = { monthMenuExpanded = false }) {
              (1..12).forEach { m ->
                val mLabel = if (isArabic) {
                  AstronomicalPrayerCalculator.hijriMonthsAr[m - 1]
                } else {
                  AstronomicalPrayerCalculator.hijriMonthsEn[m - 1]
                }
                DropdownMenuItem(
                  text = { Text("$m. $mLabel") },
                  onClick = {
                    viewHijriMonth = m
                    selectedDay = 1
                    monthMenuExpanded = false
                  }
                )
              }
            }
          }

          IconButton(
            onClick = {
              if (viewHijriMonth == 12) {
                viewHijriMonth = 1
                viewHijriYear += 1
              } else {
                viewHijriMonth += 1
              }
              selectedDay = 1
            },
            modifier = Modifier.testTag("hijri_next_month_btn")
          ) {
            Icon(
              Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = if (isArabic) "الشهر التالي" else "Next Month"
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Surface(
            color = if (isSacred) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(10.dp)
          ) {
            Text(
              text = if (isSacred) {
                if (isArabic) "شهر حرام • $monthLength يوماً" else "Sacred Month • $monthLength days"
              } else {
                if (isArabic) "$monthLength يوماً" else "$monthLength days"
              },
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              style = MaterialTheme.typography.labelSmall
            )
          }
          OutlinedButton(onClick = {
            viewHijriYear = todayHijri.year
            viewHijriMonth = todayHijri.month
            selectedDay = todayHijri.day
          }) {
            Text(if (isArabic) "اليوم" else "Today", style = MaterialTheme.typography.labelMedium)
          }
        }

        val weekdays = if (isArabic) {
          listOf("أحد", "إثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة", "سبت")
        } else {
          listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        }
        Row(modifier = Modifier.fillMaxWidth()) {
          weekdays.forEach { wd ->
            Text(
              text = wd,
              modifier = Modifier.weight(1f),
              textAlign = TextAlign.Center,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.secondary
            )
          }
        }

        val totalSlots = firstWeekday + monthLength
        val rows = (totalSlots + 6) / 7
        for (rowIdx in 0 until rows) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            for (colIdx in 0 until 7) {
              val cellNum = rowIdx * 7 + colIdx - firstWeekday + 1
              if (cellNum in 1..monthLength) {
                val isToday = viewHijriYear == todayHijri.year &&
                  viewHijriMonth == todayHijri.month &&
                  cellNum == todayHijri.day
                val isSelected = cellNum == safeSelectedDay
                val occasion = AstronomicalPrayerCalculator.hijriOccasionAr(viewHijriMonth, cellNum)
                val (_, gM, gD) = AstronomicalPrayerCalculator.hijriToGregorian(viewHijriYear, viewHijriMonth, cellNum)

                val bg = when {
                  isToday -> MaterialTheme.colorScheme.primary
                  isSelected -> MaterialTheme.colorScheme.primaryContainer
                  occasion != null -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                  else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                }
                val fg = when {
                  isToday -> MaterialTheme.colorScheme.onPrimary
                  isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                  else -> MaterialTheme.colorScheme.onSurface
                }

                Column(
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bg)
                    .then(
                      if (isSelected && !isToday) {
                        Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                      } else Modifier
                    )
                    .clickable { selectedDay = cellNum }
                    .padding(vertical = 2.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center
                ) {
                  Text(
                    text = cellNum.toString(),
                    fontSize = 13.sp,
                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = fg
                  )
                  Text(
                    text = "$gD/$gM",
                    fontSize = 9.sp,
                    color = fg.copy(alpha = 0.75f)
                  )
                }
              } else {
                Spacer(modifier = Modifier.weight(1f).height(48.dp))
              }
            }
          }
        }

        // Selected Day Details
        val (selGY, selGM, selGD) = AstronomicalPrayerCalculator.hijriToGregorian(viewHijriYear, viewHijriMonth, safeSelectedDay)
        val selOccasion = AstronomicalPrayerCalculator.hijriOccasionAr(viewHijriMonth, safeSelectedDay)
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = if (isArabic) {
                "المحدد: $safeSelectedDay $monthName $viewHijriYear هـ  ↔  " +
                  String.format(Locale.US, "%04d-%02d-%02d م", selGY, selGM, selGD)
              } else {
                "Selected: $safeSelectedDay $monthName $viewHijriYear AH  ↔  " +
                  String.format(Locale.US, "%04d-%02d-%02d", selGY, selGM, selGD)
              },
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold
            )
            if (selOccasion != null) {
              Text(
                text = "★ $selOccasion",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }
    }

    // Bidirectional Date Converter Card
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      modifier = Modifier.fillMaxWidth().testTag("hijri_converter_card")
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text(
            text = if (isArabic) "محوّل التاريخ (هجري ↔ ميلادي)" else "Hijri ↔ Gregorian Converter",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
        }

        val convGreg = AstronomicalPrayerCalculator.hijriToGregorian(
          convYear,
          convMonth,
          convDay.coerceIn(1, AstronomicalPrayerCalculator.hijriMonthLength(convYear, convMonth))
        )
        Text(
          text = if (isArabic) "من الهجري إلى الميلادي:" else "Hijri to Gregorian:",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          DateStepperPill(
            label = if (isArabic) "يوم" else "Day",
            valueText = convDay.toString(),
            onMinus = { convDay = if (convDay <= 1) 30 else convDay - 1 },
            onPlus = { convDay = if (convDay >= 30) 1 else convDay + 1 },
            modifier = Modifier.weight(1f)
          )
          DateStepperPill(
            label = if (isArabic) "شهر" else "Month",
            valueText = AstronomicalPrayerCalculator.hijriMonthsAr[convMonth - 1],
            onMinus = { convMonth = if (convMonth <= 1) 12 else convMonth - 1 },
            onPlus = { convMonth = if (convMonth >= 12) 1 else convMonth + 1 },
            modifier = Modifier.weight(1.4f)
          )
          DateStepperPill(
            label = if (isArabic) "سنة" else "Year",
            valueText = convYear.toString(),
            onMinus = { convYear = (convYear - 1).coerceAtLeast(1350) },
            onPlus = { convYear = (convYear + 1).coerceAtMost(1550) },
            modifier = Modifier.weight(1.1f)
          )
        }
        Text(
          text = if (isArabic) {
            String.format(Locale.US, "الموافق ميلادياً: %04d-%02d-%02d م", convGreg.first, convGreg.second, convGreg.third)
          } else {
            String.format(Locale.US, "Gregorian: %04d-%02d-%02d", convGreg.first, convGreg.second, convGreg.third)
          },
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.testTag("hijri_to_greg_result")
        )

        val gMonthMax = when (gMonth) {
          2 -> if ((gYear % 4 == 0 && gYear % 100 != 0) || gYear % 400 == 0) 29 else 28
          4, 6, 9, 11 -> 30
          else -> 31
        }
        val safeGDay = gDay.coerceIn(1, gMonthMax)
        val convHijri = AstronomicalPrayerCalculator.gregorianToHijri(gYear, gMonth, safeGDay)
        Text(
          text = if (isArabic) "من الميلادي إلى الهجري:" else "Gregorian to Hijri:",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          DateStepperPill(
            label = if (isArabic) "يوم" else "Day",
            valueText = safeGDay.toString(),
            onMinus = { gDay = if (safeGDay <= 1) gMonthMax else safeGDay - 1 },
            onPlus = { gDay = if (safeGDay >= gMonthMax) 1 else safeGDay + 1 },
            modifier = Modifier.weight(1f)
          )
          DateStepperPill(
            label = if (isArabic) "شهر" else "Month",
            valueText = gMonth.toString(),
            onMinus = { gMonth = if (gMonth <= 1) 12 else gMonth - 1 },
            onPlus = { gMonth = if (gMonth >= 12) 1 else gMonth + 1 },
            modifier = Modifier.weight(1f)
          )
          DateStepperPill(
            label = if (isArabic) "سنة" else "Year",
            valueText = gYear.toString(),
            onMinus = { gYear = (gYear - 1).coerceAtLeast(1950) },
            onPlus = { gYear = (gYear + 1).coerceAtMost(2100) },
            modifier = Modifier.weight(1.2f)
          )
        }
        Text(
          text = if (isArabic) "الموافق هجرياً: ${convHijri.formatAr()}" else "Hijri: ${convHijri.formatEn()}",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.testTag("greg_to_hijri_result")
        )
      }
    }
  }
}

@Composable
private fun DateStepperPill(
  label: String,
  valueText: String,
  onMinus: () -> Unit,
  onPlus: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
    shape = RoundedCornerShape(10.dp),
    modifier = modifier
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = "−",
          modifier = Modifier.clickable(onClick = onMinus).padding(horizontal = 6.dp, vertical = 2.dp),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary
        )
        Text(valueText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
        Text(
          text = "+",
          modifier = Modifier.clickable(onClick = onPlus).padding(horizontal = 6.dp, vertical = 2.dp),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary
        )
      }
    }
  }
}
