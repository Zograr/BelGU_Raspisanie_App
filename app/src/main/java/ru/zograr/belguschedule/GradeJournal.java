package ru.zograr.belguschedule;

import android.net.Uri;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Shared between the visible journal and the read-only semester reader. */
final class GradeJournal {
    static final String URL = "https://dekanat.bsuedu.ru/blocks/bsu_teachercab/journal_spo/";
    private GradeJournal() {}

    static boolean isTrustedDekanatUrl(String url) {
        if (url == null) return false;
        Uri uri = Uri.parse(url);
        return "https".equalsIgnoreCase(uri.getScheme())
                && "dekanat.bsuedu.ru".equalsIgnoreCase(uri.getHost())
                && uri.getUserInfo() == null && (uri.getPort() == -1 || uri.getPort() == 443);
    }

    static boolean isDekanatLoginPage(String url) {
        return isTrustedDekanatUrl(url) && "/login/index.php".equals(Uri.parse(url).getPath());
    }

    static boolean isDekanatJournalPage(String url) {
        if (!isTrustedDekanatUrl(url)) return false;
        String path = Uri.parse(url).getPath();
        return "/blocks/bsu_teachercab/journal_spo/".equals(path)
                || "/blocks/bsu_teachercab/journal_spo".equals(path)
                || "/blocks/bsu_teachercab/journal_spo/index.php".equals(path);
    }

    static String jsQuote(String value) {
        return JSONObject.quote(value == null ? "" : value);
    }

    static JSONArray readGradesJsonArray(String value) {
        try {
            Object result = new JSONArray("[" + value + "]").opt(0);
            if (result instanceof JSONArray) return (JSONArray) result;
            if (result instanceof String) return new JSONArray((String) result);
        } catch (org.json.JSONException ignored) {}
        return new JSONArray();
    }

    static String gradesPeriodSelectors() {
        return "function txt(o){return (o.textContent||'').replace(/\\s+/g,' ').trim();}" +
                "var date=/\\d{1,2}[.\\/]\\d{1,2}[.\\/](?:\\d{4}|\\d{2})(?!\\d)/g;" +
                "function journalOption(o,semester){" +
                "var t=txt(o).toLowerCase();if(o.disabled||!t||/^выбер/.test(t))return false;" +
                "return semester?/^(?:семестр\\s*)?[1-8](?:\\s*семестр)?$/.test(t)" +
                ":(t.match(date)||[]).length>=2||/^\\d{1,2}\\s*(?:-я\\s*)?недел/.test(t)||/^недел[яи]\\s*\\d{1,2}/.test(t);" +
                "}" +
                "function control(semester){" +
                "var all=[].slice.call(document.querySelectorAll('select'));" +
                "var best=null,score=0;all.forEach(function(s){" +
                "var n=((s.name||'')+' '+(s.id||'')+' '+(s.getAttribute('aria-label')||'')).toLowerCase();" +
                "if(s.disabled||/language|lang|язык/.test(n))return;" +
                "var options=[].slice.call(s.options).filter(function(o){return journalOption(o,semester);});" +
                "if(!options.length)return;" +
                "var hint=semester?/sem|семестр/:/week|недел/;" +
                "var points=options.length+(hint.test(n)?50:0);" +
                "if(points>score){score=points;best=s;}" +
                "});return best;" +
                "}";
    }

    static String buildGetSemesterOptionsScript() {
        return buildGradesPeriodOptionsScript(true);
    }

    static String buildGetWeekOptionsScript() {
        return buildGradesPeriodOptionsScript(false);
    }

    static String buildGradesPeriodOptionsScript(boolean semester) {
        return "(function(){" + gradesPeriodSelectors() +
                "if(document.querySelector('form#login,input[type=password]'))return '[]';" +
                "var semester=" + semester + ";var select=control(semester);if(!select)return '[]';" +
                "return JSON.stringify([].slice.call(select.options).map(function(o,i){" +
                "return journalOption(o,semester)?{text:txt(o),value:o.value,index:i}:null;" +
                "}).filter(Boolean));})()";
    }

    static String buildApplyGradesPeriodScript(boolean semester, String value, String label) {
        return "(function(){" + gradesPeriodSelectors() +
                "var semester=" + semester + ";var select=control(semester);if(!select)return false;" +
                "var value=" + jsQuote(value) + ";var label=" + jsQuote(label) + ";" +
                "var choices=[].slice.call(select.options).filter(function(o){return journalOption(o,semester);});" +
                "var option=null;for(var k=0;k<choices.length;k++){var o=choices[k];" +
                "if(txt(o)!==label)continue;if(!option)option=o;if(o.value===value){option=o;break;}}" +
                "if(!option)return false;" +
                "if(select.selectedIndex!==option.index){" +
                "var oldRows=new WeakMap();[].forEach.call(document.querySelectorAll('tr'),function(row){" +
                "oldRows.set(row,{text:txt(row),first:row.firstElementChild});});" +
                "document.__belguPreviousRows=oldRows;}" +
                "select.selectedIndex=option.index;" +
                "select.dispatchEvent(new Event('change',{bubbles:true}));return true;" +
                "})()";
    }

    static boolean rowsMatchGradesWeek(JSONArray rows, String week) {
        if (rows == null || rows.length() == 0) return false;
        ArrayList<String> dates = new ArrayList<>(rows.length());
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.optJSONObject(i);
            if (row == null) return false;
            dates.add(row.optString("date", ""));
        }
        return GradesWeek.matches(week, dates, rows.optJSONObject(0).optBoolean("tableUpdated", false));
    }

    static String collect(String selectedGradesSemester, String selectedGradesWeek) {
        return "(function(){" + gradesPeriodSelectors() +
                "if(location.origin!=='https://dekanat.bsuedu.ru'||!/^\\/blocks\\/bsu_teachercab\\/journal_spo(?:\\/index\\.php|\\/)?$/.test(location.pathname))return '[]';" +
                "function different(select,label){return select&&(!select.options[select.selectedIndex]||txt(select.options[select.selectedIndex])!==label);}" +
                "if(different(control(true)," + jsQuote(selectedGradesSemester) +
                ")||different(control(false)," + jsQuote(selectedGradesWeek) + "))return '[]';" +
                "if(document.querySelector('form#login,input[type=password]'))return '[]';" +
                "function clean(s){return ((s||'')+'').replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim();}" +
                "function isDate(s){return !!dateOf(s);}" +
                "function dateOf(s){var m=clean(s).match(date);return m?m[0]:'';}" +
                "function dayName(s){s=clean(s).toLowerCase();var days=['понедельник','вторник','среда','четверг','пятница','суббота','воскресенье'];for(var i=0;i<days.length;i++){if(s.indexOf(days[i])>=0)return days[i].charAt(0).toUpperCase()+days[i].slice(1);}return '';}" +
                "function isPair(s){s=clean(s);return /^\\d+$/.test(s)&&parseInt(s,10)>=1&&parseInt(s,10)<=8;}" +
                "function isMark(s){var parts=clean(s).toLowerCase().split(/\\s*[,;:/()]\\s*/).filter(Boolean);" +
                "return parts.length>0&&parts.every(function(x){" +
                "return /^(нн?|[2-5]|(?:не)?зач\\.?|дифф\\.?\\s*зач\\.?|з)$/.test(x);});}" +
                "function isType(s){s=clean(s).toLowerCase();return /^(п|о|л|лек|лек\\.|лаб|лаб\\.|пр|пр\\.|сем|сем\\.)$/.test(s);}" +
                "function isHeader(s){s=clean(s).toLowerCase();return !s||s==='п'||s==='у'||s==='тема'||s.indexOf('выберите')>=0||s.indexOf('журнал')>=0;}" +
                "function badSubject(s){s=clean(s);var low=s.toLowerCase();return isHeader(s)||isDate(s)||dayName(s)||isPair(s)||isMark(s)||isType(s)||low==='дата'||low==='день';}" +
                "function badTheme(s){s=clean(s);return badSubject(s)||s.toLowerCase()==='тема';}" +
                "var previous=document.__belguPreviousRows,tableUpdated=!previous,dateUpdated=false;" +
                "function updated(tr){var old=previous&&previous.get(tr);" +
                "return !old||old.text!==txt(tr)||old.first!==tr.firstElementChild;}" +
                "var out=[];var currentDate='';var currentDay='';" +
                "[].slice.call(document.querySelectorAll('tr')).forEach(function(tr){" +
                "var cells=[].slice.call(tr.querySelectorAll('th,td')).map(function(td){return clean(td.innerText||td.textContent||'');}).filter(Boolean);" +
                "var raw=cells.join(' | ');" +
                "if(raw.toLowerCase().indexOf('выберите')>=0)return;" +
                "var foundDate='';for(var di=0;di<cells.length;di++){if(isDate(cells[di])){foundDate=dateOf(cells[di]);break;}}" +
                "if(foundDate){currentDate=foundDate;dateUpdated=updated(tr);}" +
                "var foundDay='';for(var dd=0;dd<cells.length;dd++){foundDay=dayName(cells[dd]);if(foundDay)break;}if(foundDay)currentDay=foundDay;" +
                "if(cells.length<2)return;" +
                "var pairIndex=-1;for(var i=0;i<cells.length;i++){if(isPair(cells[i])){pairIndex=i;break;}}" +
                "if(pairIndex<0)return;" +
                "var subject='';var subjectIndex=-1;" +
                "for(var i=pairIndex+1;i<cells.length;i++){var c=cells[i];if(!badSubject(c)&&/[А-Яа-яA-Za-z]/.test(c)){subject=c;subjectIndex=i;break;}}" +
                "if(!subject)return;" +
                "if(dateUpdated||updated(tr))tableUpdated=true;" +
                "var type='';var typeIndex=-1;" +
                "for(var i=subjectIndex+1;i<cells.length;i++){if(isType(cells[i])){type=cells[i];typeIndex=i;break;}}" +
                "var marks=[];var markIndex=-1;" +
                "for(var i=subjectIndex+1;i<cells.length;i++){if(i===pairIndex||i===subjectIndex||i===typeIndex)continue;var mc=cells[i];if(isMark(mc)){marks.push(mc);if(markIndex<0)markIndex=i;}}" +
                "var theme='';" +
                "for(var i=cells.length-1;i>subjectIndex;i--){var tc=cells[i];if(i===typeIndex||i===markIndex)continue;if(!badTheme(tc)&&tc!==subject&&/[А-Яа-яA-Za-z]/.test(tc)){theme=tc;break;}}" +
                "var mark=marks.join(', ');" +
                "var attendance=marks.filter(function(x){return /^(нн|н)$/i.test(x);}).join(', ').toUpperCase();" +
                "out.push({day:currentDay,date:currentDate,lesson:cells[pairIndex],subject:subject,type:type,mark:mark,attendance:attendance,theme:theme,raw:raw});" +
                "});" +
                "if(out.length){out[0].tableUpdated=tableUpdated;if(tableUpdated)delete document.__belguPreviousRows;}" +
                "return JSON.stringify(out);" +
                "})()";
    }

    static String mark(JSONObject row) {
        String mark = row.optString("mark", "").trim();
        if (!mark.isEmpty()) return mark;
        String attendance = row.optString("attendance", "").trim().toUpperCase(Locale.ROOT);
        if (attendance.equals("Н") || attendance.equals("НН")) return attendance;
        String cells = row.optString("cells", "");
        return GradesMark.fromColumns(cells.isEmpty() ? row.optString("raw", "") : cells,
                row.optString("subject", ""));
    }

    static List<GradesReport.Row> rows(JSONArray raw) {
        List<GradesReport.Row> result = new ArrayList<>();
        for (int i = 0; i < raw.length(); i++) {
            JSONObject row = raw.optJSONObject(i);
            if (row != null) result.add(new GradesReport.Row(row.optString("date"), row.optString("lesson"),
                    row.optString("subject"), mark(row)));
        }
        return result;
    }
}
