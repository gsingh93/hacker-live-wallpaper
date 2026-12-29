// SPDX-License-Identifier: GPL-3.0-only

package app.hackerlivewallpaper;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.action.ViewActions.swipeUp;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isEnabled;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import static app.hackerlivewallpaper.settings.WallpaperSettings.CHARACTERS;
import static app.hackerlivewallpaper.settings.WallpaperSettings.FOREGROUND;

import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.Color;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.gulshansingh.hackerlivewallpaper.SettingsActivity;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class SettingsSmokeTest {
    @Test
    public void characterDialogSurvivesActivityRecreation() {
        try (ActivityScenario<SettingsActivity> scenario =
                ActivityScenario.launch(SettingsActivity.class)) {
            onView(withId(R.id.toolbar)).check(matches(isDisplayed()));
            openPreference(scenario, CHARACTERS);
            assertCharacterDialogVisible();
            scenario.recreate();
            assertCharacterDialogVisible();
        }
    }

    @Test
    public void wheelAndBrightnessCanBeAdjustedIndependently() {
        try (ActivityScenario<SettingsActivity> scenario =
                ActivityScenario.launch(SettingsActivity.class)) {
            openPreference(scenario, FOREGROUND);
            onView(withId(R.id.brightness)).inRoot(isDialog()).perform(scrollTo(), click());
            onView(withId(R.id.wheel)).inRoot(isDialog()).perform(scrollTo(), click(), swipeUp());
            onView(withId(R.id.color_hex))
                    .inRoot(isDialog())
                    .check(
                            (view, missing) -> {
                                if (missing != null) throw missing;
                                float[] hsv = new float[3];
                                Color.colorToHSV(
                                        Color.parseColor(((TextView) view).getText().toString()),
                                        hsv);
                                assertTrue(hsv[1] > .4f);
                                assertEquals(.5f, hsv[2], .05f);
                            });
            onView(withId(android.R.id.button2)).inRoot(isDialog()).perform(click());
        }
    }

    @Test
    public void hexEntryValidatesAndKeepsItsDraftOnRotation() {
        try (ActivityScenario<SettingsActivity> scenario =
                ActivityScenario.launch(SettingsActivity.class)) {
            openPreference(scenario, FOREGROUND);
            onView(withId(R.id.color_hex))
                    .inRoot(isDialog())
                    .perform(replaceText("#123"), closeSoftKeyboard());
            onView(withId(android.R.id.button1))
                    .inRoot(isDialog())
                    .check(matches(not(isEnabled())));
            scenario.recreate();
            onView(withId(R.id.color_hex))
                    .inRoot(isDialog())
                    .check(matches(withText("#123")))
                    .perform(replaceText("123456"), closeSoftKeyboard());
            onView(withId(android.R.id.button1)).inRoot(isDialog()).check(matches(isEnabled()));
            onView(withId(android.R.id.button2)).inRoot(isDialog()).perform(click());
        }
    }

    private static void openPreference(ActivityScenario<SettingsActivity> scenario, String key) {
        scenario.onActivity(
                activity -> {
                    var screen =
                            (SettingsActivity.SettingsFragment)
                                    activity.getSupportFragmentManager()
                                            .findFragmentById(R.id.fragment_container);
                    screen.findPreference(key).performClick();
                });
    }

    private static void assertCharacterDialogVisible() {
        onView(withId(R.id.preference_character_set_name))
                .inRoot(isDialog())
                .check(matches(isDisplayed()));
    }
}
