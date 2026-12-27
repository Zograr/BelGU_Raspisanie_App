package ru.zograr.belguschedule;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/** In-app Moodle window. Do not mix its sign-in or storage with the grades journal. */
public class PegasActivity extends Activity {
    static final String EXTRA_URL = "pegas_destination";
    static final String EXTRA_SUBJECT = "pegas_subject";
    static final String EXTRA_THEME = "pegas_theme";
    private static final int PICK_FILE = 35;
    private final Handler main = new Handler(Looper.getMainLooper());
    private WebView web;
    private PegasViews ui;
    private PegasPage page;
    private PegasTasks tasks;
    private ScheduleTheme colors;
    private PegasAccountStore store;
    private String destination;
    private String retryTarget;
    private String subject;
    private boolean saved;
    private boolean manual;
    private boolean themed = true;
    private boolean signedIn;
    private boolean submitted;
    private boolean loginFlow;
    private boolean failed;
    private boolean ready;
    private boolean backPending;
    private int pageCommand;
    private int navigation;
    private PegasAccountStore.Account toSave;
    private ValueCallback<Uri[]> fileResult;
    private final Runnable timeout = () -> fail("Сайт БелГУ долго не отвечает. Проверь подключение и повтори попытку.");

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        colors = ScheduleTheme.find(getIntent().getStringExtra(EXTRA_THEME));
        destination = PegasLinks.start(getIntent().getStringExtra(EXTRA_URL));
        String title = getIntent().getStringExtra(EXTRA_SUBJECT);
        subject = title == null ? "" : title;
        store = new PegasAccountStore(getApplicationContext());
        web = new WebView(this);
        web.setBackgroundColor(colors.background);
        ui = new PegasViews(this, colors, web);
        configureWebsite();
        ui.waiting("Открываю Пегас…");
        PegasAccountStore.IO.execute(() -> {
            try {
                PegasPage presentation = new PegasPage(getApplicationContext(), colors);
                boolean remembered = store.saved();
                boolean appColors = getSharedPreferences("pegas_display", MODE_PRIVATE).getBoolean("themed", true);
                main.post(() -> {
                    if (closed()) return;
                    page = presentation;
                    saved = remembered;
                    themed = appColors;
                    if (saved) start(); else clearWebsite(this::start);
                });
            } catch (IOException unavailable) {
                main.post(() -> fail("Не удалось загрузить оформление. Открой Пегас в браузере или попробуй ещё раз."));
            }
        });
    }

    private void start() {
        if (closed()) return;
        ready = true;
        navigate(destination);
    }

    @SuppressLint("SetJavaScriptEnabled")
    @SuppressWarnings("deprecation")
    private void configureWebsite() {
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setSaveFormData(false);
        settings.setSavePassword(false);
        settings.setUseWideViewPort(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        web.setSaveEnabled(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false);
        web.setWebViewClient(new PegasClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView view, int value) {
                if (!closed() && !failed) ui.progress(value);
            }

            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> result,
                                                       FileChooserParams params) {
                if (!PegasLinks.isSite(view.getUrl()) || !signedIn) return false;
                cancelFileChoice();
                fileResult = result;
                try {
                    Intent select = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                            .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                            .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, params.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE);
                    startActivityForResult(select, PICK_FILE);
                } catch (ActivityNotFoundException unavailable) {
                    cancelFileChoice();
                    toast("Не удалось открыть выбор файла.");
                }
                return true;
            }
        });
        web.setDownloadListener((url, agent, disposition, type, length) -> {
            if (!PegasLinks.isSite(url)) return;
            ui.choices("Скачать материал", "Файл откроется в браузере. Там может потребоваться отдельный вход.",
                    new String[]{PegasViews.BROWSER, "Отмена"}, new Runnable[]{
                            () -> openExternal(url), () -> {}});
        });
    }

    private final class PegasClient extends WebViewClient {
        @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            return LoginPresentation.optionalButton(request);
        }

        @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            if (!request.isForMainFrame()) return false;
            return externalNavigation(request.getUrl().toString(), request.hasGesture());
        }

        @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
            return externalNavigation(url, true);
        }

        @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap icon) {
            if (closed() || failed) return;
            dismissTasks();
            if (!PegasLinks.isSite(url)) {
                fail("Эта страница находится за пределами Пегаса.");
                return;
            }
            navigation++;
            backPending = false;
            cancelFileChoice();
            if (web.isShown()) ui.beginNavigation();
            if (PegasLinks.isLogin(url)) secure(true);
            if (!loginFlow) retryTarget = PegasLinks.returnPage(url, destination);
            if (url.startsWith(PegasLinks.COURSE) && !PegasLinks.start(url).equals(PegasLinks.COURSES)) {
                if (!destination.equals(url)) subject = "";
                destination = url;
            }
            watch();
        }

        @Override public void onPageCommitVisible(WebView view, String url) {
            if (current(url)) view.evaluateJavascript(page.decorate(themed), null);
        }

        @Override public void onPageFinished(WebView view, String url) {
            if (!current(url)) return;
            final int version = navigation;
            view.evaluateJavascript(page.decorate(themed), installed -> {
                if (version != navigation || !current(url)) return;
                if (!"true".equals(installed)) {
                    fail("Не удалось подготовить страницу Пегаса. Повтори попытку.");
                    return;
                }
                view.evaluateJavascript(PegasPage.STATE, result -> {
                    if (version != navigation || !current(url)) return;
                    main.removeCallbacks(timeout);
                    finished(url, result);
                });
            });
        }

        @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            if (request.isForMainFrame() && current(request.getUrl().toString())) {
                fail("Не удалось подключиться к Пегасу. Проверь интернет и повтори попытку.");
            }
        }

        @Override public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse error) {
            if (!request.isForMainFrame() || !current(request.getUrl().toString())) return;
            if (error.getStatusCode() >= 500) fail("На стороне БелГУ возникла ошибка. Попробуй немного позже.");
        }

        @Override public boolean onRenderProcessGone(WebView view, android.webkit.RenderProcessGoneDetail detail) {
            if (view == web && !isDestroyed()) {
                navigation++;
                ready = false;
                failed = true;
                main.removeCallbacks(timeout);
                cancelFileChoice();
                toSave = null;
                page = null;
                web = null;
                dismissTasks();
                ui.destroy();
                view.destroy();
                if (!isFinishing()) ui.error("Android закрыл страницу Пегаса. Открой её ещё раз.");
            }
            return true;
        }

        @Override public void onFormResubmission(WebView view, android.os.Message dontResend,
                                                 android.os.Message resend) {
            dontResend.sendToTarget();
        }
    }

    private void finished(String url, String state) {
        boolean login = PegasLinks.isLogin(url) && ("\"login\"".equals(state) || "\"rejected\"".equals(state));
        if (login && !manual) {
            secure(true);
            if (ui.showingLogin() && !submitted) return;
            loginFlow = true;
            signedIn = false;
            boolean rejected = submitted || "\"rejected\"".equals(state);
            submitted = false;
            toSave = null;
            ui.login(subject, saved, rejected
                    ? "Вход не выполнен. Проверь данные или войди через форму сайта." : "");
            return;
        }
        if ("\"signed\"".equals(state)) {
            signedIn = true;
            if (toSave != null) saveAccount(toSave);
            toSave = null;
            submitted = false;
            manual = false;
            PegasAccountStore.IO.execute(CookieManager.getInstance()::flush);
            if (loginFlow) {
                loginFlow = false;
                web.clearHistory();
                String path = URI.create(url).getPath();
                if ((path.equals("/") || path.equals("/my/") || path.equals("/my/index.php")
                        || (path.equals("/my/courses.php") && !destination.equals(PegasLinks.COURSES)))
                        && !destination.equals(url)) {
                    navigate(destination);
                    return;
                }
            }
        } else if (PegasLinks.isLogin(url)) {
            loginFlow = true;
            if (!login) manual = true;
        }
        secure(PegasLinks.isLogin(url) || submitted);
        showPreparedPage(url);
    }

    private void showPreparedPage(String url) {
        // The script callback confirms the DOM change. Wait for the corresponding
        // rendered frame too, including on reloads initiated inside Moodle.
        watch();
        web.postVisualStateCallback(navigation, new WebView.VisualStateCallback() {
            @Override public void onComplete(long id) {
                if (id != navigation || !current(url)) return;
                main.removeCallbacks(timeout);
                ui.website(pageTitle(url), signedIn && !PegasLinks.isLogin(url));
            }
        });
    }

    private String pageTitle(String url) {
        if (PegasLinks.isLogin(url)) return "Вход на сайте";
        if (PegasLinks.CALENDAR.equals(url)) return "Календарь";
        if (PegasLinks.isTask(url)) return "Задание";
        if (url.startsWith(PegasLinks.COURSES)) return "Мои курсы";
        if (url.startsWith(PegasLinks.SEARCH)) return "Поиск курсов";
        if (url.startsWith(PegasLinks.COURSE) && !subject.isEmpty()) return subject;
        return "Пегас";
    }

    void signInSaved() {
        if (!ui.showingLogin() || !saved) return;
        int version = navigation;
        ui.busy();
        PegasAccountStore.IO.execute(() -> {
            try {
                PegasAccountStore.Account account = store.read();
                if (account == null) throw new IOException("Account missing");
                main.post(() -> {
                    if (!closed() && version == navigation && !failed) signIn(account, false);
                });
            } catch (Exception unavailable) {
                main.post(() -> {
                    if (!closed() && version == navigation) {
                        saved = false;
                        ui.login(subject, false, "Не удалось прочитать сохранённый вход. Введи данные заново.");
                    }
                });
            }
        });
    }

    void signIn(PegasAccountStore.Account account, boolean remember) {
        if (submitted || !current(web.getUrl()) || !PegasLinks.isLogin(web.getUrl())) return;
        hideKeyboard();
        ui.busy();
        int version = navigation;
        watch();
        web.evaluateJavascript(page.prepareLogin, result -> {
            if (version != navigation || closed() || failed) return;
            if (!"true".equals(result) || !PegasLinks.isLogin(web.getUrl())) {
                manualLogin();
                toast("Для входа заполни форму БелГУ.");
                return;
            }
            toSave = remember ? account : null;
            submitted = true;
            try {
                PegasPage.sendToOfficialForm(web, account);
            } catch (RuntimeException unavailable) {
                fail("Форма входа изменилась. Открой её заново.");
            }
        });
    }

    private void saveAccount(PegasAccountStore.Account account) {
        saved = true;
        PegasAccountStore.IO.execute(() -> {
            try {
                store.write(account);
            } catch (Exception unavailable) {
                main.post(() -> {
                    saved = false;
                    if (!closed()) toast("Вход выполнен, но сохранить данные на телефоне не удалось.");
                });
            }
        });
    }

    void manualLogin() {
        if (!PegasLinks.isLogin(web.getUrl())) return;
        main.removeCallbacks(timeout);
        manual = true;
        submitted = false;
        toSave = null;
        loginFlow = true;
        secure(true);
        showPreparedPage(web.getUrl());
    }

    private void watch() {
        main.removeCallbacks(timeout);
        main.postDelayed(timeout, 30000L);
    }

    private boolean closed() {
        return web == null || isDestroyed() || isFinishing();
    }

    private boolean current(String url) {
        return !closed() && !failed && page != null && PegasLinks.isSite(url) && url.equals(web.getUrl());
    }

    private void fail(String notice) {
        if (closed()) return;
        navigation++;
        failed = true;
        main.removeCallbacks(timeout);
        submitted = false;
        toSave = null;
        web.stopLoading();
        ui.error(notice);
    }

    private void navigate(String url) {
        if (!ready || !PegasLinks.isSite(url)) return;
        navigation++;
        retryTarget = url;
        backPending = false;
        failed = false;
        manual = false;
        submitted = false;
        toSave = null;
        hideKeyboard();
        ui.waiting("Открываю Пегас…");
        watch();
        web.loadUrl(url);
    }

    void retry() {
        if (page == null) recreate(); else navigate(PegasLinks.returnPage(retryTarget, destination));
    }

    private void dismissTasks() {
        if (tasks != null) {
            tasks.dismiss();
            tasks = null;
        }
    }

    void showTasks() {
        if (closed() || !signedIn || !web.isShown() || !current(web.getUrl()) || PegasLinks.isLogin(web.getUrl())) return;
        if (tasks != null && tasks.isShowing()) return;
        tasks = new PegasTasks(this, colors, web, page);
        tasks.setOnDismissListener(dialog -> { if (tasks == dialog) tasks = null; });
        tasks.show();
    }

    void openTask(String url) {
        if (signedIn && (PegasLinks.CALENDAR.equals(url) || PegasLinks.isTask(url))) navigate(url);
    }

    private void openSection(String link) {
        destination = link;
        subject = "";
        loginFlow = false;
        navigate(link);
    }

    /** Moodle may be busy rendering. Keep the native menu and Back usable if JS never replies. */
    private void pageControl(String script, ValueCallback<String> reply) {
        int command = ++pageCommand;
        int version = navigation;
        ValueCallback<String> once = result -> {
            if (command != pageCommand || version != navigation || closed()) return;
            pageCommand++;
            reply.onReceiveValue(result);
        };
        Runnable fallback = () -> once.onReceiveValue(null);
        main.postDelayed(fallback, 900L);
        web.evaluateJavascript(script, result -> {
            main.removeCallbacks(fallback);
            once.onReceiveValue(result);
        });
    }

    void menu() {
        if (!ready || closed() || backPending) return;
        String url = web.getUrl();
        if (!web.isShown() || !current(url)) {
            showMenu(0);
            return;
        }
        pageControl(PegasPage.drawers(0), result -> {
            if (current(url)) showMenu("3".equals(result) ? 3 : "2".equals(result) ? 2 : "1".equals(result) ? 1 : 0);
        });
    }

    private void toggleDrawer(int drawer) {
        if (!closed() && web.isShown() && current(web.getUrl())) {
            web.evaluateJavascript(PegasPage.drawers(drawer), null);
        }
    }

    private void showMenu(int drawers) {
        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        if ((drawers & 1) != 0) {
            labels.add("Содержание курса");
            actions.add(() -> toggleDrawer(1));
        }
        if ((drawers & 2) != 0) {
            labels.add("Блоки страницы");
            actions.add(() -> toggleDrawer(2));
        }
        if (signedIn && web.isShown() && current(web.getUrl()) && !PegasLinks.isLogin(web.getUrl())) {
            labels.add("Ближайшие задания");
            actions.add(this::showTasks);
        }
        labels.add("Мои курсы");
        actions.add(() -> openSection(PegasLinks.COURSES));
        labels.add("Найти курс");
        actions.add(() -> openSection(PegasLinks.SEARCH));
        if (web.isShown() && !failed && PegasLinks.isSite(web.getUrl())) {
            labels.add(themed ? "Цвета сайта" : "Тема приложения");
            actions.add(() -> {
                themed = !themed;
                getSharedPreferences("pegas_display", MODE_PRIVATE).edit().putBoolean("themed", themed).apply();
                if (current(web.getUrl())) web.evaluateJavascript(page.decorate(themed), null);
            });
        }
        labels.add(PegasViews.BROWSER);
        actions.add(this::browser);
        if (saved || signedIn || submitted) {
            labels.add(saved ? "Выйти и забыть данные" : "Выйти из Пегаса");
            actions.add(this::forgetDialog);
        }
        labels.add("Вернуться к расписанию");
        actions.add(this::finish);
        ui.choices("Пегас", saved ? "Вход сохранён на этом устройстве." : "",
                labels.toArray(new String[0]), actions.toArray(new Runnable[0]));
    }

    void forgetDialog() {
        ui.choices(saved ? "Выйти и забыть данные?" : "Выйти из Пегаса?",
                saved ? "С телефона будут удалены сохранённые логин и пароль Пегаса. Вход в «Оценки» сохранится."
                        : "При следующем открытии курса потребуется войти заново.",
                new String[]{saved ? "Выйти и удалить" : "Выйти", "Отмена"},
                new Runnable[]{this::forget, () -> {}});
    }

    private void forget() {
        navigation++;
        ready = false;
        failed = true;
        main.removeCallbacks(timeout);
        web.stopLoading();
        submitted = false;
        toSave = null;
        signedIn = false;
        manual = false;
        loginFlow = false;
        saved = false;
        ui.waiting("Выход из Пегаса…");
        PegasAccountStore.IO.execute(() -> {
            try {
                store.clear();
            } catch (Exception unavailable) {
                main.post(() -> {
                    if (!closed()) toast("Не удалось полностью удалить данные. Повтори попытку.");
                });
            }
            main.post(() -> {
                if (!closed()) clearWebsite(this::start);
            });
        });
    }

    private void clearWebsite(Runnable finished) {
        CookieManager cookies = CookieManager.getInstance();
        web.clearHistory();
        if (this instanceof PegasIsolatedActivity) {
            web.clearCache(true);
            WebStorage.getInstance().deleteAllData();
            cookies.removeAllCookies(ignored -> {
                PegasAccountStore.IO.execute(cookies::flush);
                finished.run();
            });
        } else {
            // Android 6–8 shares WebView data with the journal. Only expire
            // the Moodle login for this exact host on these releases.
            cookies.setCookie(PegasLinks.ORIGIN + "/", "MoodleSession=; Path=/; Max-Age=0; Secure; HttpOnly",
                    ignored -> {
                        PegasAccountStore.IO.execute(cookies::flush);
                        finished.run();
                    });
        }
    }

    private boolean externalNavigation(String url, boolean gesture) {
        if (PegasLinks.isSite(url)) return false;
        URI target = PegasLinks.https(url);
        if (gesture && target != null) {
            ui.choices("Перейти на другой сайт?", target.getHost(),
                    new String[]{PegasViews.BROWSER, "Отмена"},
                    new Runnable[]{() -> openExternal(url), () -> {}});
        } else {
            toast("Эта ссылка не открывается внутри Пегаса.");
        }
        return true;
    }

    void browser() {
        openExternal(PegasLinks.returnPage(web != null && web.isShown() ? web.getUrl() : retryTarget, destination));
    }

    void recover() {
        openExternal(PegasLinks.RECOVERY);
    }

    private void openExternal(String link) {
        if (PegasLinks.https(link) == null) return;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)).addCategory(Intent.CATEGORY_BROWSABLE));
        } catch (ActivityNotFoundException unavailable) {
            toast("Не удалось открыть браузер.");
        }
    }

    private void secure(boolean enabled) {
        if (enabled) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus != null) {
            InputMethodManager keyboard = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            keyboard.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            focus.clearFocus();
        }
    }

    @Override public void onBackPressed() {
        if (closed() || !web.isShown() || !current(web.getUrl())) {
            if (web != null && !failed && signedIn && !submitted && web.canGoBack()) web.goBack();
            else finish();
            return;
        }
        if (backPending) return;
        backPending = true;
        pageControl(PegasPage.CLOSE_DRAWER, result -> {
            backPending = false;
            if ("true".equals(result)) return;
            if (result != null && web.canGoBack()) web.goBack(); else finish();
        });
    }

    private void cancelFileChoice() {
        if (fileResult != null) fileResult.onReceiveValue(null);
        fileResult = null;
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_FILE || fileResult == null) return;
        ArrayList<Uri> files = new ArrayList<>();
        if (data != null && resultCode == RESULT_OK && !closed() && signedIn && PegasLinks.isSite(web.getUrl())) {
            if (data.getClipData() != null) {
                for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                    Uri item = data.getClipData().getItemAt(i).getUri();
                    if (item != null && "content".equals(item.getScheme())) files.add(item);
                }
            } else if (data.getData() != null && "content".equals(data.getData().getScheme())) {
                files.add(data.getData());
            }
        }
        fileResult.onReceiveValue(files.isEmpty() ? null : files.toArray(new Uri[0]));
        fileResult = null;
    }

    @Override protected void onDestroy() {
        dismissTasks();
        main.removeCallbacksAndMessages(null);
        cancelFileChoice();
        toSave = null;
        if (web != null) {
            web.stopLoading();
            ui.destroy();
            if (!saved && ready && isFinishing()) clearWebsite(() -> {});
            web.setWebChromeClient(null);
            web.setWebViewClient(null);
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
