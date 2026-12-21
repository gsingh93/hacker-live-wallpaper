package com.gulshansingh.hackerlivewallpaper;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

import static com.gulshansingh.hackerlivewallpaper.settings.WallpaperSettings.CHARACTERS;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class SettingsSmokeTest {
    @Test
    public void characterDialogSurvivesActivityRecreation() {
        try (ActivityScenario<SettingsActivity> scenario =
                ActivityScenario.launch(SettingsActivity.class)) {
            onView(withId(R.id.toolbar)).check(matches(isDisplayed()));
            scenario.onActivity(
                    activity -> {
                        SettingsActivity.SettingsFragment screen =
                                (SettingsActivity.SettingsFragment)
                                        activity.getSupportFragmentManager()
                                                .findFragmentById(R.id.fragment_container);
                        screen.findPreference(CHARACTERS).performClick();
                    });
            assertCharacterDialogVisible();
            scenario.recreate();
            assertCharacterDialogVisible();
        }
    }

    private static void assertCharacterDialogVisible() {
        onView(withId(R.id.preference_character_set_name))
                .inRoot(isDialog())
                .check(matches(isDisplayed()));
    }
}
