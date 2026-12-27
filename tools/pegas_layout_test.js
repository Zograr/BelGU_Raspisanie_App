// Run against the same assets in a browser and in the offline Android WebView probe.
(async function () {
    const wait = () => new Promise(resolve => setTimeout(resolve, 20));
    const checks = [];
    function check(ok, label) { checks.push([!!ok, label]); }
    const root = document.createElement('div');
    document.body.appendChild(root);
    root.innerHTML = '<div id="test-content"><p class="alert-info">Срок сдачи изменён</p>' +
        '<div class="course-section"><p class="alert-info">Лекция. Вход через MAX</p></div>' +
        '<div class="alert-danger">Ошибка входа через MAX</div></div>' +
        '<a id="auth-max-login">Войти через MAX</a><p class="alert-info" id="promo">Доступен вход через MAX</p>' +
        '<div class="modal-backdrop hide" data-region="modal-backdrop"></div>';
    const shade = root.querySelector('.modal-backdrop');
    const shown = el => el.getClientRects().length > 0 && getComputedStyle(el).visibility !== 'hidden';
    let dismissals = 0, enrollments = 0;
    function dialog(label, open = true) {
        const panel = document.createElement('div');
        panel.className = 'modal hide';
        panel.dataset.region = 'modal-container';
        panel.innerHTML = '<div data-region="modal" role="dialog"><div class="modal-content">' +
            '<h5 data-region="title" class="modal-title"></h5><button data-action="hide">Закрыть</button>' +
            '<div class="modal-body"><button class="connect">Включить</button></div></div></div>';
        panel.querySelector('h5').textContent = label;
        panel.querySelector('.connect').onclick = () => enrollments++;
        panel.querySelector('[data-action=hide]').onclick = () => {
            dismissals++;
            panel.className = 'modal hide';
            panel.setAttribute('aria-hidden', 'true');
            if (!root.querySelector('.modal.show')) {
                shade.className = 'modal-backdrop hide';
                document.body.classList.remove('modal-open');
                root.querySelector('#test-content').removeAttribute('aria-hidden');
            }
        };
        root.appendChild(panel);
        if (open) show(panel);
        return panel;
    }
    function show(panel) {
        shade.className = 'modal-backdrop show';
        panel.className = 'modal show';
        panel.removeAttribute('aria-hidden');
        document.body.classList.add('modal-open');
        root.querySelector('#test-content').setAttribute('aria-hidden', 'true');
    }
    const title = 'Вход через мессенджер MAX';
    const prompt = dialog(title);
    await Promise.resolve();
    check(!shown(prompt), 'hide before the next paint');
    await wait();
    check(!shown(prompt) && dismissals === 1, 'dismiss with the actual close action');
    check(!shown(shade) && !document.body.classList.contains('modal-open'), 'release backdrop and scroll');
    check(!root.querySelector('#test-content').hasAttribute('aria-hidden'), 'return accessibility to content');
    check(!shown(root.querySelector('#promo')) && !shown(root.querySelector('#auth-max-login')), 'login promotions');
    check([...root.querySelectorAll('#test-content .alert-info,.alert-danger')].every(shown), 'preserve content and errors');
    show(prompt);
    await wait();
    check(!shown(prompt) && dismissals === 2, 'same modal shown again');
    const pending = dialog('Вход через мессенджер МАХ', false);
    await wait();
    show(pending);
    await wait();
    check(!shown(pending) && !shown(shade), 'attach hidden first');
    const late = dialog('Загрузка…');
    await wait();
    late.querySelector('h5').firstChild.data = 'Вход через мессенджер\u00a0MAX';
    await wait();
    check(!shown(late) && !shown(shade), 'title populated in a text node');
    const ordinary = dialog('Отправить работу?');
    await wait();
    check(shown(ordinary) && shown(shade), 'ordinary dialog still functional');
    const other = dialog('Sign in with MAX');
    await wait();
    check(!shown(other) && shown(ordinary) && shown(shade) && document.body.classList.contains('modal-open'),
        'keep backdrop for other dialog');
    ordinary.querySelector('[data-action=hide]').click();
    const aria = dialog('Вход через мессенджер MAX');
    const heading = aria.querySelector('h5');
    heading.removeAttribute('class');
    heading.removeAttribute('data-region');
    heading.id = 'max-proposal-heading';
    aria.querySelector('[role=dialog]').setAttribute('aria-labelledby', heading.id);
    await wait();
    check(!shown(aria) && !shown(shade), 'use accessible dialog title');
    if (shown(aria)) aria.querySelector('[data-action=hide]').click();
    const normal = document.createElement('p');
    normal.className = 'alert-info';
    normal.textContent = 'Параметры входных данных. Макс. размер файла 20 МБ.';
    root.appendChild(normal);
    await wait();
    check(shown(normal), 'do not hide ordinary file or course instructions');
    const linkOnly = document.createElement('div');
    linkOnly.className = 'login-identityprovider';
    linkOnly.innerHTML = '<a href="/auth/max/index.php">Войти через MAX</a>';
    root.appendChild(linkOnly);
    await wait();
    check(!shown(linkOnly), 'login link container');
    const drawer = document.createElement('aside');
    drawer.className = 'drawer drawer-left show';
    drawer.innerHTML = '<div class="drawerheader"><button data-action="closedrawer">Закрыть панель</button></div>' +
        '<button class="open-course">Открыть материал</button>';
    let panelActions = 0;
    drawer.querySelector('button').onclick = () => { panelActions++; drawer.classList.remove('show'); };
    drawer.querySelector('.open-course').onclick = () => enrollments++;
    root.appendChild(drawer);
    const back = () => !document.dispatchEvent(new Event('belgu-pegas-back', {cancelable: true}));
    check(back() && panelActions === 1 && !drawer.classList.contains('show'), 'back closes the visible drawer first');
    check(!back() && panelActions === 1, 'closed drawers do not consume back');
    drawer.classList.add('show');
    drawer.setAttribute('aria-hidden', 'true');
    check(!back() && panelActions === 1, 'never act on a hidden drawer');
    drawer.removeAttribute('aria-hidden');
    drawer.className = 'drawer drawer-right show';
    check(back() && panelActions === 2, 'back closes the blocks drawer too');
    const reused = root.querySelector('#promo');
    reused.textContent = 'Преподаватель перенёс пару';
    await wait();
    check(shown(reused), 'show ordinary message after node reuse');
    check(enrollments === 0, 'never click a positive action');
    if (CSS.supports('scale', '0.96') && matchMedia('(prefers-reduced-motion: no-preference)').matches) {
        const button = document.createElement('button');
        button.className = 'btn';
        button.style.transform = 'translateX(2px)';
        root.appendChild(button);
        check(getComputedStyle(button).transitionProperty.includes('scale') &&
            getComputedStyle(button).transform !== 'none', 'button feedback keeps page transforms');
        button.disabled = true;
        check(!getComputedStyle(button).transitionProperty.includes('scale'), 'disabled controls skip feedback');
    }
    const now = 1800000000;
    const task = {timesort: now + 90, name: 'Отчёт', eventtype: 'due', modulename: 'assign',
        course: {fullname: 'Базы данных'}, url: 'https://pegas.bsuedu.ru/mod/assign/view.php?id=73'};
    const earlier = {...task, timesort: now + 5, name: 'Вопросы', modulename: 'quiz',
        eventtype: 'close', url: '/mod/quiz/view.php?id=8'};
    const response = {events: [task, {...task}, earlier, {...task, timesort: now - 60},
        {...task, timesort: now + 31 * 86400}, {...task, eventtype: 'open', timesort: now + 1},
        {...task, url: 'https://other.invalid/mod/assign/view.php?id=8', name: 'Внешняя ссылка'},
        {...task, url: '/mod/quiz/attempt.php?id=22', name: 'Попытка'},
        {...task, timesort: now + 12, eventtype: 'course', modulename: '', name: 'Объявление'}]};
    const items = belguDeadlines(response, now);
    check(items.length === 4 && items[0].name === 'Вопросы', 'upcoming deadlines sorted and deduplicated');
    check(items[0].url === 'https://pegas.bsuedu.ru/mod/quiz/view.php?id=8', 'relative quiz view link');
    check(items.filter(x => !x.url).length === 2, 'no unsafe links or quiz attempts');
    check(items[1].course === 'Базы данных', 'deadline shows course');
    check(belguDeadlines({events: []}, now).length === 0, 'valid empty calendar');
    check(belguDeadlines({error: true}, now) === null, 'calendar failure is not an empty calendar');
    check(belguDeadlines({events: [{...task, activityname: 'Тема 5', name: 'Задание должно быть сдано',
        description: 'private', action: {url: '/mod/assign/view.php?id=73&action=submit'}}]}, now)[0].name === 'Тема 5',
        'prefer activity name and discard unrelated fields');
    root.remove();
    document.documentElement.dataset.pegasChecks = JSON.stringify(checks);
    const out = document.getElementById('result');
    if (out) out.textContent = checks.map(([ok, label]) => (ok ? 'PASS ' : 'FAIL ') + label).join('\n');
})().catch(error => {
    document.documentElement.dataset.pegasChecks = JSON.stringify([[false, String(error)]]);
});
