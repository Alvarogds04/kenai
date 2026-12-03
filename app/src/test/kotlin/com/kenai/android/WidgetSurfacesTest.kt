package com.kenai.android

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Source guards for the Widgets (Compose and Android classes only compile in CI), in the style of [GlanceSurfacesTest]. */
class WidgetSurfacesTest {
    private val main = "src/main/kotlin/com/kenai/android/"
    private fun read(path: String) = File(path).readText()
    private val manifest get() = read("src/main/AndroidManifest.xml")

    /** Every widget source: the providers the product keeps (KN-26), the hub, the pictures, the pure logic and the day's count. */
    private val widgets = listOf(
        "CharacterBigWidget" to "kenai_big_widget_info",
        "UsageRingWidget" to "kenai_ring_widget_info",
        // «Sesiones y actividad» (KN-13): the redesign in place of the old summary, same class, receiver and provider file.
        "GlanceWidget" to "kenai_widget_info",
    )
    private val sources = (
        widgets.map { "app/${it.first}.kt" } +
            listOf(
                "app/WidgetHub.kt", "app/CharacterBitmap.kt", "app/RingBitmap.kt", "app/BarBitmap.kt", "app/TodayStore.kt",
                "core/WidgetData.kt", "core/ActivityPlan.kt", "core/RetiredWidgets.kt", "core/TodayCounter.kt", "core/LaunchScreen.kt",
            )
        ).associateWith { read(main + it) }

    @Test fun theWidgetsAreRegisteredAndNeverWakeOnATimer() {
        for ((cls, info) in widgets) {
            assertTrue(manifest.contains("""android:name=".app.$cls""""))
            assertTrue(manifest.contains("@xml/$info"))
            val xml = read("src/main/res/xml/$info.xml")
            assertTrue(xml.contains("""android:updatePeriodMillis="0""""))
            assertTrue(xml.contains("""android:widgetCategory="home_screen""""))
        }
    }

    /** KN-26 (S1): the Widgets the product withdrew are no longer declared, offered or drawable, and no file of theirs survives. */
    @Test fun onlyTheWidgetsThatStayAreDeclaredAndNothingWithdrawnIsLeft() {
        // A <receiver> in the manifest is what the picker offers and what the system holds on to for an instance already on a home screen, so
        // the declared list and the providers the hub draws must be the same one: nothing extra offered, nothing missing.
        val declared = Regex("""android:name="\.app\.(\w*Widget)""").findAll(manifest).map { it.groupValues[1] }.toSet()
        assertEquals("the manifest and the hub disagree on which Widgets exist", widgets.map { it.first }.toSet(), declared)
        // Withdrawn by KN-26: Solo (2x2) and StatusPill (4x1) in its first unit, then the four shells KN-13 retired (List, Alert, Today,
        // Mood) in its second. A file of theirs left behind is a finding, not a warning.
        val withdrawn = mapOf(
            "SoloWidget" to listOf(
                "app/SoloWidget.kt", "res/xml/kenai_solo_widget_info.xml", "res/layout/widget_solo.xml",
                "res/layout/widget_preview_solo.xml", "res/drawable/widget_preview_image_solo.xml",
            ),
            "StatusPillWidget" to listOf(
                "app/StatusPillWidget.kt", "res/xml/kenai_pill_widget_info.xml", "res/layout/widget_pill.xml",
                "res/layout/widget_preview_pill.xml", "res/drawable/widget_preview_image_pill.xml",
            ),
            "ListWidget" to listOf(
                "app/ListWidget.kt", "res/xml/kenai_list_widget_info.xml",
                "res/layout/widget_preview_list.xml", "res/drawable/widget_preview_image_list.xml",
            ),
            "WaitingAlertWidget" to listOf(
                "app/WaitingAlertWidget.kt", "res/xml/kenai_alert_widget_info.xml",
                "res/layout/widget_preview_alert.xml", "res/drawable/widget_preview_image_alert.xml",
            ),
            "TodayWidget" to listOf(
                "app/TodayWidget.kt", "res/xml/kenai_today_widget_info.xml",
                "res/layout/widget_preview_today.xml", "res/drawable/widget_preview_image_today.xml",
            ),
            "MoodWidget" to listOf(
                "app/MoodWidget.kt", "res/xml/kenai_mood_widget_info.xml",
                "res/layout/widget_preview_mood.xml", "res/drawable/widget_preview_image_mood.xml",
            ),
        )
        for ((cls, files) in withdrawn) {
            assertFalse("$cls is declared again", manifest.contains(".app.$cls"))
            assertFalse("$cls is drawn again", sources.getValue("app/WidgetHub.kt").contains("Kind($cls::class.java)"))
            for (f in files) {
                val path = if (f.startsWith("app/")) main + f else "src/main/$f"
                assertFalse("$path is back", File(path).exists())
            }
        }
        // The retired card and its one line went with them: it was the only thing the last two shells still drew.
        assertFalse("the retired card is back", File(main + "app/RetiredWidgetCard.kt").exists())
        assertFalse("the retired card's layout is back", File("src/main/res/layout/widget_retired.xml").exists())
    }

    /**
     * KN-26 (S3, S4): the label the manifest gives each surviving provider is what the picker shows, and Ajustes → Widgets names those same
     * three, by their own labels. One story, one list: the section cannot name a Widget nobody can add, and cannot forget one that is there.
     */
    @Test fun theWidgetsSectionNamesExactlyTheWidgetsThePickerOffers() {
        val offered = widgets.map { (cls, _) ->
            Regex("""android:name="\.app\.$cls"[^>]*android:label="@string/(\w+)""").find(manifest)!!.groupValues[1]
        }.toSet()
        assertEquals("two providers share a label", widgets.size, offered.size)
        val section = read(main + "ui/SettingsScreens.kt")
            .substringAfter("R.string.settings_section_widgets").substringBefore("R.string.settings_section_more")
        val named = Regex("""R\.string\.(widget_\w+_label)""").findAll(section).map { it.groupValues[1] }.toSet()
        assertEquals("Ajustes and the picker disagree on which Widgets exist", offered, named)
        // The labels are real strings in both languages, so the section cannot show a name the system does not have.
        for (locale in listOf("values", "values-es")) {
            val table = read("src/main/res/$locale/strings.xml")
            for (key in offered) assertTrue("$locale has no $key", table.contains("""name="$key""""))
        }
    }

    /** KN-26 (S1): no word of a withdrawn Widget survives in either language, so nothing can offer one again by its name. */
    @Test fun theWordsOfTheWithdrawnWidgetsAreGone() {
        val tables = File("../i18n/app-strings.json").readText() + File("../i18n/app-strings.es.json").readText()
        val gone = listOf(
            "widget_list_label", "widget_list_description", "widget_alert_label", "widget_alert_description",
            "widget_today_label", "widget_today_description", "widget_mood_label", "widget_mood_description",
            "widget_retired_text", "widget_today_cd", "widget_sample_two",
            // Only the alert's preview read these: the sample words of the waiting card now come from core, in the phone's language.
            "widget_sample_header", "widget_sample_waiting_ok", "widget_sample_question", "widget_sample_approval",
        )
        for (key in gone) assertFalse("$key is back", tables.contains("\"$key\""))
        // The names the picker still shows are there, in the tables and in the generated resources.
        val strings = read("src/main/res/values/strings.xml")
        for (key in listOf("widget_activity_label", "widget_big_label", "widget_ring_label")) assertTrue(key, strings.contains("name=\"$key\""))
    }

    @Test fun noWidgetSourceTouchesAnythingBeyondTheGlance() {
        // Agent names, state words and colours only: no step text, no command, no file, no answer.
        for ((name, src) in sources) {
            for (word in listOf("statusText", "finalLine", "steps", ".command", "files", "project")) assertFalse("$name uses $word", src.contains(word))
        }
    }

    @Test fun noWidgetCanDecideAnything() {
        for ((name, src) in sources) {
            for (word in listOf("decide", "allow", "deny", "approve", "answer", "unpair")) assertFalse("$name uses $word", src.contains(word, ignoreCase = true))
        }
        assertFalse(read("src/main/res/layout/widget_glance.xml").contains("Button"))
    }

    @Test fun noTimerAndNoLibrary() {
        for ((name, src) in sources) {
            for (word in listOf("WorkManager", "postDelayed", "Handler(", "Timer", "androidx.glance")) assertFalse("$name uses $word", src.contains(word))
            if (name != "app/WidgetHub.kt") assertFalse("$name uses AlarmManager", src.contains("AlarmManager"))
        }
        // The one alarm: the Today widget at local midnight. Inexact and not waking the phone, so no exact-alarm permission and no wake-ups.
        val hub = sources.getValue("app/WidgetHub.kt")
        assertEquals(1, Regex("alarms\\.set\\(").findAll(hub).count())
        assertTrue(hub.contains("alarms.set(AlarmManager.RTC,"))
        for (word in listOf("RTC_WAKEUP", "setExact", "setAlarmClock", "setRepeating", "setInexactRepeating", "SCHEDULE_EXACT_ALARM", "USE_EXACT_ALARM")) {
            assertFalse(word, hub.contains(word))
            assertFalse("manifest asks for $word", manifest.contains(word))
        }
        assertFalse(read("build.gradle.kts").contains("androidx.glance"))
    }

    @Test fun everyPendingIntentIsImmutableAndExplicit() {
        val hub = sources.getValue("app/WidgetHub.kt")
        // Open the app, open a session, open a screen: three, all immutable, the last two through LaunchActivity.
        assertEquals(3, Regex("PendingIntent.getActivity").findAll(hub).count())
        // Plus the midnight alarm: one explicit, immutable broadcast to «Sesiones y actividad».
        assertEquals(1, Regex("PendingIntent.getBroadcast").findAll(hub).count())
        assertTrue(hub.contains("Intent(ACTION_MIDNIGHT).setClass(context, GlanceWidget::class.java)"))
        assertEquals(4, Regex("FLAG_IMMUTABLE").findAll(hub).count())
        assertEquals(2, Regex("Intent\\(context, LaunchActivity::class.java\\)").findAll(hub).count())
        assertTrue(hub.contains("Intent(context, MainActivity::class.java)"))
        for ((name, src) in sources) {
            if (name == "app/WidgetHub.kt") continue
            assertFalse("$name builds its own PendingIntent", src.contains("PendingIntent.get"))
            assertFalse("$name builds its own Intent", src.contains("Intent(\""))
        }
    }

    @Test fun everyRowAndEveryWidgetHasItsOwnRequestCode() {
        val hub = sources.getValue("app/WidgetHub.kt")
        val codes = Regex("""const val CODE_\w+ = (0x[0-9A-Fa-f]+)""").findAll(hub).map { it.groupValues[1] }.toList()
        assertEquals(9, codes.size)
        assertEquals(codes.size, codes.toSet().size)
        // The rows use CODE_GLANCE_ROW + index: the ranges must not run into the next code.
        val values = codes.map { it.removePrefix("0x").toInt(16) }.sorted()
        assertTrue(values.zipWithNext().all { (a, b) -> b - a >= 16 })
        assertTrue(sources.getValue("app/GlanceWidget.kt").contains("WidgetHub.CODE_GLANCE_ROW + i"))
        // Every surviving provider uses its own code, and the family uses each code once: no two PendingIntents are the same one.
        val used = widgets.map { (cls, _) -> Regex("""WidgetHub\.(CODE_\w+)""").findAll(sources.getValue("app/$cls.kt")).map { it.groupValues[1] }.toSet() }
        for (u in used) assertTrue(u.isNotEmpty())
        val flat = used.flatten()
        assertEquals("a code is shared by two Widgets: $flat", flat.size, flat.toSet().size)
    }

    @Test fun theImageAndTheBadgeAreDescribed() {
        assertTrue(sources.getValue("app/GlanceWidget.kt").contains("setContentDescription(R.id.glance_badge"))
        for ((cls, _) in widgets) {
            val src = sources.getValue("app/$cls.kt")
            assertTrue("$cls has no content description", src.contains("setContentDescription("))
        }
        for (layout in File("src/main/res/layout").listFiles()!!.filter { it.name.startsWith("widget_") }) {
            for (img in Regex("""<ImageView[^>]*>""").findAll(layout.readText())) {
                val tag = img.value
                assertTrue("${layout.name}: an image with neither a description nor importantForAccessibility=no: $tag",
                    tag.contains("android:contentDescription") || tag.contains("""android:importantForAccessibility="no""""))
            }
        }
    }

    @Test fun everyChangeOfThePictureReachesTheHub() {
        val model = read(main + "app/AppModel.kt")
        val push = model.substringAfter("private fun pushGlance()").substringBefore("private fun refreshIsland()")
        assertTrue(push.contains("WidgetHub.update"))
        // One push for every Widget: «Sesiones y actividad» goes through the hub like the rest, with no push of its own (KN-13 L5).
        assertFalse("the old summary push is gone", push.contains("GlanceWidget.update"))
        assertTrue(sources.getValue("app/WidgetHub.kt").contains("if (content == last) return"))
        // And the hub reaches every kind, the retired shells included.
        val hub = sources.getValue("app/WidgetHub.kt")
        for ((cls, _) in widgets) assertTrue("the hub never draws $cls", hub.contains("Kind($cls::class.java)"))
    }

    @Test fun theActivityWidgetKeepsItsReceiverAndItsProviderAndNowDrawsTheSessions() {
        // The redesign in place (KN-13 L5): same names, same provider file, so the instances already placed survive.
        assertTrue(manifest.contains("""android:name=".app.GlanceWidget""""))
        assertTrue(manifest.contains("@xml/kenai_widget_info"))
        assertTrue(manifest.contains("""android:label="@string/widget_activity_label""""))
        assertTrue(File("src/main/res/layout/widget_glance.xml").exists())
        val info = read("src/main/res/xml/kenai_widget_info.xml")
        assertTrue(info.contains("""android:targetCellWidth="4""""))
        assertTrue(info.contains("""android:targetCellHeight="3""""))
        assertTrue(info.contains("""android:initialLayout="@layout/widget_glance""""))
        val src = read(main + "app/GlanceWidget.kt")
        // Its data is the Widgets' content, and a row opens its agent; a tap anywhere else opens the app.
        assertTrue(src.contains("fun views(context: Context, c: WidgetContent)"))
        assertTrue(src.contains("ActivityPlan.of("))
        assertTrue(src.contains("WidgetHub.openApp(") && src.contains("WidgetHub.CODE_GLANCE"))
        assertTrue(src.contains("WidgetHub.openSession(context, WidgetHub.CODE_GLANCE_ROW + i, row.pillId)"))
        // The pending button opens Home and nothing else, through the closed list of screens.
        assertTrue(src.contains("WidgetHub.openScreen(context, WidgetHub.CODE_GLANCE_BUTTON, LaunchScreen.HOME)"))
        // The old summary push is gone: the hub is the one way in.
        assertFalse(src.contains("fun update(context: Context, glance: Glance)"))
        val layout = read("src/main/res/layout/widget_glance.xml")
        assertFalse(layout.contains("<Button"))
        assertFalse("no icon button in the activity card", Regex("ic_widget_(home|chat|settings|recent|session|pair)").containsMatchIn(layout))
        assertTrue("it shows the not-connected icon", layout.contains("@drawable/ic_widget_offline"))
    }

    @Test fun theRowsAreAtLeastFortyEightDpAndTheEmptyStateFillsTheCard() {
        val glance = read("src/main/res/layout/widget_glance.xml")
        // Five session rows, the same 48dp minimum every Widget row has.
        assertEquals(5, Regex("""android:layout_height="@dimen/widget_row_min"""").findAll(glance).count())
        for (id in listOf("glance_empty", "glance_empty_face", "glance_empty_title", "glance_empty_line", "glance_tint", "widget_root")) assertTrue(id, glance.contains("@+id/$id"))
        // One row per agent: the dot of its tone, its name, its state word and room for the engine's counter.
        for (i in 0 until 5) for (part in listOf("row", "dot", "name", "state", "progress")) assertTrue("glance_${part}$i", glance.contains("@+id/glance_${part}$i"))
        // The pending section holds three rows and its button.
        for (i in 0 until 3) for (part in listOf("row", "dot", "name", "word")) assertTrue("glance_pending_${part}$i", glance.contains("@+id/glance_pending_${part}$i"))
        for (id in listOf("glance_pending", "glance_review", "glance_today", "glance_badge")) assertTrue(id, glance.contains("@+id/$id"))
        val code = read(main + "app/GlanceWidget.kt")
        assertTrue(code.contains("plan.rows.isEmpty()"))
        assertTrue(code.contains("R.id.glance_empty"))
    }

    @Test fun theCardsUseTheSharedLook() {
        for (layout in listOf("widget_glance", "widget_big")) {
            val xml = read("src/main/res/layout/$layout.xml")
            assertTrue(layout, xml.contains("@drawable/widget_card"))
            assertTrue(layout, xml.contains("@drawable/widget_tint_muted"))
            // Colours and sizes come from the shared resources, never from a literal grey at 12sp.
            assertFalse(layout, xml.contains("#FFAEAEB2"))
        }
        assertTrue(read(main + "app/GlanceWidget.kt").contains("WidgetHub.paint("))
    }

    // ── The debug preview: it must exist in debug builds and nowhere else ──────────────────────────

    @Test fun thePreviewReceiverLivesInTheDebugSourceSetOnly() {
        assertTrue(File("src/debug/kotlin/com/kenai/android/app/WidgetPreviewReceiver.kt").exists())
        val debugManifest = read("src/debug/AndroidManifest.xml")
        assertTrue(debugManifest.contains(".app.WidgetPreviewReceiver"))
        assertTrue(debugManifest.contains("com.kenai.android.debug.WIDGET_STATE"))
        // Not in the main source set, not in the manifest every build gets.
        assertFalse(File(main + "app/WidgetPreviewReceiver.kt").exists())
        assertFalse(manifest.contains("WidgetPreviewReceiver"))
        assertFalse(manifest.contains("com.kenai.android.debug"))
        assertFalse(File("src/release").exists() && File("src/release").walkTopDown().any { it.readText().contains("WidgetPreviewReceiver") })
        // Nothing in the main code calls it, and nothing outside the debug receiver pins a preview.
        for (f in File(main).walkTopDown().filter { it.extension == "kt" }) {
            val text = f.readText()
            assertFalse("${f.name} refers to the preview receiver", text.contains("WidgetPreviewReceiver") && f.name != "WidgetHub.kt")
            if (f.name != "WidgetHub.kt") assertFalse("${f.name} pins a preview", text.contains("WidgetHub.preview("))
        }
        assertTrue(read("build.gradle.kts").contains("""sourceSets["debug"]"""))
    }

    @Test fun thePreviewReceiverDocumentsEveryCommand() {
        val src = read("src/debug/kotlin/com/kenai/android/app/WidgetPreviewReceiver.kt")
        for (state in listOf("disconnected", "empty", "working", "waiting", "done", "live")) {
            assertTrue(state, src.contains("--es state $state"))
        }
        assertTrue(src.contains("adb shell am broadcast -n com.kenai.android/.app.WidgetPreviewReceiver -a com.kenai.android.debug.WIDGET_STATE"))
        assertTrue(src.contains("DEBUG BUILDS ONLY"))
        assertTrue(src.contains("--ei usage 92"))
        // It only redraws Widgets with a made-up state.
        assertTrue(src.contains("WidgetSample.parse"))
        for (word in listOf("PendingLaunch", "approve", "AppModel", "SecureStore")) assertFalse(word, src.contains(word))
    }

    @Test fun aPreviewWaitsForNothingElseAndLiveGoesBack() {
        val hub = sources.getValue("app/WidgetHub.kt")
        assertTrue(hub.contains("fun preview(context: Context, content: WidgetContent?)"))
        assertTrue(hub.contains("pinned = content"))
        assertTrue(hub.contains("if (pinned != null && content != pinned) return"))
    }

    // ── Every Widget, at its smallest and at a large size ──────────────────────────────────────────

    private fun attr(xml: String, name: String) = Regex("""android:$name="([^"]*)"""").find(xml)?.groupValues?.get(1)
    private fun dp(v: String?) = v!!.removeSuffix("dp").toInt()

    @Test fun everyProviderDeclaresItsSizeAndIsListedWithAStringLabelAndDescription() {
        val strings = read("src/main/res/values/strings.xml")
        val expected = mapOf(
            "kenai_big_widget_info" to (4 to 4), "kenai_ring_widget_info" to (2 to 2), "kenai_widget_info" to (4 to 3),
        )
        assertEquals(widgets.map { it.second }.toSet(), expected.keys)
        for ((info, cells) in expected) {
            val xml = read("src/main/res/xml/$info.xml")
            assertEquals(info, cells.first, attr(xml, "targetCellWidth")!!.toInt())
            assertEquals(info, cells.second, attr(xml, "targetCellHeight")!!.toInt())
            // A cell is about 70dp less 30dp of margin: the minimum size is that of its cells.
            assertEquals(info, cells.first * 70 - 30, dp(attr(xml, "minWidth")))
            val high = dp(attr(xml, "minHeight"))
            // «Sesiones y actividad» is taller than its three cells so that its rows fit; the rest are exactly their cells.
            if (info == "kenai_widget_info") assertTrue("$info: ${high}dp", high >= cells.second * 70 - 30)
            else assertEquals(info, cells.second * 70 - 30, high)
            val desc = attr(xml, "description")!!.removePrefix("@string/")
            assertTrue("$info: $desc is not a string", strings.contains("""name="$desc""""))
            assertTrue(xml.contains("""android:initialLayout="@layout/widget_"""))
            // Never smaller than it can be drawn: a resize may not go below the minimum.
            attr(xml, "minResizeWidth")?.let { assertTrue(info, dp(it) <= dp(attr(xml, "minWidth"))) }
        }
        for ((cls, _) in widgets) {
            val label = Regex("""android:name="\.app\.$cls"[^>]*android:label="@string/(\w+)"""").find(manifest)!!.groupValues[1]
            assertTrue("$cls label $label", strings.contains("""name="$label""""))
        }
    }

    // ── «Aprobaciones pendientes» (kenai-0.1 S9, screen 5) ───────────────────────────────────────

    // ── The pending section of «Sesiones y actividad» (the merged «Aprobaciones pendientes») ──────

    @Test fun thePendingRowsOfTheSurvivingCardAreThePhonesOwn() {
        val src = read(main + "app/GlanceWidget.kt")
        // The rows are the phone's: one per request or question, in its agent's own colour, with the short word.
        assertTrue(src.contains("plan.pending"))
        assertTrue(src.contains("""setColorFilter", row.argb"""))
        assertTrue(src.contains("row.name") && src.contains("row.word"))
        // The count is the phone's too (alertCount), not the questions inferred from the agents' states.
        assertTrue(read(main + "core/ActivityPlan.kt").contains("content.alertCount"))
    }

    @Test fun thePendingButtonOpensHomeAndSaysWhatWaits() {
        val src = read(main + "app/GlanceWidget.kt")
        // A tap anywhere opens the app; «Revisar el pedido» («Responder la pregunta» when only questions wait) opens Home, whose hero is the
        // first request.
        assertTrue(src.contains("v.setOnClickPendingIntent(R.id.widget_root, WidgetHub.openApp(context, WidgetHub.CODE_GLANCE))"))
        assertTrue(src.contains("v.setOnClickPendingIntent(R.id.glance_review, WidgetHub.openScreen(context, WidgetHub.CODE_GLANCE_BUTTON, LaunchScreen.HOME))"))
        assertTrue(src.contains("setContentDescription(R.id.glance_review"))
        assertTrue(src.contains("v.setTextViewText(R.id.glance_review, button)"))
        // The button says what waits, in the phone's language, from the one rule: the request first, a question when only questions wait.
        val data = read(main + "core/WidgetData.kt")
        assertTrue(data.contains("fun pendingButton(w: Words)"))
        assertTrue(data.contains("w.replyToTheQuestion else w.reviewTheRequest"))
    }

    @Test fun theAlertToneAndItsCountSurviveTheMergeIntoOneCard() {
        // Merging two Widgets into one card means one tone for the whole card (the look of the content, which is ATTENTION while anything
        // waits). What must not degrade: the count and the rows are the phone's own, each row keeps its agent's colour, and a calm card
        // when nothing waits.
        val plan = read(main + "core/ActivityPlan.kt")
        assertTrue("the card's paint is the content's look", plan.contains("tone = content.look"))
        assertTrue("the badge is what the phone holds", plan.contains("badge = content.alertCount.takeIf { waiting }"))
        assertTrue("nothing waits: no pending rows at all", plan.contains("pending = if (waiting) content.alertRows.take(pendingRows(limit)) else emptyList()"))
        val src = read(main + "app/GlanceWidget.kt")
        assertTrue(src.contains("WidgetHub.paint(v, R.id.widget_root, R.id.glance_tint, plan.tone)"))
        // The old alert's own tone and mood are gone with it: nothing reads them any more.
        val data = read(main + "core/WidgetData.kt")
        for (dead in listOf("c.alertLook", "c.alertMood")) assertFalse(dead, src.contains(dead))
        assertTrue("the alert's words are still the ones used", data.contains("val alertRows: List<AlertRow>"))
    }

    @Test fun theBigOneKeepsItsBubble() {
        val big = read("src/main/res/xml/kenai_big_widget_info.xml")
        assertTrue(dp(attr(big, "minResizeHeight")) >= 180)
    }

    @Test fun everyWidgetIsOnTheSharedCardAndOnlyUsesWhatRemoteViewsAllow() {
        val allowed = setOf("FrameLayout", "LinearLayout", "RelativeLayout", "GridLayout", "TextView", "ImageView", "ProgressBar", "Button")
        for (layout in File("src/main/res/layout").listFiles()!!.filter { it.name.startsWith("widget_") }) {
            val xml = layout.readText()
            assertTrue(layout.name, xml.contains("@drawable/widget_card"))
            // A real layout starts muted and is repainted by WidgetHub; a preview is already in the tone of its sample.
            if (layout.name.startsWith("widget_preview_")) assertTrue(layout.name, xml.contains("@drawable/widget_tint_"))
            else assertTrue(layout.name, xml.contains("@drawable/widget_tint_muted"))
            for (tag in Regex("""<(\w+)[\s>]""").findAll(xml).map { it.groupValues[1] }) assertTrue("${layout.name}: <$tag> in a RemoteViews layout", tag in allowed)
            // Colours come from the shared resources (so the light variant follows the system), not from a literal.
            assertFalse(layout.name, Regex("""android:textColor="#(?!FF1C1C1E)""").containsMatchIn(xml))
        }
    }

    @Test fun theNamesOfTheWidgetsAreWidgetsEverywhere() {
        val strings = File("../i18n/app-strings.json").readText()
        val texts = listOf(strings, File("../README.md").readText()).joinToString("\n")
        assertFalse(texts.contains("Wedge", ignoreCase = true))
        // The picker names of the Widgets that stay (KN-26): «Sesiones y actividad», Kenai Big and the plan-usage ring (Kenai's README does not
        // list them yet).
        for (w in listOf("Sessions & activity", "Big status", "Plan usage")) assertTrue(w, strings.contains(w))
    }
}
