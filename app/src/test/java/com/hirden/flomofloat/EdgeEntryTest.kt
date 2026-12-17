package com.hirden.flomofloat

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.TextView
import com.petterp.floatingx.core.FxControl
import com.petterp.floatingx.core.gesture.FxDrag
import com.petterp.floatingx.system.container.FxWindowContainer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowToast
import org.robolectric.shadows.ShadowWindowManagerImpl
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EdgeEntryTest {
    private lateinit var controller: ServiceController<CaptureService>
    private lateinit var service: CaptureService
    private val context get() = RuntimeEnvironment.getApplication()
    private val store get() = LocalStore(context)
    @Before fun setup() {
        context.getSharedPreferences("rumo_private", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("rumo_updates", Context.MODE_PRIVATE).edit().putBoolean("auto", false).commit()
        controller = Robolectric.buildService(CaptureService::class.java).create()
        service = controller.get()
        CaptureService::class.java.getDeclaredMethod("installBubble", Boolean::class.javaPrimitiveType)
            .apply { isAccessible = true }.invoke(service, true)
        idle()
    }
    @After fun cleanup() { controller.destroy() }
    private fun idle() { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(250)) }
    private fun control(name: String): FxControl? = CaptureService::class.java.getDeclaredField(name)
        .apply { isAccessible = true }.get(service) as FxControl?
    private fun call(name: String) { CaptureService::class.java.getDeclaredMethod(name).apply { isAccessible = true }.invoke(service); idle() }
    private fun root(control: FxControl) = control.contentView!!.parent as FxWindowContainer
    private fun tapEntry(name: String = "bubble") {
        val entry = control(name)!!
        val root = root(entry)
        val now = SystemClock.uptimeMillis()
        val x = entry.contentView!!.width / 2f; val y = entry.contentView!!.height / 2f
        for ((action, time) in listOf(MotionEvent.ACTION_DOWN to now, MotionEvent.ACTION_UP to now + 40)) {
            MotionEvent.obtain(now, time, action, x, y, 0).let { root.dispatchTouchEvent(it); it.recycle() }
        }
        idle()
    }
    @Test fun openFlomoLaunchesTheInstalledAppWithoutSendingOrClearingTheDraft() {
        val flomo = ComponentName("com.flomo.app", "com.flomo.app.Launcher")
        shadowOf(context.packageManager).apply {
            addActivityIfNotPresent(flomo)
            addIntentFilterForActivity(flomo, IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            })
        }
        tapEntry()
        val note = root(control("editor")!!)
        assertNull(note.findViewById<View>(R.id.open_flomo))
        note.findViewById<EditText>(R.id.note_input).setText("待续")
        note.findViewById<EditText>(R.id.note_tags).setText("#随想")
        tapEntry("flomoShortcut")
        val launched = shadowOf(context).nextStartedActivity
        assertEquals(flomo, launched.component)
        assertEquals(Intent.ACTION_MAIN, launched.action)
        assertTrue(launched.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        assertNull(launched.data)
        assertNull(launched.extras)
        assertNull(shadowOf(context).nextStartedActivity)
        assertNull(control("editor"))
        assertNull(control("flomoShortcut"))
        assertEquals(Draft("待续", "#随想"), store.draft())
        tapEntry()
        assertEquals("待续", root(control("editor")!!).findViewById<EditText>(R.id.note_input).text.toString())
    }
    @Test fun missingFlomoKeepsTheEditorOpenAndSettingsHasNoLaunchButton() {
        tapEntry()
        val note = root(control("editor")!!)
        note.findViewById<EditText>(R.id.note_input).setText("继续写")
        val shortcut = root(control("flomoShortcut")!!)
        tapEntry("flomoShortcut")
        assertSame(note, root(control("editor")!!))
        assertSame(shortcut, root(control("flomoShortcut")!!))
        assertEquals("继续写", store.draft().text)
        assertEquals("未找到 flomo，请先安装或启用", ShadowToast.getTextOfLatestToast())
        assertNull(shadowOf(context).nextStartedActivity)
        call("showSettings")
        assertNull(control("flomoShortcut"))
        assertFalse(shortcut.isAttachedToWindow)
        val settings = root(control("editor")!!)
        assertNull(settings.findViewById<View>(R.id.open_flomo))
        assertNotNull(settings.findViewById<View>(R.id.reset_panel_layout))
    }
    @Test fun shortcutIsImmediatelyAboveTheStationaryCloseTargetForEveryStyleAndEdge() {
        val screen = context.resources.displayMetrics
        for (mode in OverlayMode.entries) {
            store.saveAppearance(FloatingAppearance(mode, 40)); idle()
            for (left in listOf(true, false)) {
                val entry = control("bubble")!!
                assertNull(control("flomoShortcut"))
                entry.moveTo(if (left) 0f else screen.widthPixels - entry.contentView!!.width.toFloat(),
                    if (left) 0f else screen.heightPixels.toFloat(), false)
                idle()
                val original = entry.position
                tapEntry()
                val close = control("bubble")!!
                val shortcut = control("flomoShortcut")!!
                val button = shortcut.contentView!!
                assertTrue(close.isShowing && shortcut.isShowing)
                assertEquals(R.id.open_flomo, button.id)
                assertEquals("打开 flomo", button.contentDescription.toString())
                assertEquals(.6f, button.alpha, .001f)
                assertEquals(Ui.dp(context, 48), button.height)
                assertEquals(close.contentView!!.width, button.width)
                assertEquals(original.x, close.position.x, 1f)
                assertEquals(original.y, close.position.y, 1f)
                assertEquals(close.position.x, shortcut.position.x, 1f)
                assertEquals(close.position.y, shortcut.position.y + button.height, 1f)
                assertTrue(shortcut.position.y >= 0f)
                assertTrue(shortcut.position.x >= 0f && shortcut.position.x + button.width <= screen.widthPixels)
                assertEquals(FxDrag.DISABLED, shortcut.config.gesture.drag)
                val params = root(shortcut).windowParams
                assertTrue(params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE != 0)
                assertEquals(0, params.flags and WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM)
                assertEquals(WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED,
                    params.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_STATE)
                if (mode == OverlayMode.BALL) assertEquals("×", (close.contentView as TextView).text.toString())
                tapEntry()
                assertNull(control("editor"))
                assertNull(control("flomoShortcut"))
                assertFalse(button.isAttachedToWindow)
                assertNull(shadowOf(context).nextStartedActivity)
                val collapsed = control("bubble")!!
                assertEquals(FxDrag.IMMEDIATE, collapsed.config.gesture.drag)
                if (mode == OverlayMode.BALL) assertEquals("墨", (collapsed.contentView as TextView).text.toString())
            }
        }
    }
    @Test fun touchingHandleAndXKeepsPositionAndDraftAcrossRepeatedOpenings() {
        for (left in listOf(true, false)) {
            val before = control("bubble")!!
            before.moveTo(if (left) 0f else context.resources.displayMetrics.widthPixels - Ui.dp(context, 40).toFloat(), Ui.dp(context, 250).toFloat(), false)
            idle()
            val position = before.position
            repeat(2) {
                tapEntry()
                val close = control("bubble")!!
                assertTrue(close.isShowing)
                assertTrue((close.contentView as EdgeTabView).expanded)
                val windows = Shadow.extract<ShadowWindowManagerImpl>(context.getSystemService(WindowManager::class.java)).views
                val panelIndex = windows.indexOf(root(control("editor")!!))
                assertTrue(panelIndex >= 0)
                assertTrue(windows.indexOf(root(close)) > panelIndex)
                assertTrue(windows.indexOf(root(control("flomoShortcut")!!)) > panelIndex)
                assertEquals(position.x, close.position.x, 1f); assertEquals(position.y, close.position.y, 1f)
                assertEquals(FxDrag.DISABLED, close.config.gesture.drag)
                val flags = root(close).windowParams.flags
                assertTrue(flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE != 0)
                assertEquals(0, flags and WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM)
                control("editor")!!.contentView!!.findViewById<EditText>(R.id.note_input).setText("原位收起保留草稿")
                tapEntry()
                assertNull(control("editor"))
                assertFalse((control("bubble")!!.contentView as EdgeTabView).expanded)
                assertEquals(FxDrag.IMMEDIATE, control("bubble")!!.config.gesture.drag)
                assertEquals("原位收起保留草稿", store.draft().text)
            }
        }
    }
    @Test fun closeEntryStaysAvailableInSettingsAndSwitchingModes() {
        tapEntry(); call("showSettings")
        assertTrue((control("bubble")!!.contentView as EdgeTabView).expanded)
        tapEntry(); assertNull(control("editor"))
        tapEntry()
        store.saveAppearance(FloatingAppearance(OverlayMode.BALL, 40)); idle()
        assertTrue(control("bubble")!!.isShowing)
        assertEquals("×", (control("bubble")!!.contentView as TextView).text.toString())
        assertTrue(control("flomoShortcut")!!.isShowing)
        store.saveAppearance(FloatingAppearance(OverlayMode.BALL, 65)); idle()
        assertEquals(.35f, control("flomoShortcut")!!.contentView!!.alpha, .001f)
        store.saveAppearance(FloatingAppearance(OverlayMode.EDGE, 40)); idle()
        assertTrue(control("bubble")!!.isShowing)
        assertTrue((control("bubble")!!.contentView as EdgeTabView).expanded)
        tapEntry(); assertNull(control("editor"))
    }
    @Test fun accessibilityClickAlsoTogglesTheCloseEntry() {
        control("bubble")!!.contentView!!.performClick(); idle()
        assertNotNull(control("editor"))
        assertTrue(control("bubble")!!.contentView!!.contentDescription.contains("收起"))
        control("bubble")!!.contentView!!.performClick(); idle()
        assertNull(control("editor"))
    }
    @Test fun touchingEitherFloatingActionDoesNotReleaseInputBeforeTheClick() {
        for (mode in OverlayMode.entries) {
            store.saveAppearance(FloatingAppearance(mode)); idle(); tapEntry()
            val panel = root(control("editor")!!)
            val field = panel.findViewById<EditText>(R.id.note_input)
            field.setText("键盘不闪，草稿保留")
            val panelLocation = IntArray(2); panel.getLocationOnScreen(panelLocation)
            for (name in listOf("flomoShortcut", "bubble")) {
                val entry = root(control(name)!!)
                val location = IntArray(2); entry.getLocationOnScreen(location)
                val x = location[0] + entry.width / 2f; val y = location[1] + entry.height / 2f
                MotionEvent.obtain(0, 20, MotionEvent.ACTION_OUTSIDE, x, y, 0).let {
                    it.offsetLocation(-panelLocation[0].toFloat(), -panelLocation[1].toFloat())
                    panel.dispatchTouchEvent(it); it.recycle()
                }
                assertEquals(0, panel.windowParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
                assertTrue(field.hasFocus())
            }
            assertEquals(WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED,
                panel.windowParams.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_STATE)
            tapEntry()
            assertNull(control("editor")); assertEquals("键盘不闪，草稿保留", store.draft().text)
        }
    }
    @Test fun nativeDrawingShowsAnArcThenACrossWithoutChangingBounds() {
        val view = EdgeTabView(context)
        val width = view.layoutParams.width; val height = view.layoutParams.height
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, width, height)
        fun draw(): Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        fun rowCenter(bitmap: Bitmap, y: Int): Float {
            val xs = (0 until width).filter { bitmap.getPixel(it, y) ushr 24 > 128 }
            assertTrue(xs.isNotEmpty()); return xs.average().toFloat()
        }
        val arc = draw()
        assertTrue(rowCenter(arc, height / 2) > rowCenter(arc, Ui.dp(context, 11)) + Ui.dp(context, 3))
        view.expanded = true
        val cross = draw()
        assertEquals(width, view.layoutParams.width); assertEquals(height, view.layoutParams.height)
        val palette = AppTheme.palette(context)
        assertEquals(palette[Ui.onPrimary], cross.getPixel(width / 2, height / 2))
        assertEquals(palette[Ui.primary], cross.getPixel(width / 2 + Ui.dp(context, 10), height / 2))
    }
    @Test fun legacyVerticalPillTouchesTheLeftAndRightScreenEdges() {
        store.saveAppearance(FloatingAppearance(OverlayMode.VERTICAL)); idle()
        val entry = control("bubble")!!
        val view = entry.contentView!!
        for (left in listOf(true, false)) {
            entry.moveTo(if (left) 0f else context.resources.displayMetrics.widthPixels - view.width.toFloat(),
                Ui.dp(context, 250).toFloat(), false)
            idle()
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val pixels = (0 until bitmap.width).filter { bitmap.getPixel(it, bitmap.height / 2) ushr 24 > 128 }
            assertEquals(Ui.dp(context, 6), pixels.size)
            if (left) assertEquals(0, pixels.first()) else assertEquals(bitmap.width - 1, pixels.last())
            assertEquals(0, bitmap.getPixel(bitmap.width / 2, bitmap.height / 2) ushr 24)
        }
    }
    @Test fun collapsingRetainsTheServedEditorUntilItsWindowActuallyDetaches() {
        tapEntry()
        val panel = root(control("editor")!!)
        val field = panel.findViewById<EditText>(R.id.note_input)
        field.setText("关闭时保留输入连接")
        assertTrue(field.isAttachedToWindow)
        control("bubble")!!.contentView!!.performClick()
        assertNull(control("editor"))
        assertTrue("Keep the editor attached during deferred window removal", field.isAttachedToWindow)
        assertTrue(panel.childCount > 0)
        idle()
        assertFalse(field.isAttachedToWindow)
        assertEquals(0, panel.childCount)
        assertEquals("关闭时保留输入连接", store.draft().text)
    }
}
