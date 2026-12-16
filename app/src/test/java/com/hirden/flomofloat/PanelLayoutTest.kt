package com.hirden.flomofloat

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast
import javax.crypto.KeyGenerator
import com.petterp.floatingx.core.FxControl

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class PanelLayoutTest {
    private lateinit var activity: Activity
    private lateinit var store: LocalStore
    @Before fun setup() {
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.getSharedPreferences("rumo_private", Context.MODE_PRIVATE).edit().clear().commit()
        activity.getSharedPreferences("rumo_updates", Context.MODE_PRIVATE).edit().putBoolean("auto", false).commit()
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        store = LocalStore(activity) { key }
    }
    private fun call(service: CaptureService, method: String) {
        if (method == "collapse") {
            CaptureService::class.java.getDeclaredMethod(method, Boolean::class.javaPrimitiveType).apply { isAccessible = true }.invoke(service, true)
        } else CaptureService::class.java.getDeclaredMethod(method).apply { isAccessible = true }.invoke(service)
    }
    private fun field(service: CaptureService, name: String): Any? = CaptureService::class.java.getDeclaredField(name).apply { isAccessible = true }.get(service)
    private fun panel(service: CaptureService) = (field(service, "editor") as FxControl).contentView!!
    private fun geometry(service: CaptureService) = field(service, "panelLayout") as PanelWindowController
    private fun touch(handle: View, action: Int, x: Float, y: Float) {
        MotionEvent.obtain(0, 20, action, x, y, 0).let { handle.dispatchTouchEvent(it); it.recycle() }
    }
    @Test fun openFlomoLaunchesTheInstalledAppWithoutSendingOrClearingTheDraft() {
        val flomo = ComponentName("com.flomo.app", "com.flomo.app.Launcher")
        shadowOf(activity.packageManager).apply {
            addActivityIfNotPresent(flomo)
            addIntentFilterForActivity(flomo, IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            })
        }
        val controller = Robolectric.buildService(CaptureService::class.java).create()
        val service = controller.get()
        try {
            call(service, "expand")
            val note = panel(service)
            note.findViewById<EditText>(R.id.note_input).setText("待续")
            note.findViewById<EditText>(R.id.note_tags).setText("#随想")
            note.findViewById<Button>(R.id.open_flomo).performClick()
            val launched = shadowOf(activity.application).nextStartedActivity
            assertEquals(flomo, launched.component)
            assertEquals(Intent.ACTION_MAIN, launched.action)
            assertTrue(launched.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
            assertNull(launched.data)
            assertNull(launched.extras)
            assertNull(field(service, "editor"))
            assertEquals(Draft("待续", "#随想"), store.draft())
            call(service, "expand")
            assertEquals("待续", panel(service).findViewById<EditText>(R.id.note_input).text.toString())
        } finally { controller.destroy() }
    }
    @Test fun missingFlomoKeepsTheEditorOpenAndSettingsHasNoLaunchButton() {
        val controller = Robolectric.buildService(CaptureService::class.java).create()
        val service = controller.get()
        try {
            call(service, "expand")
            val note = panel(service)
            note.findViewById<EditText>(R.id.note_input).setText("继续写")
            note.findViewById<Button>(R.id.open_flomo).performClick()
            assertSame(note, panel(service))
            assertEquals("继续写", store.draft().text)
            assertEquals("未找到 flomo，请先安装或启用", ShadowToast.getTextOfLatestToast())
            assertNull(shadowOf(activity.application).nextStartedActivity)
            call(service, "showSettings")
            assertNull(panel(service).findViewById<View>(R.id.open_flomo))
            assertNotNull(panel(service).findViewById<View>(R.id.reset_panel_layout))
        } finally { controller.destroy() }
    }
    @Test fun sizesAndPositionsPersistSeparatelyForPagesAndOrientations() {
        val portrait = PanelLayout(310f, 290f, 20f, 40f)
        val landscape = PanelLayout(420f, 200f, 100f, 10f)
        store.savePanelLayout(false, false, portrait)
        store.savePanelLayout(false, true, landscape)
        store.savePanelLayout(true, false, portrait.copy(height = 460f))
        val reopened = LocalStore(activity)
        assertEquals(portrait, reopened.panelLayout(false, false))
        assertEquals(landscape, reopened.panelLayout(false, true))
        assertEquals(460f, reopened.panelLayout(true, false)!!.height, 0f)
        assertNull(reopened.panelLayout(true, true))
    }
    @Test fun resetClearsAllLayoutsAndPreservesApiDraftTagsAndAppearance() {
        val endpoint = "https://flomoapp.com/iwh/fixture/secret"
        store.saveApi(endpoint); store.saveDraft(Draft("保留草稿", "#临时"))
        store.saveTags(listOf("生活", "研究", "阅读"), "#默认")
        store.saveAppearance(FloatingAppearance(OverlayMode.BALL, 60))
        for (settings in listOf(false, true)) for (landscape in listOf(false, true)) {
            store.savePanelLayout(settings, landscape, PanelLayout(320f, 260f, 10f, 20f))
        }
        val settings = SettingsContent(activity, store) {}
        findButton(settings, "重置窗口布局")!!.performClick()
        for (page in listOf(false, true)) for (landscape in listOf(false, true)) assertNull(store.panelLayout(page, landscape))
        assertEquals(endpoint, store.api()); assertEquals(Draft("保留草稿", "#临时"), store.draft())
        assertEquals(listOf("生活", "研究", "阅读"), store.presets())
        assertEquals("#默认", store.defaultTags())
        assertEquals(FloatingAppearance(OverlayMode.BALL, 60), store.appearance())
    }
    @Test fun realResizeHandlePersistsAndReopeningRestoresWithoutLosingDraft() {
        store.saveDraft(Draft("缩放时继续写", "#临时"))
        store.savePanelLayout(false, false, PanelLayout(380f, 360f, 0f, 20f))
        val serviceController = Robolectric.buildService(CaptureService::class.java).create()
        val service = serviceController.get()
        try {
            call(service, "expand")
            val before = geometry(service).frame
            val handle = panel(service).findViewById<View>(R.id.resize_handle)
            val d = activity.resources.displayMetrics.density
            touch(handle, MotionEvent.ACTION_DOWN, 200f, 200f)
            touch(handle, MotionEvent.ACTION_MOVE, 200f - 40 * d, 200f - 50 * d)
            touch(handle, MotionEvent.ACTION_UP, 200f - 40 * d, 200f - 50 * d)
            val after = geometry(service).frame
            assertTrue(after.width < before.width); assertTrue(after.height < before.height)
            assertNotNull(store.panelLayout(false, false))
            call(service, "collapse"); call(service, "expand")
            assertEquals(after, geometry(service).frame)
            assertEquals("缩放时继续写", panel(service).findViewById<EditText>(R.id.note_input).text.toString())
            panel(service).findViewById<Button>(R.id.reset_panel_layout).performClick()
            assertNull(store.panelLayout(false, false))
            assertNotEquals(after, geometry(service).frame)
            assertEquals("缩放时继续写", store.draft().text)
        } finally { serviceController.destroy() }
    }
    @Test fun keyboardAvoidanceAndMovingDoNotOverwriteRememberedHeight() {
        store.savePanelLayout(false, false, PanelLayout(320f, 480f, 0f, 150f))
        val shell = SwipeLayout(activity) {}.apply { layoutParams = ViewGroup.LayoutParams(600, 900) }
        val controller = PanelWindowController(activity, store, shell, false)
        val original = store.panelLayout(false, false)!!
        controller.updateViewport(PanelViewport(10, 30, 810, 600, keyboard = true))
        assertTrue(controller.frame.y + controller.frame.height <= 600)
        assertEquals(original, store.panelLayout(false, false))
        controller.begin(resize = false); controller.change(20f, 10f); controller.finish(false)
        assertEquals(original.height, store.panelLayout(false, false)!!.height, 0f)
        controller.updateViewport(PanelViewport(10, 30, 810, 1800))
        assertEquals((480 * activity.resources.displayMetrics.density).toInt(), controller.frame.height)
    }
    @Test fun cancelledResizeAndOutOfBoundsDragDoNotLoseReachableLayout() {
        store.savePanelLayout(false, false, PanelLayout(320f, 300f, 10f, 20f))
        val shell = SwipeLayout(activity) {}.apply { layoutParams = ViewGroup.LayoutParams(600, 900) }
        val controller = PanelWindowController(activity, store, shell, false)
        val original = store.panelLayout(false, false)
        val before = controller.frame
        controller.begin(true); controller.change(-9000f, -9000f); controller.finish(true)
        assertEquals(before, controller.frame); assertEquals(original, store.panelLayout(false, false))
        controller.begin(false); controller.change(9000f, 9000f); controller.finish(false)
        val saved = store.panelLayout(false, false)!!
        assertTrue(saved.isValid())
        controller.updateViewport(PanelViewport(10, 30, 600, 800))
        assertTrue(controller.frame.x + controller.frame.width <= 600)
        assertTrue(controller.frame.y + controller.frame.height <= 800)
    }
    @Test fun leftwardResizeDoesNotTriggerCollapseSwipe() {
        var collapsed = 0; var changes = 0
        val shell = SwipeLayout(activity) { collapsed++ }
        val handle = PanelHandleView(activity, true, {}, { _, _ -> changes++ }, {})
        shell.addView(handle, ViewGroup.LayoutParams(400, 100))
        activity.setContentView(shell)
        shell.measure(View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY))
        shell.layout(0, 0, 600, 400)
        touch(shell, MotionEvent.ACTION_DOWN, 300f, 50f)
        touch(shell, MotionEvent.ACTION_MOVE, 100f, 50f)
        touch(shell, MotionEvent.ACTION_UP, 100f, 50f)
        assertTrue(changes > 0); assertEquals(0, collapsed)
    }
    @Test fun compactWindowKeepsFooterVisibleAndScrollableFieldsReachable() {
        val serviceController = Robolectric.buildService(CaptureService::class.java).create()
        val service = serviceController.get()
        try {
            call(service, "expand")
            val view = panel(service) as ViewGroup
            val width = Ui.dp(activity, 280); val height = Ui.dp(activity, 180)
            view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
            view.layout(0, 0, width, height)
            val footer = view.getChildAt(view.childCount - 1) as ViewGroup
            assertTrue(footer.top >= 0 && footer.bottom <= height)
            val send = findButton(view, "存入 flomo")!!
            assertTrue(send.width >= Ui.dp(activity, 75))
            assertTrue(send.right <= footer.width)
            val scroll = (0 until view.childCount).map { view.getChildAt(it) }.filterIsInstance<android.widget.ScrollView>().single()
            assertTrue(scroll.height > 0)
            assertTrue(scroll.getChildAt(0).height > scroll.height)
        } finally { serviceController.destroy() }
    }
    @Test fun enlargingPanelGivesTheExtraHeightToTheEditableBody() {
        val controller = Robolectric.buildService(CaptureService::class.java).create()
        val service = controller.get()
        try {
            call(service, "expand")
            val view = panel(service) as ViewGroup
            val input = view.findViewById<EditText>(R.id.note_input)
            input.setText("窗口放大后可继续在下方输入")
            val start = input.selectionStart
            fun layout(height: Int) {
                view.measure(View.MeasureSpec.makeMeasureSpec(Ui.dp(activity, 360), View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(Ui.dp(activity, height), View.MeasureSpec.EXACTLY))
                view.layout(0, 0, view.measuredWidth, view.measuredHeight)
            }
            layout(400)
            val originalInputHeight = input.height
            val tagsHeight = view.findViewById<EditText>(R.id.note_tags).height
            val footerHeight = view.getChildAt(view.childCount - 1).height
            layout(620)
            assertEquals(Ui.dp(activity, 220), input.height - originalInputHeight)
            assertEquals(tagsHeight, view.findViewById<EditText>(R.id.note_tags).height)
            assertEquals(footerHeight, view.getChildAt(view.childCount - 1).height)
            assertEquals("窗口放大后可继续在下方输入", input.text.toString())
            assertEquals(start, input.selectionStart)
            assertTrue(input.hasFocus())
            layout(400)
            assertEquals(originalInputHeight, input.height)
        } finally { controller.destroy() }
    }
    private fun findButton(view: View, label: String): Button? {
        if (view is Button && view.text.toString() == label) return view
        if (view is ViewGroup) for (i in 0 until view.childCount) findButton(view.getChildAt(i), label)?.let { return it }
        return null
    }
}
