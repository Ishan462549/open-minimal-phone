package com.example.ompprototype

import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.width
import android.content.SharedPreferences
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.semantics.Role
import org.json.JSONArray
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ompprototype.ui.theme.OMPPrototypeTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

private val toolboxApps = listOf(
    "Phone",
    "Messages",
    "Contacts",
    "Maps",
    "Spotify",
    "Camera",
    "Photos",
    "Notes",
    "Calendar",
    "Settings"
)

private val black = Color(0xFF000000)
private val white = Color(0xFFFFFFFF)
private val softWhite = Color(0xFFD0D0D0)
private val outline = Color(0xFF000000)

class MainActivity : ComponentActivity() {
    private var lockVisible by mutableStateOf(true)
    private var lockGeneration by mutableStateOf(0)
    private var pausedAt: Long? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OMPPrototypeTheme {
                OmpCarousel(
                    locked = lockVisible,
                    lockGeneration = lockGeneration,
                    onUnlock = { lockVisible = false }
                )
            }
        }
    }

    override fun onPause() {
        pausedAt = SystemClock.elapsedRealtime()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        pausedAt?.let { pauseStart ->
            if (SystemClock.elapsedRealtime() - pauseStart >= 15_000L) {
                lockVisible = true
                lockGeneration += 1
            }
            pausedAt = null
        }
    }
}

@Composable
private fun OmpCarousel(locked: Boolean, lockGeneration: Int, onUnlock: () -> Unit) {
    var openPage by remember { mutableStateOf<String?>(null) }
    var internetEnabled by remember { mutableStateOf(false) }
    var callConversation by remember { mutableStateOf<InboxMessage?>(null) }
    var phoneNumber by remember { mutableStateOf("") }
    val context = LocalContext.current
    var pinEnabled by remember { mutableStateOf(OmpPinStore.hasPin(context)) }
    var pinEntryVisible by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val centeredIndex by remember(listState) {
        derivedStateOf {
            val layout = listState.layoutInfo
            val center = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            layout.visibleItemsInfo
                .minByOrNull { abs(it.offset + it.size / 2 - center) }
                ?.index ?: 0
        }
    }

    LaunchedEffect(lockGeneration) {
        if (locked) pinEntryVisible = false
    }
    BackHandler(enabled = locked && pinEntryVisible) { pinEntryVisible = false }
    BackHandler(enabled = !locked && openPage != null) { openPage = null }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = black
    ) { insets ->
        when {
            locked && pinEntryVisible -> OmpPinEntryScreen(
                modifier = Modifier.fillMaxSize().padding(insets),
                onPinSubmitted = { enteredPin ->
                    if (OmpPinStore.matches(context, enteredPin)) {
                        pinEntryVisible = false
                        onUnlock()
                        true
                    } else false
                }
            )
            locked -> OmpLockScreen(
                modifier = Modifier.fillMaxSize().padding(insets),
                onSwipeUp = {
                    if (pinEnabled) pinEntryVisible = true else onUnlock()
                }
            )
            openPage == "Phone" -> PhoneToolScreen(
                modifier = Modifier.fillMaxSize().padding(insets),
                number = phoneNumber,
                onNumberChange = { phoneNumber = it },
                onMessage = { threadId ->
                    callConversation = sampleInbox.first { it.id == threadId }
                    openPage = "Messages"
                },
                onCall = { number ->
                    if (number.isNotBlank()) {
                        context.startActivity(
                            Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))
                        )
                    }
                }
            )
            openPage == "Messages" -> MessagesScreen(
                modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets).imePadding(),
                initialConversation = callConversation,
                returnToCalls = {
                    callConversation = null
                    openPage = "Phone"
                }
            )
            openPage == null -> BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(insets)
            ) {
                val cardHeight = 72.dp
                val centerPadding = ((maxHeight - cardHeight) / 2).coerceAtLeast(0.dp)

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = centerPadding),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
                ) {
                    itemsIndexed(toolboxApps) { index, app ->
                        val isCentered = index == centeredIndex
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp)
                                .height(cardHeight)
                                .graphicsLayer {
                                    val layout = listState.layoutInfo
                                    val item = layout.visibleItemsInfo.firstOrNull { it.index == index }
                                    if (item != null) {
                                        val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2f
                                        val itemCenter = item.offset + item.size / 2f
                                        val halfViewport = (layout.viewportEndOffset - layout.viewportStartOffset) / 2f
                                        val distance = if (halfViewport > 0f) {
                                            (abs(itemCenter - viewportCenter) / halfViewport).coerceIn(0f, 1f)
                                        } else 0f
                                        alpha = (1f - distance * 1.15f).coerceIn(0.08f, 1f)
                                        scaleX = if (isCentered) 1.16f else (1f - distance * 0.14f).coerceIn(0.82f, 1f)
                                        scaleY = if (isCentered) 1.16f else (1f - distance * 0.30f).coerceIn(0.72f, 1f)
                                    }
                                }
                                .border(BorderStroke(1.dp, outline), RectangleShape)
                                .clickable { openPage = app },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = app,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Normal,
                                color = white,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(insets)
                    .padding(horizontal = 24.dp)
            ) {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "‹  Back",
                    modifier = Modifier.clickable { openPage = null },
                    fontSize = 17.sp,
                    color = softWhite
                )
                Text(
                    text = openPage.orEmpty(),
                    modifier = Modifier.padding(top = 30.dp, bottom = 24.dp),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Medium,
                    color = white
                )
                if (openPage == "Settings") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Internet", fontSize = 20.sp, color = white)
                            Text(
                                if (internetEnabled) "On (prototype display only)" else "Off",
                                modifier = Modifier.padding(top = 6.dp),
                                fontSize = 14.sp,
                                color = softWhite
                            )
                        }
                        Switch(
                            checked = internetEnabled,
                            onCheckedChange = { internetEnabled = it }
                        )
                    }
                    Text(
                        text = "This switch is a visual prototype and does not change the phone’s network connection yet.",
                        modifier = Modifier.padding(top = 12.dp),
                        fontSize = 14.sp,
                        color = softWhite
                    )
                    Text(
                        text = "Set up call and message alerts",
                        modifier = Modifier
                            .padding(top = 30.dp)
                            .clickable {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            },
                        fontSize = 18.sp,
                        color = white
                    )
                    Text(
                        text = "Android grants broad notification access; OMP filters locally and displays only calls and messages.",
                        modifier = Modifier.padding(top = 8.dp),
                        fontSize = 14.sp,
                        color = softWhite
                    )
                    Text(
                        text = "Screen lock",
                        modifier = Modifier
                            .padding(top = 30.dp)
                            .clickable { openPage = "Screen lock" },
                        fontSize = 20.sp,
                        color = white
                    )
                    Text(
                        text = if (pinEnabled) "Four-digit PIN is on" else "Swipe to unlock; PIN is off",
                        modifier = Modifier.padding(top = 6.dp),
                        fontSize = 14.sp,
                        color = softWhite
                    )
                } else if (openPage == "Screen lock") {
                    PinSettingsPanel(
                        pinEnabled = pinEnabled,
                        onSavePin = { newPin ->
                            try {
                                OmpPinStore.setPin(context, newPin)
                                pinEnabled = true
                                true
                            } catch (_: Exception) {
                                false
                            }
                        },
                        onRemovePin = {
                            OmpPinStore.removePin(context)
                            pinEnabled = false
                        }
                    )
                } else {
                    PrototypeToolScreen(openPage.orEmpty())
                }
            }
        }
    }
}

@Composable
private fun PrototypeToolScreen(page: String) {
    var selectedContact by remember { mutableStateOf<String?>(null) }
    var playing by remember { mutableStateOf(false) }
    var photoCaptured by remember { mutableStateOf(false) }
    var noteAdded by remember { mutableStateOf(false) }

    when (page) {
        "Contacts" -> {
            if (selectedContact == null) {
                Text("＋  Add contact", fontSize = 18.sp, color = white)
                Spacer(Modifier.height(24.dp))
                listOf("Aarav Patel" to "A", "Ishan Mansuri" to "I", "Maya Shah" to "M", "Riya Mehta" to "R").forEach { (name, initial) ->
                    PrototypeRow(initial, name, "Mobile") { selectedContact = name }
                }
            } else {
                Text("‹  Contacts", modifier = Modifier.clickable { selectedContact = null }, fontSize = 16.sp, color = softWhite)
                Spacer(Modifier.height(52.dp))
                Text(selectedContact.orEmpty(), modifier = Modifier.fillMaxWidth(), fontSize = 27.sp, color = white, textAlign = TextAlign.Center)
                Text("Mobile", modifier = Modifier.fillMaxWidth().padding(top = 14.dp), fontSize = 15.sp, color = softWhite, textAlign = TextAlign.Center)
                Text("Call       Message", modifier = Modifier.fillMaxWidth().padding(top = 42.dp), fontSize = 18.sp, color = white, textAlign = TextAlign.Center)
            }
        }
        "Maps" -> {
            Text("Search places", modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp), fontSize = 17.sp, color = softWhite)
            Canvas(Modifier.fillMaxWidth().height(430.dp)) {
                val road = Color(0xFF343434)
                drawLine(road, Offset(size.width * .12f, size.height * .08f), Offset(size.width * .78f, size.height * .92f), 8f)
                drawLine(road, Offset(size.width * .02f, size.height * .55f), Offset(size.width * .98f, size.height * .27f), 8f)
                drawLine(road, Offset(size.width * .35f, 0f), Offset(size.width * .24f, size.height), 6f)
                drawLine(road, Offset(size.width * .78f, 0f), Offset(size.width * .72f, size.height), 6f)
                drawCircle(white, radius = 10.dp.toPx(), center = Offset(size.width * .53f, size.height * .48f))
            }
            Text("Current location", modifier = Modifier.padding(vertical = 18.dp), fontSize = 16.sp, color = white)
        }
        "Spotify" -> {
            Spacer(Modifier.height(32.dp))
            Box(Modifier.fillMaxWidth().height(210.dp), contentAlignment = Alignment.Center) {
                Text("♪", fontSize = 96.sp, color = softWhite)
            }
            Text("Nothing to Lose", modifier = Modifier.fillMaxWidth().padding(top = 24.dp), fontSize = 23.sp, color = white, textAlign = TextAlign.Center)
            Text("The OMP Sessions", modifier = Modifier.fillMaxWidth().padding(top = 8.dp), fontSize = 15.sp, color = softWhite, textAlign = TextAlign.Center)
            Text(if (playing) "Ⅱ" else "▶", modifier = Modifier.fillMaxWidth().padding(top = 34.dp).clickable { playing = !playing }, fontSize = 34.sp, color = white, textAlign = TextAlign.Center)
            Text("UP NEXT", modifier = Modifier.padding(top = 32.dp, bottom = 12.dp), fontSize = 13.sp, color = softWhite)
            PrototypeRow("01", "Quiet Morning", "The OMP Sessions") { playing = true }
        }
        "Camera" -> {
            Box(Modifier.fillMaxWidth().height(460.dp), contentAlignment = Alignment.Center) {
                Text(if (photoCaptured) "Photo captured" else "Camera preview", fontSize = 18.sp, color = softWhite)
            }
            Text(if (photoCaptured) "Retake" else "●", modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp).clickable { photoCaptured = !photoCaptured }, fontSize = 38.sp, color = white, textAlign = TextAlign.Center)
            Text("PHOTO      VIDEO", modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp), fontSize = 14.sp, color = softWhite, textAlign = TextAlign.Center)
        }
        "Photos" -> {
            Text("Library", fontSize = 17.sp, color = softWhite)
            Spacer(Modifier.height(18.dp))
            val shades = listOf(0xFF292929, 0xFF414141, 0xFF353535, 0xFF4A4A4A, 0xFF303030, 0xFF3B3B3B)
            shades.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { shade -> Box(Modifier.weight(1f).height(100.dp).background(Color(shade))) }
                }
                Spacer(Modifier.height(8.dp))
            }
            Text("Recent photos", modifier = Modifier.padding(top = 16.dp), fontSize = 15.sp, color = softWhite)
        }
        "Notes" -> {
            Text("＋  New note", modifier = Modifier.clickable { noteAdded = true }, fontSize = 18.sp, color = white)
            Spacer(Modifier.height(24.dp))
            if (noteAdded) PrototypeRow("Today", "New note", "Just now") {}
            PrototypeRow("Today", "Ideas for OMP", "Work on the home screen") {}
            PrototypeRow("Yesterday", "Things to remember", "A short note") {}
        }
        "Calendar" -> {
            val today = Calendar.getInstance()
            Text(SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(today.time), fontSize = 20.sp, color = white)
            Spacer(Modifier.height(26.dp))
            Text("S     M     T     W     T     F     S", modifier = Modifier.fillMaxWidth(), fontSize = 14.sp, color = softWhite, textAlign = TextAlign.Center)
            val firstDay = today.clone() as Calendar
            firstDay.set(Calendar.DAY_OF_MONTH, 1)
            val offset = firstDay.get(Calendar.DAY_OF_WEEK) - 1
            val days = firstDay.getActualMaximum(Calendar.DAY_OF_MONTH)
            val cells = List(offset) { " " } + (1..days).map { it.toString() }
            cells.chunked(7).forEach { week ->
                Text(week.joinToString("     "), modifier = Modifier.fillMaxWidth().padding(top = 19.dp), fontSize = 14.sp, color = white, textAlign = TextAlign.Center)
            }
            Text("UPCOMING", modifier = Modifier.padding(top = 34.dp, bottom = 14.dp), fontSize = 13.sp, color = softWhite)
            PrototypeRow("Today", "No events", "") {}
        }
        else -> Text("Ready", fontSize = 16.sp, color = softWhite)
    }
}

private data class InboxMessage(
    val id: String,
    val sender: String,
    val body: String,
    val time: String,
    val initiallyUnread: Boolean = false
)

private val sampleInbox = listOf(
    InboxMessage("maya-1", "Maya Shah",
        "Are we still meeting today? I’ll be at the café near the station around five. " +
            "I found a table by the window where we can spread out the sketches. " +
            "Bring your notebook if you can. Let me know if another time works better for you.",
        "9:41", true),
    InboxMessage("aarav-1", "Aarav Patel", "I’ll send it over this evening.", "8:56", true),
    InboxMessage("riya-1", "Riya Mehta", "See you soon", "Yesterday"),
    InboxMessage("kabir-1", "Kabir Shah", "Thanks, got it.", "Monday"),
    InboxMessage("family-1", "Family", "Dinner at 8?", "Sunday")
)

@Composable
private fun MessagesScreen(
    modifier: Modifier,
    initialConversation: InboxMessage?,
    returnToCalls: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("sample_inbox", 0) }
    var readIds by remember { mutableStateOf(prefs.getStringSet("read", emptySet()).orEmpty().toSet()) }
    var opened by remember(initialConversation) { mutableStateOf(initialConversation) }
    val inboxScroll = rememberLazyListState()
    val message = opened
    LaunchedEffect(message?.id) {
        if (message != null && message.initiallyUnread && message.id !in readIds) {
            readIds = readIds + message.id
            prefs.edit().putStringSet("read", readIds).apply()
        }
    }
    BackHandler(enabled = message != null) {
        if (initialConversation != null) returnToCalls() else opened = null
    }

    Column(modifier.padding(horizontal = 24.dp).padding(top = 20.dp)) {
        Text(message?.sender ?: "Messages", fontSize = 26.sp, fontWeight = FontWeight.Medium, color = white)
        if (message != null) {
            ReplyThread(message, prefs, Modifier.weight(1f))
        } else {
            val (unread, read) = sampleInbox.partition { it.initiallyUnread && it.id !in readIds }
            LazyColumn(state = inboxScroll, modifier = Modifier.fillMaxSize().padding(top = 30.dp)) {
                for ((label, messages) in listOf("New messages" to unread, "Messages" to read)) {
                    if (messages.isEmpty()) continue
                    item(key = label) {
                        Text(label, modifier = Modifier.padding(bottom = 8.dp), fontSize = 14.sp, color = softWhite)
                    }
                    itemsIndexed(messages, key = { _, entry -> entry.id }) { _, entry ->
                        val latest = prefs.getString("latest_reply_" + entry.id, null)
                        val preview = latest?.let { "You: $it" } ?: entry.body
                        val time = prefs.getString("reply_time_" + entry.id, null) ?: entry.time
                        MessageListRow(entry.sender, preview, time, entry in unread) {
                            opened = entry
                        }
                    }
                    item { Spacer(Modifier.height(28.dp)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ReplyThread(message: InboxMessage, prefs: SharedPreferences, modifier: Modifier) {
    val contextForTime = LocalContext.current
    val historyKey = "replies_" + message.id
    val draftKey = "draft_" + message.id
    var replies by remember(message.id) {
        val history = JSONArray(prefs.getString(historyKey, "[]"))
        mutableStateOf(List(history.length()) { history.getString(it) })
    }
    var input by remember(message.id) {
        val saved = prefs.getString(draftKey, "").orEmpty()
        mutableStateOf(TextFieldValue(saved, selection = TextRange(saved.length)))
    }
    val draft = input.text
    val focus = LocalFocusManager.current
    var typing by remember(message.id) { mutableStateOf(false) }
    fun updateInput(value: TextFieldValue) {
        if (value.text != input.text) prefs.edit().putString(draftKey, value.text).apply()
        input = value
    }
    BackHandler(enabled = typing) { focus.clearFocus() }
    val scroll = rememberLazyListState()
    val bubble = Color(0xFFE4E4E4)
    LaunchedEffect(replies.size) {
        if (replies.isNotEmpty()) scroll.scrollToItem(replies.size)
    }
    Column(modifier.fillMaxWidth()) {
        LazyColumn(
            state = scroll,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(message.time, fontSize = 13.sp, color = softWhite)
                Spacer(Modifier.height(12.dp))
                MessageBubble(message.body, outgoing = false)
            }
            items(replies.size) { index ->
                MessageBubble(replies[index], outgoing = true)
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            InterceptPlatformTextInput(interceptor = { _, _ -> kotlinx.coroutines.awaitCancellation() }) {
                BasicTextField(
                    value = input,
                    onValueChange = ::updateInput,
                    modifier = Modifier.weight(1f).onFocusChanged { typing = it.isFocused }.background(bubble, RoundedCornerShape(22.dp)),
                    textStyle = TextStyle(color = black, fontSize = 16.sp, lineHeight = 22.sp),
                    cursorBrush = SolidColor(black),
                    maxLines = 4,
                    decorationBox = { field ->
                        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = Alignment.CenterStart) {
                            if (draft.isEmpty()) Text("Reply", color = Color.DarkGray, fontSize = 16.sp)
                            field()
                        }
                    }
                )
            }
            Box(Modifier.heightIn(min = 48.dp).clickable(enabled = draft.isNotBlank(), role = Role.Button) {
                val body = draft.trim()
                if (body.isNotEmpty()) {
                    val updated = replies + body
                    prefs.edit().putString(historyKey, JSONArray(updated).toString())
                        .putString("latest_reply_" + message.id, body)
                        .putString("reply_time_" + message.id, android.text.format.DateFormat.getTimeFormat(contextForTime).format(Date()))
                        .remove(draftKey).apply()
                    replies = updated
                    input = TextFieldValue("")
                }
            }.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                Text("Send", color = if (draft.isNotBlank()) white else Color.Gray, fontSize = 16.sp)
            }
        }
        if (typing) {
            ReplyKeyboard { key ->
                var start = input.selection.min
                val end = input.selection.max
                val insert = if (key == "⌫") "" else key
                if (key == "⌫" && start == end && start > 0) {
                    start = Character.offsetByCodePoints(input.text, start, -1)
                }
                val edited = input.text.replaceRange(start, end, insert)
                updateInput(TextFieldValue(edited, TextRange(start + insert.length)))
            }
        }
    }
}

@Composable
private fun MessageBubble(body: String, outgoing: Boolean) {
    val fill = Color(0xFF767676)
    val tailWidth = 8.dp
    Box(
        modifier = Modifier.fillMaxWidth().padding(
            start = if (outgoing) 32.dp else 0.dp,
            end = if (outgoing) 0.dp else 32.dp
        ),
        contentAlignment = if (outgoing) AbsoluteAlignment.CenterRight else AbsoluteAlignment.CenterLeft
    ) {
        Text(
            text = body, color = white, fontSize = 16.sp, lineHeight = 23.sp,
            modifier = Modifier.drawBehind {
                val tail = tailWidth.toPx()
                val left = if (outgoing) 0f else tail
                val radius = 16.dp.toPx()
                drawRoundRect(fill, Offset(left, 0f), Size(size.width - tail, size.height),
                    CornerRadius(radius, radius))
                fun x(fromTip: Float) = if (outgoing) size.width - fromTip else fromTip
                val bottom = size.height
                drawPath(Path().apply {
                    moveTo(x(tail + 4.dp.toPx()), bottom - 20.dp.toPx())
                    quadraticTo(x(tail), bottom - 7.dp.toPx(), x(0f), bottom - 2.dp.toPx())
                    quadraticTo(x(tail), bottom - 1.dp.toPx(), x(tail + 12.dp.toPx()), bottom - 7.dp.toPx())
                    close()
                }, fill)
            }.absolutePadding(
                left = if (outgoing) 14.dp else 14.dp + tailWidth,
                right = if (outgoing) 14.dp + tailWidth else 14.dp,
                top = 9.dp, bottom = 9.dp
            )
        )
    }
}

@Composable
private fun MessageListRow(sender: String, preview: String, time: String, unread: Boolean, onOpen: () -> Unit) {
    Column(modifier = Modifier.clickable(onClick = onOpen)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(76.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    sender,
                    fontSize = 17.sp,
                    fontWeight = if (unread) FontWeight.Medium else FontWeight.Normal,
                    color = white
                )
                Text(
                    preview,
                    modifier = Modifier.padding(top = 5.dp),
                    fontSize = 14.sp,
                    color = if (unread) softWhite else Color(0xFF929292),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(time, fontSize = 12.sp, color = if (unread) white else Color(0xFF929292))
                if (unread) {
                    Spacer(Modifier.height(7.dp))
                    Box(Modifier.size(7.dp).background(white, RoundedCornerShape(50)))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color(0xFF4A4A4A)))
    }
}

@Composable
private fun PrototypeRow(leading: String, title: String, detail: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(leading, modifier = Modifier.padding(end = 14.dp), fontSize = 16.sp, color = softWhite)
            Text(title, modifier = Modifier.weight(1f), fontSize = 18.sp, color = white)
            if (detail.isNotBlank() && detail.length < 12) Text(detail, fontSize = 13.sp, color = softWhite)
        }
        if (detail.isNotBlank() && detail.length >= 12) Text(detail, modifier = Modifier.padding(start = 32.dp, top = 6.dp), fontSize = 14.sp, color = softWhite)
    }
}

@Composable
private fun OmpLockScreen(
    modifier: Modifier = Modifier,
    onSwipeUp: () -> Unit
) {
    val swipeThreshold = with(LocalDensity.current) { 80.dp.toPx() }
    var dragDistance = 0f

    Box(
        modifier = modifier.pointerInput(swipeThreshold) {
            detectVerticalDragGestures(
                onVerticalDrag = { change, amount ->
                    change.consume()
                    dragDistance += amount
                },
                onDragEnd = {
                    if (dragDistance < -swipeThreshold) onSwipeUp()
                    dragDistance = 0f
                },
                onDragCancel = { dragDistance = 0f }
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnalogClock()
            Text(
                text = currentDateText(),
                modifier = Modifier.padding(top = 16.dp),
                fontSize = 17.sp,
                color = softWhite
            )
        }
        if (OmpAlertStore.alerts.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OmpAlertStore.alerts.take(3).forEach { alert ->
                    Text(
                        text = alert.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = white,
                        textAlign = TextAlign.Center
                    )
                    if (alert.body.isNotBlank()) {
                        Text(
                            text = alert.body,
                            modifier = Modifier.padding(top = 6.dp),
                            fontSize = 15.sp,
                            color = softWhite,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun PhoneToolScreen(
    modifier: Modifier = Modifier,
    number: String,
    onNumberChange: (String) -> Unit,
    onMessage: (String) -> Unit,
    onCall: (String) -> Unit
) {
    var expandedCall by remember { mutableStateOf<RecentCall?>(null) }
    var showDial by remember { mutableStateOf(false) }
    BackHandler(enabled = showDial) { showDial = false }

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
                .height(48.dp).border(1.dp, softWhite, RoundedCornerShape(6.dp)).selectableGroup(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("Calls", "Dial").forEachIndexed { index, label ->
                if (index == 1) Spacer(Modifier.width(1.dp).height(24.dp).background(Color.Gray))
                val dial = index == 1
                val selected = showDial == dial
                Box(
                    Modifier.weight(1f).fillMaxSize().selectable(selected = selected, role = Role.Tab,
                        onClick = { showDial = dial }),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (selected) white else Color.LightGray,
                        fontSize = 17.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
        val panel = Modifier.fillMaxWidth().weight(1f)
        if (showDial) {
            PhoneDialPanel(panel, number, onNumberChange, onCall)
        } else {
            LazyColumn(modifier = panel.padding(horizontal = 24.dp)) {
                itemsIndexed(sampleCalls) { _, call ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            expandedCall = if (expandedCall == call) null else call
                        }.padding(vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(call.name, color = white, fontSize = 18.sp)
                            Text(call.direction, color = softWhite, fontSize = 14.sp)
                        }
                        Text(call.time, color = softWhite, fontSize = 13.sp)
                    }
                    if (expandedCall == call) {
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CallAction("Call", Modifier.weight(1f)) {
                                onNumberChange(call.number)
                                showDial = true
                            }
                            CallAction("Message", Modifier.weight(1f)) { onMessage(call.threadId) }
                        }
                    }
                    Spacer(Modifier.fillMaxWidth().height(0.5.dp).background(Color.DarkGray))
                }
            }
        }
    }
}

@Composable
private fun CallAction(label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(48.dp).background(Color(0xFF303030), RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = white, fontSize = 16.sp)
    }
}

private data class RecentCall(val name: String, val number: String, val direction: String, val time: String, val threadId: String)

private val sampleCalls = listOf(
    RecentCall("Maya Shah", "+12025550101", "Incoming", "9:41", "maya-1"),
    RecentCall("Aarav Patel", "+12025550102", "Outgoing", "Yesterday", "aarav-1"),
    RecentCall("Riya Mehta", "+12025550103", "Missed", "Monday", "riya-1")
)

@Composable
private fun PhoneDialPanel(
    modifier: Modifier,
    number: String,
    onNumberChange: (String) -> Unit,
    onCall: (String) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Box(modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp)
                .padding(bottom = 100.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = number.ifBlank { "Enter number" },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                fontSize = 25.sp,
                color = if (number.isBlank()) softWhite else white,
                textAlign = TextAlign.Center
            )
            PinKeypad(
                onDigit = { digit -> onNumberChange(number + digit) },
                onDelete = { if (number.isNotEmpty()) onNumberChange(number.dropLast(1)) }
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp)
                .height(64.dp)
                .then(
                    if (isPressed) Modifier.border(0.75.dp, white, RoundedCornerShape(12.dp))
                    else Modifier
                )
                .clickable(
                    enabled = number.isNotBlank(),
                    interactionSource = interactionSource,
                    indication = null
                ) { onCall(number) },
            contentAlignment = Alignment.Center
        ) {
            CallHandsetIcon(Modifier.size(34.dp))
        }
    }
}

@Composable
private fun CallHandsetIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val scale = minOf(size.width, size.height) / 24f
        val offsetX = (size.width - 24f * scale) / 2f
        val offsetY = (size.height - 24f * scale) / 2f
        val handset = Path().apply {
            moveTo(6.62f, 10.79f)
            cubicTo(8.06f, 13.62f, 10.38f, 15.94f, 13.21f, 17.38f)
            lineTo(15.41f, 15.18f)
            cubicTo(15.69f, 14.90f, 16.08f, 14.82f, 16.45f, 14.95f)
            cubicTo(17.63f, 15.34f, 18.88f, 15.55f, 20.17f, 15.55f)
            cubicTo(20.72f, 15.55f, 21.17f, 16.00f, 21.17f, 16.55f)
            lineTo(21.17f, 20.04f)
            cubicTo(21.17f, 20.59f, 20.72f, 21.04f, 20.17f, 21.04f)
            cubicTo(10.68f, 21.04f, 2.96f, 13.32f, 2.96f, 3.83f)
            cubicTo(2.96f, 3.28f, 3.41f, 2.83f, 3.96f, 2.83f)
            lineTo(7.45f, 2.83f)
            cubicTo(8.00f, 2.83f, 8.45f, 3.28f, 8.45f, 3.83f)
            cubicTo(8.45f, 5.12f, 8.66f, 6.37f, 9.05f, 7.55f)
            cubicTo(9.18f, 7.92f, 9.10f, 8.31f, 8.82f, 8.59f)
            close()
        }
        withTransform({
            translate(left = offsetX, top = offsetY)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        }) {
            drawPath(handset, white, style = Stroke(width = 0.75.dp.toPx()))
        }
    }
}

private enum class PinSetupStage { Idle, EnterPin, ConfirmPin }

@Composable
private fun PinSettingsPanel(
    pinEnabled: Boolean,
    onSavePin: (String) -> Boolean,
    onRemovePin: () -> Unit
) {
    var stage by remember { mutableStateOf(PinSetupStage.Idle) }
    var firstPin by remember { mutableStateOf("") }
    var entered by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    if (stage == PinSetupStage.Idle) {
        Text(
            text = if (pinEnabled) "PIN enabled" else "No PIN set. Swipe opens the phone.",
            fontSize = 16.sp,
            color = softWhite
        )
        Text(
            text = if (pinEnabled) "Change four-digit PIN" else "Set a four-digit PIN",
            modifier = Modifier
                .padding(top = 24.dp)
                .clickable {
                    stage = PinSetupStage.EnterPin
                    firstPin = ""
                    entered = ""
                    message = null
                },
            fontSize = 18.sp,
            color = white
        )
        if (pinEnabled) {
            Text(
                text = "Remove PIN",
                modifier = Modifier
                    .padding(top = 22.dp)
                    .clickable {
                        onRemovePin()
                        message = "PIN removed. Swipe to unlock is on."
                    },
                fontSize = 18.sp,
                color = white
            )
        }
        message?.let {
            Text(it, modifier = Modifier.padding(top = 18.dp), fontSize = 14.sp, color = softWhite)
        }
    } else {
        Text(
            text = if (stage == PinSetupStage.EnterPin) "Enter a new PIN" else "Enter it again to confirm",
            fontSize = 16.sp,
            color = softWhite
        )
        Text(
            text = pinDots(entered.length),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            fontSize = 24.sp,
            color = white,
            textAlign = TextAlign.Center
        )
        PinKeypad(
            onDigit = { digit ->
                if (entered.length < 4) {
                    entered += digit
                    if (entered.length == 4) {
                        if (stage == PinSetupStage.EnterPin) {
                            firstPin = entered
                            entered = ""
                            stage = PinSetupStage.ConfirmPin
                            message = null
                        } else if (entered == firstPin) {
                            if (onSavePin(entered)) {
                                stage = PinSetupStage.Idle
                                entered = ""
                                firstPin = ""
                                message = "PIN saved. It will be required after relocking."
                            } else {
                                stage = PinSetupStage.Idle
                                entered = ""
                                firstPin = ""
                                message = "PIN could not be saved. Please try again."
                            }
                        } else {
                            stage = PinSetupStage.EnterPin
                            entered = ""
                            firstPin = ""
                            message = "PINs did not match. Start again."
                        }
                    }
                }
            },
            onDelete = { if (entered.isNotEmpty()) entered = entered.dropLast(1) }
        )
        message?.let {
            Text(it, modifier = Modifier.padding(top = 14.dp), fontSize = 14.sp, color = softWhite)
        }
        Text(
            text = "Cancel",
            modifier = Modifier
                .padding(top = 18.dp)
                .clickable {
                    stage = PinSetupStage.Idle
                    entered = ""
                    firstPin = ""
                    message = null
                },
            fontSize = 16.sp,
            color = softWhite
        )
    }
}

@Composable
private fun OmpPinEntryScreen(
    modifier: Modifier = Modifier,
    onPinSubmitted: (String) -> Boolean
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        PinUnlockPanel(onPinSubmitted = onPinSubmitted)
    }
}

@Composable
private fun PinUnlockPanel(
    modifier: Modifier = Modifier,
    onPinSubmitted: (String) -> Boolean
) {
    var entered by remember { mutableStateOf("") }
    var incorrect by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (incorrect) "Incorrect PIN" else "Enter PIN",
            fontSize = 15.sp,
            color = softWhite
        )
        Text(
            text = pinDots(entered.length),
            modifier = Modifier.padding(vertical = 10.dp),
            fontSize = 21.sp,
            color = white
        )
        PinKeypad(
            onDigit = { digit ->
                if (entered.length < 4) {
                    val candidate = entered + digit
                    if (candidate.length == 4) {
                        if (onPinSubmitted(candidate)) {
                            entered = ""
                            incorrect = false
                        } else {
                            entered = ""
                            incorrect = true
                        }
                    } else {
                        entered = candidate
                        incorrect = false
                    }
                }
            },
            onDelete = {
                if (entered.isNotEmpty()) entered = entered.dropLast(1)
                incorrect = false
            }
        )
    }
}

@Composable
private fun PinKeypad(onDigit: (String) -> Unit, onDelete: () -> Unit) {
    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEach { digit -> PinKey(digit, onClick = { onDigit(digit) }) }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.size(56.dp))
            PinKey("0", onClick = { onDigit("0") })
            PinKey("⌫", onClick = onDelete)
        }
    }
}

@Composable
private fun PinKey(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 24.sp, color = white)
    }
}

private fun pinDots(count: Int): String =
    (0 until 4).joinToString("  ") { index -> if (index < count) "●" else "○" }

@Composable
private fun AnalogClock() {
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val calendar = remember(nowMillis) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val hourAngle = ((calendar.get(Calendar.HOUR) % 12) + calendar.get(Calendar.MINUTE) / 60f) * 30f
    val minuteAngle = (calendar.get(Calendar.MINUTE) + calendar.get(Calendar.SECOND) / 60f) * 6f
    val secondAngle = calendar.get(Calendar.SECOND) * 6f
    val face = black
    val handColor = white

    Canvas(modifier = Modifier.size(190.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = minOf(size.width, size.height) * 0.48f
        drawCircle(color = face, radius = radius, center = center)
        for (mark in 0 until 60) {
            val radians = Math.toRadians(mark * 6.0 - 90.0)
            val outer = radius * 0.91f
            val inner = radius * if (mark % 5 == 0) 0.79f else 0.87f
            val start = Offset(
                center.x + cos(radians).toFloat() * inner,
                center.y + sin(radians).toFloat() * inner
            )
            val finish = Offset(
                center.x + cos(radians).toFloat() * outer,
                center.y + sin(radians).toFloat() * outer
            )
            drawLine(
                color = handColor,
                start = start,
                end = finish,
                strokeWidth = if (mark % 5 == 0) 2.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        fun drawHand(angle: Float, length: Float, width: Float, color: Color) {
            val radians = Math.toRadians(angle.toDouble() - 90.0)
            val end = Offset(
                center.x + cos(radians).toFloat() * radius * length,
                center.y + sin(radians).toFloat() * radius * length
            )
            drawLine(color, center, end, strokeWidth = width.dp.toPx(), cap = StrokeCap.Round)
        }

        drawHand(hourAngle, 0.48f, 4.dp.value, handColor)
        drawHand(minuteAngle, 0.70f, 2.5.dp.value, handColor)
        drawHand(secondAngle, 0.80f, 1.dp.value, white)
        drawCircle(color = handColor, radius = 3.dp.toPx(), center = center)
    }
}

private fun currentDateText(): String =
    SimpleDateFormat("EEEE, d MMMM", Locale.ENGLISH).format(Date())

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun OmpLockPreview() {
    OMPPrototypeTheme { OmpLockScreen(onSwipeUp = {}) }
}
