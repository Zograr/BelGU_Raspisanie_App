// Called inside the signed-in Moodle page. Return only the fields needed by the list.
function belguDeadlines(response, now) {
    if (!response || !Array.isArray(response.events)) return null;
    var origin = 'https://pegas.bsuedu.ru';
    var end = now + 30 * 86400;
    var seen = Object.create(null), result = [];
    function clean(text) {
        if (typeof text !== 'string') return '';
        return text.replace(/<[^>]*>/g, ' ').replace(/&nbsp;/gi, ' ').replace(/&amp;/gi, '&')
            .replace(/&quot;/gi, '"').replace(/&#0?39;/g, "'").replace(/\s+/g, ' ').trim().slice(0, 240);
    }
    function activityLink(url) {
        if (typeof url !== 'string') return '';
        if (url.charAt(0) === '/') url = origin + url;
        return url.indexOf(origin + '/') === 0 &&
            /^\/mod\/(?:assign|quiz|workshop|lesson|choice|feedback|forum|data|h5pactivity|scorm)\/view\.php\?id=[1-9]\d{0,9}$/.test(url.slice(origin.length))
            ? url : '';
    }
    response.events.forEach(function (event) {
        if (!event || !/^(?:assign|quiz|workshop|lesson|choice|feedback|forum|data|h5pactivity|scorm)$/.test(event.modulename)) return;
        var type = String(event.eventtype || '').toLowerCase();
        if (/(?:open|start|available|grading|extension|override|reminder)/.test(type)) return;
        var time = Number(event.timesort || event.timestart);
        if (!isFinite(time) || time < now || time > end) return;
        var title = clean(event.activityname) || clean(event.name);
        if (!title) return;
        var course = clean(event.course && (event.course.fullname || event.course.shortname));
        var url = activityLink(event.url) || activityLink(event.action && event.action.url);
        var key = time + '/' + (url || course + '/' + title);
        if (seen[key]) return;
        seen[key] = true;
        result.push({name: title, course: course, url: url, time: time});
    });
    result.sort(function (a, b) { return a.time - b.time; });
    return result;
}

function belguReadDeadlines(now, finish) {
    if (typeof window.require !== 'function') { finish(null); return; }
    var end = now + 30 * 86400;
    function done(response) { finish(belguDeadlines(response, now)); }
    function failed() { finish(null); }
    // Moodle's AJAX module supplies the existing session itself. Never export session keys.
    window.require(['core/ajax'], function (ajax) {
        try {
            var args = {timesortfrom: now, timesortto: end, limitnum: 100};
            ajax.call([{methodname: 'core_calendar_get_action_events_by_timesort', args: args}])[0].then(done, failed);
        } catch (e) { failed(); }
    }, failed);
}
