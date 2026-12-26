// Set this once per document so that changing colours preserves pinch zoom.
var viewport = document.querySelector('meta[name=viewport]');
if (!viewport) {
    viewport = document.createElement('meta');
    viewport.name = 'viewport';
    document.head.appendChild(viewport);
}
viewport.content = 'width=device-width, initial-scale=0.90, minimum-scale=0.90, user-scalable=yes';

// The optional sign-in promotion may be inserted after the course has loaded.
// Only inspect notification containers. Never match course titles or lesson text.
var notices = '.alert-info,.alert-dismissible,.notification,.login-identityprovider,' +
    '[data-region="notification"],.login-instructions,.auth-max-promo';
function hideSignInPromo(el) {
    if (el.closest('.activity-item,.course-section,.que,form#login,.alert-danger')) return;
    var text = (el.textContent || '').replace(/\s+/g, ' ');
    if (text.length <= 640 && /(?:^|[^a-zа-яё])(?:max|мах|макс)(?=$|[^a-zа-яё])/i.test(text)
            && /вход|войти|авторизац|привяз[каы]|sign in|log in/i.test(text)) {
        el.setAttribute('data-belgu-hide-login-promo', '');
    }
}
function checkNotice(node) {
    if (node.nodeType !== 1) return;
    var parent = node.closest(notices);
    if (parent) hideSignInPromo(parent);
    var list = node.querySelectorAll(notices);
    for (var i = 0; i < list.length; i++) hideSignInPromo(list[i]);
}
checkNotice(document.documentElement);
new MutationObserver(function (changes) {
    changes.forEach(function (change) {
        for (var i = 0; i < change.addedNodes.length; i++) {
            var child = change.addedNodes[i];
            if (child.nodeType === 1) checkNotice(child);
            else if (child.nodeType === 3 && change.target.nodeType === 1) {
                var notice = change.target.closest(notices);
                if (notice) hideSignInPromo(notice);
            }
        }
    });
}).observe(document.documentElement, {subtree:true, childList:true});
