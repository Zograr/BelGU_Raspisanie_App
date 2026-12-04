package ru.zograr.belguschedule;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class TeacherCatalog {
    static final String SITE = "https://bsuedu.ru/bsu/education/schedule/teachers/";

    private static final String ASSET = "teacher_catalog.json";
    private static final String STORE = "belgu_teacher_catalog_cache";
    private static final long FRESH_FOR_MS = 24L * 60 * 60 * 1000;
    private static final Locale RU = new Locale("ru", "RU");
    private static final int MAX_ROSTER_CHARS = 512_000;

    static final class Unit {
        final String id;
        final String name;

        Unit(String id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    private static final class Department {
        final Unit unit;
        final List<String> facultyIds;
        final Map<String, String> teachers;

        Department(Unit unit, List<String> facultyIds, Map<String, String> teachers) {
            this.unit = unit;
            this.facultyIds = facultyIds;
            this.teachers = teachers;
        }

        Department withTeachers(Map<String, String> roster) {
            return new Department(unit, facultyIds, roster);
        }
    }

    private final Map<String, Unit> faculties;
    private final Map<String, Department> departments;
    private final List<Unit> teachers;
    private final Map<String, List<Department>> affiliations;

    private TeacherCatalog(Map<String, Unit> faculties, Map<String, Department> departments) {
        this.faculties = faculties;
        this.departments = departments;
        Map<String, Unit> unique = new LinkedHashMap<>();
        affiliations = new LinkedHashMap<>();

        for (Department department : departments.values()) {
            for (Map.Entry<String, String> entry : department.teachers.entrySet()) {
                String id = entry.getKey();
                if (!unique.containsKey(id)) {
                    unique.put(id, new Unit(id, entry.getValue()));
                    affiliations.put(id, new ArrayList<>());
                }
                affiliations.get(id).add(department);
            }
        }
        teachers = sortUnits(new ArrayList<>(unique.values()));
    }

    static TeacherCatalog load(Context context) throws IOException, JSONException {
        JSONObject source;
        try (Reader reader = new InputStreamReader(context.getAssets().open(ASSET), StandardCharsets.UTF_8)) {
            source = new JSONObject(readText(reader, 2_000_000));
        }
        JSONObject facultyNames = source.getJSONObject("faculties");
        JSONObject departmentData = source.getJSONObject("departments");
        JSONObject teacherNames = source.getJSONObject("teachers");

        Map<String, Unit> faculties = new LinkedHashMap<>();
        for (Iterator<String> ids = facultyNames.keys(); ids.hasNext(); ) {
            String id = ids.next();
            faculties.put(id, new Unit(id, facultyNames.getString(id)));
        }
        Map<String, Department> departments = new LinkedHashMap<>();
        SharedPreferences preferences = context.getSharedPreferences(STORE, Context.MODE_PRIVATE);
        for (Iterator<String> ids = departmentData.keys(); ids.hasNext(); ) {
            String id = ids.next();
            JSONObject data = departmentData.getJSONObject(id);
            JSONArray facultyIds = data.getJSONArray("faculties");
            List<String> facultyList = new ArrayList<>();
            for (int i = 0; i < facultyIds.length(); i++) {
                facultyList.add(facultyIds.getString(i));
            }
            JSONArray teacherIds = data.getJSONArray("teachers");
            Map<String, String> roster = new LinkedHashMap<>();
            for (int i = 0; i < teacherIds.length(); i++) {
                String teacherId = teacherIds.getString(i);
                roster.put(teacherId, teacherNames.getString(teacherId));
            }
            String cached = preferences.getString(id, "");
            if (!cached.isEmpty()) {
                try {
                    roster = parseRoster(cached);
                } catch (JSONException ignored) {
                    // Keep the bundled roster if an old local snapshot is damaged.
                }
            }
            departments.put(id, new Department(new Unit(id, data.getString("name")), facultyList, roster));
        }
        if (faculties.isEmpty() || departments.isEmpty()) {
            throw new JSONException("Teacher catalog is empty");
        }
        return new TeacherCatalog(faculties, departments);
    }

    static boolean shouldRefresh(Context context, String departmentId) {
        long fetched = context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
                .getLong(departmentId + "_time", 0);
        long age = System.currentTimeMillis() - fetched;
        return fetched == 0 || age < 0 || age > FRESH_FOR_MS;
    }

    static Map<String, String> refreshDepartment(Context context, String departmentId) throws IOException, JSONException {
        if (!departmentId.matches("[0-9]+")) {
            throw new IllegalArgumentException("Unknown department");
        }
        HttpURLConnection connection = (HttpURLConnection) new URL(SITE + "teach_json.php?cath=" + departmentId)
                .openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(6500);
        connection.setReadTimeout(8000);
        connection.setRequestProperty("Accept", "application/json");
        String payload;
        try {
            if (connection.getResponseCode() != 200) throw new IOException("Invalid response from BelGU");
            try (Reader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                payload = readText(reader, MAX_ROSTER_CHARS);
            }
        } finally {
            connection.disconnect();
        }
        Map<String, String> roster = parseRoster(payload);
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE).edit()
                .putString(departmentId, payload)
                .putLong(departmentId + "_time", System.currentTimeMillis())
                .apply();
        return roster;
    }

    TeacherCatalog withDepartmentRoster(String departmentId, Map<String, String> roster) {
        Department department = departments.get(departmentId);
        if (department == null) return this;
        Map<String, Department> updated = new LinkedHashMap<>(departments);
        updated.put(departmentId, department.withTeachers(roster));
        return new TeacherCatalog(faculties, updated);
    }

    private static Map<String, String> parseRoster(String data) throws JSONException {
        JSONArray rows = new JSONArray(data);
        Map<String, String> teachers = new LinkedHashMap<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONArray row = rows.getJSONArray(i);
            String id = row.getString(0);
            String name = row.getString(1).replace('\u00a0', ' ').replaceAll("\\s+", " ").trim();
            if (!id.matches("[0-9]+") || name.isEmpty()) throw new JSONException("Invalid teacher record");
            teachers.put(id, name);
        }
        return teachers;
    }

    List<Unit> teachers() {
        return teachers;
    }

    List<Unit> faculties() {
        return sortUnits(new ArrayList<>(faculties.values()));
    }

    List<Unit> departments(String faculty) {
        List<Unit> result = new ArrayList<>();
        for (Department department : departments.values()) {
            if (faculty.isEmpty() || department.facultyIds.contains(faculty)) result.add(department.unit);
        }
        return sortUnits(result);
    }

    String facultyName(String id) {
        Unit faculty = faculties.get(id);
        return faculty == null ? "" : displayName(faculty.name);
    }

    String departmentName(String id) {
        Department department = departments.get(id);
        return department == null ? "" : displayName(department.unit.name);
    }

    boolean matches(String teacherId, String facultyId, String departmentId) {
        if (facultyId.isEmpty() && departmentId.isEmpty()) return true;
        for (Department department : teacherDepartments(teacherId)) {
            if ((!departmentId.isEmpty() && !departmentId.equals(department.unit.id))
                    || (!facultyId.isEmpty() && !department.facultyIds.contains(facultyId))) continue;
            return true;
        }
        return false;
    }

    String affiliation(String teacherId, String facultyId, String departmentId) {
        for (Department department : teacherDepartments(teacherId)) {
            if (!departmentId.isEmpty() && !departmentId.equals(department.unit.id)) continue;
            if (!facultyId.isEmpty() && !department.facultyIds.contains(facultyId)) continue;
            return displayName(department.unit.name);
        }
        return "";
    }

    private List<Department> teacherDepartments(String teacherId) {
        List<Department> known = affiliations.get(teacherId);
        return known != null ? known : Collections.emptyList();
    }

    private static List<Unit> sortUnits(List<Unit> units) {
        Collator comparator = Collator.getInstance(RU);
        comparator.setStrength(Collator.SECONDARY);
        Collections.sort(units, (left, right) -> {
            int byName = comparator.compare(displayName(left.name), displayName(right.name));
            return byName != 0 ? byName : left.id.compareTo(right.id);
        });
        return Collections.unmodifiableList(units);
    }

    static String displayName(String name) {
        return name.replaceFirst("^[0-9]+\\.\\s*", "").trim();
    }

    private static String readText(Reader reader, int limit) throws IOException {
        char[] buffer = new char[4096];
        StringBuilder result = new StringBuilder();
        int read;
        while ((read = reader.read(buffer)) != -1) {
            result.append(buffer, 0, read);
            if (result.length() > limit) throw new IOException("Teacher catalog response is too large");
        }
        return result.toString();
    }
}
