package ru.zograr.belguschedule;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class EntitySchedulePage {
    enum Action {
        PREVIOUS("last_week"), CURRENT("this_week"), NEXT("next_week"), REFRESH("refresh");

        final String control;

        Action(String control) {
            this.control = control;
        }
    }

    interface Listener {
        void onSchedule(String week, String text);

        void onFailure(String message);
    }

    private static final long LOAD_TIMEOUT_MS = 16000;
    private static final long POLL_INTERVAL_MS = 500;
    private final Handler handler;
    private final WebView webView;
    private final Uri url;
    private final String parameter;
    private final String entityId;
    private final Listener listener;
    private int request;
    private boolean loading;
    private boolean closed;
    private boolean opened;
    private boolean awaitingPage;
    private String weekKey = "";

    EntitySchedulePage(Context context, Handler handler, String url, String parameter, String entityId,
                       Listener listener) {
        this.handler = handler;
        this.url = Uri.parse(url);
        this.parameter = parameter;
        this.entityId = entityId;
        this.listener = listener;

        webView = new WebView(context);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String address) {
                if (awaitingPage && isCurrent(request) && isEntityUrl(Uri.parse(address))) {
                    awaitingPage = false;
                    poll(request, null, "");
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest resource, WebResourceError error) {
                if (resource.isForMainFrame() && isEntityUrl(resource.getUrl())) {
                    fail(request, "Сайт БелГУ недоступен. Проверьте соединение и повторите.");
                }
            }
        });
    }

    boolean isLoading() {
        return loading;
    }

    void open() {
        if (closed || loading) return;
        int token = startRequest();
        opened = false;
        awaitingPage = true;
        webView.loadUrl(url.toString());
    }

    void change(Action action) {
        if (closed || loading) return;
        if (!opened) {
            open();
            return;
        }
        int token = startRequest();
        String previousWeek = weekKey;
        webView.evaluateJavascript(buildActionScript(action, token), result -> {
            if (!isCurrent(token)) return;
            if (!"true".equals(result)) {
                fail(token, "На странице БелГУ не удалось выполнить выбранное действие.");
                return;
            }
            poll(token, action, previousWeek);
        });
    }

    void close() {
        closed = true;
        loading = false;
        webView.stopLoading();
        webView.destroy();
    }

    private int startRequest() {
        loading = true;
        int token = ++request;
        handler.postDelayed(() -> fail(token, "Сайт БелГУ не подтвердил загрузку выбранной недели. Можно повторить запрос."),
                LOAD_TIMEOUT_MS);
        return token;
    }

    private boolean isEntityUrl(Uri candidate) {
        return candidate != null && candidate.isHierarchical()
                && "https".equals(candidate.getScheme())
                && url.getHost().equalsIgnoreCase(candidate.getHost())
                && url.getPath().equals(candidate.getPath())
                && entityId.equals(candidate.getQueryParameter(parameter));
    }

    private boolean isCurrent(int token) {
        return !closed && loading && token == request;
    }

    private void poll(int token, Action action, String previousWeek) {
        handler.postDelayed(() -> {
            if (!isCurrent(token)) return;
            String address = webView.getUrl();
            if (address == null || !isEntityUrl(Uri.parse(address))) {
                poll(token, action, previousWeek);
                return;
            }
            webView.evaluateJavascript(buildReadScript(action == null ? 0 : token), value -> {
                if (isCurrent(token) && !read(action, previousWeek, value)) {
                    poll(token, action, previousWeek);
                }
            });
        }, POLL_INTERVAL_MS);
    }

    private boolean read(Action action, String previousWeek, String value) {
        try {
            JSONObject data = new JSONArray("[" + value + "]").getJSONObject(0);
            String key = data.optString("key");
            if (!key.matches("[0-9]{16}") || !data.optBoolean("ready")) return false;
            if ((action == Action.PREVIOUS || action == Action.NEXT) && key.equals(previousWeek)) {
                return false;
            }
            weekKey = key;
            opened = true;
            loading = false;
            listener.onSchedule(data.optString("week"), data.optString("text"));
            return true;
        } catch (JSONException ignored) {
            return false;
        }
    }

    private void fail(int token, String message) {
        if (!isCurrent(token)) return;
        loading = false;
        opened = false;
        awaitingPage = false;
        listener.onFailure(message);
    }

    private String buildActionScript(Action action, int token) {
        return "(function(){"
                + "var action=" + JSONObject.quote(action.control) + ";"
                + "var schedule=document.getElementById('schedule');"
                + "var button=document.getElementById(action);"
                + "if(!schedule||!document.getElementById('week'))return false;"
                + "if(action==='refresh'?typeof loadSchedule!=='function':"
                + "!button||typeof getWeeks!=='function')return false;"
                + "var previous=window.belguScheduleRequest;"
                + "if(previous)previous.observer.disconnect();"
                + "var request={token:" + token + ",changed:false};"
                + "request.observer=new MutationObserver(function(){request.changed=true;});"
                + "request.observer.observe(schedule,{childList:true,subtree:true});"
                + "window.belguScheduleRequest=request;"
                + "if(action==='refresh')loadSchedule();else button.click();"
                + "return true;"
                + "})()";
    }

    private String buildReadScript(int token) {
        return "(function(){"
                + "var week=document.getElementById('week');"
                + "var schedule=document.getElementById('schedule');"
                + "var table=schedule&&schedule.querySelector('#shedule');"
                + "var request=window.belguScheduleRequest;"
                + "if(!week||!table||(" + token + "&&(!request||request.token!==" + token
                + "||!request.changed)))return {ready:false};"
                + "var key=week.getAttribute('name')||'';"
                + "var parameter=" + JSONObject.quote(parameter) + ";"
                + "var entityId=" + JSONObject.quote(entityId) + ";"
                + "var own=Array.from(schedule.querySelectorAll('a[href]')).some(function(link){"
                + "return new URL(link.href).searchParams.get(parameter)===entityId;"
                + "});"
                + "if(!own)return {ready:false};"
                + "var content=(table.innerText||'').trim();"
                + "var empty=/нет занятий/i.test(schedule.innerText||'');"
                + "var hasDays=/\\d{2}\\.\\d{2}\\.\\d{4}/.test(content);"
                + "if(empty||hasDays){"
                + "return {ready:true,key:key,week:week.textContent.trim(),text:empty?'':content};"
                + "}"
                + "return {ready:false};"
                + "})()";
    }
}
