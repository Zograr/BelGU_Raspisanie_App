package ru.zograr.belguschedule;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.*;

public class UpdateReleaseTest {
    private static final String BASE = "https://github.com/Owner/App/releases/download/v1.21.12/";

    @Test public void notesPreserveParagraphsListsAndCourseNames() {
        String markdown = "## Что нового\r\n\r\n- **Пегас** и *курсы*\r\n"
                + "* Аудитория \u006012-2\u0060 и [описание](https://example.org/notes)\r\n"
                + "+ Имя math_1_a осталось";
        assertEquals("Что нового\n\n• Пегас и курсы\n• Аудитория 12-2 и описание\n"
                + "• Имя math_1_a осталось", UpdateRelease.notes(markdown));
    }

    @Test public void longNotesAndEmojiAreNeverCutInHalf() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 499; i++) text.append('я');
        text.append("📅\nПоследняя строка");
        assertEquals(text.toString(), UpdateRelease.notes(text.toString()));
        assertEquals("Описание релиза пустое.", UpdateRelease.notes("  \r\n"));
        assertEquals("Описание релиза пустое.", UpdateRelease.notes(null));
    }

    @Test public void notesKeepLiteralAsterisksAndUnderscoresInExamples() {
        assertEquals("Формула 2 * 3 * 4, файл test_case_1.apk",
                UpdateRelease.notes("Формула 2 * 3 * 4, файл \u0060test_case_1.apk\u0060"));
        assertEquals("Релиз\n• Строка первая\n• Строка вторая",
                UpdateRelease.notes("# Релиз\n- __Строка первая__\n- _Строка вторая_"));
    }

    @Test public void refusesArchitectureSpecificPackagesOnAnIncompatibleDevice() {
        String x86 = BASE + "app-x86-debug.apk";
        String arm = BASE + "app-arm64-v8a-debug.apk";
        String universal = BASE + "app-universal-debug.apk";
        assertEquals("", select(true, x86));
        assertEquals("", select(true, BASE + "app-x86_64-debug.apk"));
        assertEquals(arm, select(true, x86, arm));
        assertEquals(universal, select(true, arm, universal));
    }

    @Test public void olderShortTagsAndBuildMetadataStillCompareCorrectly() {
        assertEquals(0, UpdateRelease.compareVersions("v1.21", "1.21.0"));
        assertEquals(0, UpdateRelease.compareVersions("V1.21.12+build-2", "1.21.12"));
        assertTrue(UpdateRelease.compareVersions("v1.21.12", "1.21.9") > 0);
        assertTrue(UpdateRelease.compareVersions("v1.20.18", "1.21") < 0);
    }

    @Test public void comparesAllPrereleaseIdentifiersWithoutIntegerOverflow() {
        assertTrue(UpdateRelease.compareVersions("v1.21.12-rc.10", "1.21.12-rc.2") > 0);
        assertTrue(UpdateRelease.compareVersions("v1.21.12-rc.1", "1.21.12") < 0);
        assertTrue(UpdateRelease.compareVersions("1.21.12-beta", "1.21.12-alpha.5") > 0);
        assertTrue(UpdateRelease.compareVersions("1.21.12-rc", "1.21.12-rc.1") < 0);
        assertTrue(UpdateRelease.compareVersions("1.21.99999999999", "1.21.9") > 0);
    }

    @Test public void malformedTagsNeverTurnIntoAnUpdate() {
        for (String tag : new String[]{null, "", "v", "v2..1", "build.999", "v2.0-", "v3foo.999", "1.99/"}) {
            assertFalse(tag, UpdateRelease.validVersion(tag));
        }
    }

    @Test public void respectsBuildTypeAndPrefersThePublishedLegacyFilename() {
        String debug = BASE + "app-debug.apk";
        String release = BASE + "app-release.apk";
        assertEquals(debug, select(true, release, debug, BASE + "BelGUScheduleApp-debug.apk"));
        assertEquals(release, select(false, release, debug));
        assertEquals("", select(true, release));
        assertEquals("", select(false, debug));
        assertEquals(BASE + "BelGUScheduleApp-v1.21.12.apk",
                select(true, BASE + "BelGUScheduleApp-v1.21.12.apk"));
    }

    @Test public void ignoresTestPackagesAndRefusesAmbiguousAssets() {
        assertEquals("", select(true, BASE + "app-debug-androidTest.apk"));
        assertEquals("", select(false, BASE + "app-release-unsigned.apk"));
        assertEquals("", select(true, BASE + "one.apk", BASE + "two.apk"));
        assertEquals(BASE + "one.apk", select(true, BASE + "one.apk", BASE + "one.apk"));
    }

    @Test public void onlyUsesAnAssetFromTheRequestedRelease() {
        for (String invalid : new String[]{
                BASE.replace("v1.21.12", "v1.21.11"), BASE.replace("https:", "http:"),
                BASE.replace("github.com", "user@github.com"), BASE.replace("github.com", "github.com:8000"),
                BASE.replace("Owner", "Someone"), BASE + "../", BASE + "%2f", BASE + "subdir/"}) {
            assertEquals(invalid, "", select(true, invalid + "app-debug.apk"));
        }
        assertEquals(BASE + "app-debug.apk", select(true, "bad uri", null, BASE + "app-debug.apk"));
    }

    @Test public void failedDownloadCannotInvalidateAPreviousTagOrAnotherAsset() {
        String savedTag = "v1.21.12";
        String savedUrl = BASE + "app-debug.apk";
        assertFalse(UpdateRelease.sameApk("v1.21.13", savedUrl, savedTag, savedUrl));
        assertFalse(UpdateRelease.sameApk(savedTag, BASE + "other.apk", savedTag, savedUrl));
        assertFalse(UpdateRelease.sameApk("v1.21.13", BASE.replace(savedTag, "v1.21.13") + "app-debug.apk",
                savedTag, savedUrl));
        assertTrue(UpdateRelease.sameApk(savedTag, savedUrl, savedTag, savedUrl));
    }

    private static String select(boolean debug, String... urls) {
        return UpdateRelease.selectUpdateApk("owner", "app", "v1.21.12", debug, Arrays.asList(urls),
                new String[]{"arm64-v8a", "armeabi-v7a"});
    }
}
