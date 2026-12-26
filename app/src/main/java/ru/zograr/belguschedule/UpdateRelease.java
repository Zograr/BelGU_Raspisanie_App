package ru.zograr.belguschedule;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** GitHub release metadata, independent of the Android UI. */
final class UpdateRelease {
    private static final String IDENTIFIERS = "[0-9A-Za-z-]+(?:\\.[0-9A-Za-z-]+)*";
    private static final Pattern VERSION = Pattern.compile("[vV]?([0-9]+(?:\\.[0-9]+)*)"
            + "(?:-(" + IDENTIFIERS + "))?(?:\\+" + IDENTIFIERS + ")?");
    private static final Pattern DEBUG = Pattern.compile("(^|[-_.])debug([-_.]|$)");
    private static final Pattern RELEASE = Pattern.compile("(^|[-_.])release([-_.]|$)");
    private static final Pattern NOT_INSTALLABLE = Pattern.compile(
            "(^|[-_.])(androidtest|test|unsigned|unaligned)([-_.]|$)");
    private static final Pattern ARCHITECTURE = Pattern.compile(
            "(?:^|[-_.])(arm64-v8a|armeabi-v7a|armeabi|x86_64|x86|riscv64)(?=[-_.]|$)");

    private UpdateRelease() {}

    static boolean sameApk(String tag, String url, String cachedTag, String cachedUrl) {
        return tag.equals(cachedTag) && url.equals(cachedUrl);
    }

    static boolean validVersion(String version) {
        return version != null && version.length() <= 255 && VERSION.matcher(version.trim()).matches();
    }

    static int compareVersions(String latest, String current) {
        if (!validVersion(latest) || !validVersion(current)) return 0;
        Matcher a = VERSION.matcher(latest.trim());
        Matcher b = VERSION.matcher(current.trim());
        a.matches();
        b.matches();
        String[] left = a.group(1).split("\\.");
        String[] right = b.group(1).split("\\.");
        for (int i = 0; i < Math.max(left.length, right.length); i++) {
            int order = compareNumbers(i < left.length ? left[i] : "0", i < right.length ? right[i] : "0");
            if (order != 0) return order;
        }
        if (a.group(2) == null || b.group(2) == null) {
            return Boolean.compare(a.group(2) == null, b.group(2) == null);
        }
        left = a.group(2).split("\\.");
        right = b.group(2).split("\\.");
        for (int i = 0; i < Math.min(left.length, right.length); i++) {
            boolean numericLeft = left[i].matches("[0-9]+");
            boolean numericRight = right[i].matches("[0-9]+");
            if (numericLeft != numericRight) return numericLeft ? -1 : 1;
            int order = numericLeft ? compareNumbers(left[i], right[i]) : left[i].compareTo(right[i]);
            if (order != 0) return order;
        }
        return Integer.compare(left.length, right.length);
    }

    private static int compareNumbers(String left, String right) {
        left = left.replaceFirst("^0+(?!$)", "");
        right = right.replaceFirst("^0+(?!$)", "");
        return left.length() == right.length() ? left.compareTo(right) : Integer.compare(left.length(), right.length());
    }

    static String notes(String body) {
        if (body == null || body.trim().isEmpty()) return "Описание релиза пустое.";
        return body.trim().replace("\r\n", "\n").replace('\r', '\n')
                .replaceAll("(?m)^[ \\t]*#{1,6}[ \\t]+", "")
                .replaceAll("(?m)^([ \\t]*)[-*+][ \\t]+", "$1• ")
                .replaceAll("!?\\[([^\\[\\]\\n]+)]\\(https?://[^\\s)]+\\)", "$1")
                .replaceAll("\u0060([^\u0060\\n]+)\u0060", "$1")
                .replaceAll("\\*{1,2}(?!\\s)([^*\\n]+)(?<!\\s)\\*{1,2}", "$1")
                .replaceAll("(?<![\\p{L}\\d_])_{1,2}([^_\\n]+)_{1,2}(?![\\p{L}\\d_])", "$1");
    }

    static String selectUpdateApk(String owner, String repo, String tag, boolean debug, List<String> urls,
                                  String[] supportedAbis) {
        String prefix = "/" + owner + "/" + repo + "/releases/download/";
        String selected = "";
        int bestScore = -1;
        boolean ambiguous = false;
        for (String url : urls) {
            if (url == null) continue;
            URI address;
            try {
                address = new URI(url);
            } catch (URISyntaxException ignored) {
                continue;
            }
            String path = address.getPath();
            if (!"https".equalsIgnoreCase(address.getScheme()) || !"github.com".equalsIgnoreCase(address.getRawAuthority())
                    || path == null || !path.regionMatches(true, 0, prefix, 0, prefix.length())
                    || !path.startsWith(tag + "/", prefix.length())) continue;
            String name = path.substring(prefix.length() + tag.length() + 1).toLowerCase(Locale.ROOT);
            if (name.contains("/") || name.contains("\\") || !name.endsWith(".apk")
                    || NOT_INSTALLABLE.matcher(name).find()) continue;
            boolean isDebug = DEBUG.matcher(name).find();
            boolean isRelease = RELEASE.matcher(name).find();
            if (debug ? isRelease : isDebug) continue;
            Matcher architecture = ARCHITECTURE.matcher(name);
            int score = isDebug || isRelease ? 8 : 0;
            if (architecture.find()) {
                int rank = Arrays.asList(supportedAbis).indexOf(architecture.group(1));
                if (rank < 0) continue;
                if (rank == 0) score++;
            } else {
                score += 2;
            }
            if (name.equals("app-debug.apk") || name.equals("app-release.apk")) score += 2;
            else if (name.startsWith("belguscheduleapp-")) score++;
            if (score > bestScore) {
                bestScore = score;
                selected = url;
                ambiguous = false;
            } else if (score == bestScore && !selected.equals(url)) {
                ambiguous = true;
            }
        }
        return ambiguous ? "" : selected;
    }
}
