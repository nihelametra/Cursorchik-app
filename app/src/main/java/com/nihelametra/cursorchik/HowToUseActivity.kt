package com.nihelametra.cursorchik

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nihelametra.cursorchik.ui.theme.CursorchikTheme
import com.nihelametra.cursorchik.ui.tutorial.TutorialAnimation
import com.nihelametra.cursorchik.ui.tutorial.TutorialLesson
import kotlin.math.absoluteValue

class HowToUseActivity : ComponentActivity() {
    companion object {
        const val EXTRA_INITIAL_PAGE = "initial_page"
        const val EXTRA_LOCK_PAGE = "lock_page"
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialPage = intent.getIntExtra(EXTRA_INITIAL_PAGE, 0)
        val lockPage = intent.getBooleanExtra(EXTRA_LOCK_PAGE, false)

        enableEdgeToEdge()
        setContent {
            CursorchikTheme {
                Scaffold { scaffoldPadding ->
                    val lessons = TutorialLesson.entries
                    val pagerState = rememberPagerState(initialPage = initialPage.coerceIn(lessons.indices)) { lessons.size }
                    Box(modifier = Modifier.fillMaxSize().padding(scaffoldPadding)) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            userScrollEnabled = !lockPage
                        ) { index ->
                            val pageOffset = ((pagerState.currentPage - index) + pagerState.currentPageOffsetFraction).absoluteValue

                            BoxWithConstraints(Modifier.fillMaxSize().padding(24.dp).padding(bottom = if (lockPage) 0.dp else 24.dp)) {
                                val availableHeight = maxHeight
                                val sideBySide = maxWidth >= 840.dp || maxWidth > maxHeight
                                val animation: @Composable () -> Unit = {
                                    TutorialAnimation(
                                        lesson = lessons[index],
                                        active = pagerState.currentPage == index,
                                        pageOffset = pageOffset
                                    )
                                }

                                if (sideBySide) {
                                    Row(Modifier.widthIn(max = 960.dp).fillMaxSize().align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        InfoText(lessons[index], Modifier.weight(1f).widthIn(max = 400.dp)
                                            .heightIn(max = availableHeight).verticalScroll(rememberScrollState()))
                                        Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) { animation() }
                                    }
                                } else {
                                    Column(Modifier.widthIn(max = 560.dp).fillMaxSize().align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)) {
                                        // Reserve the same space on every page; text length must not resize the animation.
                                        Box(Modifier.fillMaxWidth().height(minOf(160.dp, availableHeight * 0.3f)),
                                            contentAlignment = Alignment.Center) {
                                            InfoText(lessons[index], Modifier.fillMaxWidth().verticalScroll(rememberScrollState()))
                                        }
                                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { animation() }
                                    }
                                }
                            }
                        }

                        if (!lockPage) {
                            PageIndicator(
                                pagerState = pagerState,
                                pageCount = lessons.size,
                                modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(bottom = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PageIndicator(
    pagerState: PagerState,
    pageCount: Int,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        repeat(pageCount) { index ->
            val isSelected = pagerState.currentPage == index
            val size by animateDpAsState(targetValue = if (isSelected) 10.dp else 8.dp, label = "size")
            val color by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                label = "color"
            )
            Box(modifier = Modifier.padding(horizontal = 4.dp).size(size).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun InfoText(lesson: TutorialLesson, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(horizontal = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(lesson.title), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(lesson.info), style = MaterialTheme.typography.bodyMedium)
    }
}
