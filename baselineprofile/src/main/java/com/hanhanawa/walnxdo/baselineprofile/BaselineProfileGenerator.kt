package com.hanhanawa.walnxdo.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Condition
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import androidx.test.uiautomator.waitForStableInActiveWindow
import kotlin.math.abs
import org.junit.Rule
import org.junit.Test

private const val UI_TIMEOUT_MS = 15_000L

class BaselineProfileGenerator {
    @get:Rule
    val profile = BaselineProfileRule()

    private val targetPackage = checkNotNull(
        InstrumentationRegistry.getArguments().getString("androidx.benchmark.targetPackageName"),
    )
    private val resources = InstrumentationRegistry.getInstrumentation().context.packageManager
        .getResourcesForApplication(targetPackage)
    private val home = By.text(label("tab_home"))

    @Test
    fun startup() = profile.collect(packageName = targetPackage, includeInStartupProfile = true) {
        launchFeed()
    }

    @Test
    fun navigateFromFeed() = profile.collect(packageName = targetPackage, includeInStartupProfile = false) {
        launchFeed()
        if (device.hasObject(By.text(label("home_empty_feed")))) {
            val middle = device.displayHeight / 2
            check(device.swipe(device.displayWidth * 4 / 5, middle, device.displayWidth / 5, middle, 30))
            device.awaitPage(By.text(label("tab_profile")))
            device.clickListAction(By.text(label("home_menu_settings")))
            val general = By.text(label("settings_basic"))
            device.awaitPage(general)
            device.clickListAction(general)
            device.awaitPage(By.text(label("app_language")))
            device.pressBack()
            device.awaitPage(general)
            device.pressBack()
            device.awaitPage(By.text(label("home_menu_settings")))
            return@collect
        }

        device.scrollPage()
        device.scrollPage(startY = device.displayHeight / 5)
        device.awaitPage(home)

        // Only topic rows support both click and long-click.
        val rows = device.findObjects(By.pkg(targetPackage).clickable(true).longClickable(true))
        val middle = device.displayHeight / 2
        rows.minBy { abs(it.visibleCenter.y - middle) }.click()

        val detail = By.text(label("topic_detail_title"))
        device.awaitPage(detail)
        repeat(2) { device.scrollPage() }
        check(device.wait(Until.gone(detail), UI_TIMEOUT_MS) == true) { "The topic did not scroll past its header" }
        device.pressBack()
        device.awaitPage(home)
    }

    private fun MacrobenchmarkScope.launchFeed() {
        pressHome()
        startActivityAndWait()
        val next = By.desc(label("onboarding_next"))
        val ready = Condition<UiDevice, Boolean> { it.hasObject(home) || it.hasObject(next) }
        check(device.wait(ready, UI_TIMEOUT_MS) == true) { "Neither onboarding nor the home feed appeared" }
        device.findObject(next)?.let { welcome ->
            welcome.click()
            device.awaitPage(By.text(label("onboarding_screen_shape_title")))
            device.clickListAction(By.desc(label("confirm")))
            device.awaitPage(By.text(label("login_choose_method")))
            device.clickListAction(By.text(label("login_skip")))
        }
        device.awaitPage(home)
    }

    private fun label(name: String) = resources.getString(resources.getIdentifier(name, "string", targetPackage))

    private fun UiDevice.awaitPage(title: BySelector) {
        check(wait(Until.hasObject(title), UI_TIMEOUT_MS) == true) { "Page did not appear: $title" }
        waitForStableInActiveWindow(requireStableScreenshot = false)
    }

    private fun UiDevice.clickListAction(action: BySelector) {
        repeat(5) {
            val item = findObject(action)
            if (item != null && item.visibleBounds.height() > displayHeight / 20) {
                item.click()
                return
            }
            scrollPage()
        }
        error("Missing list action: $action")
    }

    private fun UiDevice.scrollPage(startY: Int = displayHeight * 3 / 4) {
        val x = displayWidth / 2
        check(swipe(x, startY, x, displayHeight - startY, 35)) { "Unable to scroll the page" }
        waitForStableInActiveWindow(requireStableScreenshot = false)
    }
}
