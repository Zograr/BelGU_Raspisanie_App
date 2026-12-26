// Set this once per document so that changing colours preserves pinch zoom.
var viewport = document.querySelector('meta[name=viewport]');
if (!viewport) {
    viewport = document.createElement('meta');
    viewport.name = 'viewport';
    document.head.appendChild(viewport);
}
viewport.content = 'width=device-width, initial-scale=0.90, minimum-scale=0.90, user-scalable=yes';

// Moodle attaches the account-linking dialog before showing it and may reuse it.
// Use its close action to release the focus trap, backdrop and scroll lock.
var notices = '.alert-info,.alert-dismissible,.notification,.login-identityprovider,' +
    '[data-region="notification"],.login-instructions,.auth-max-promo';
var modalRoot = '[data-region="modal-container"],.modal,dialog,.moodle-dialogue-base';
var dialogs = modalRoot + ',[role="dialog"],[role="alertdialog"]';
var titleSelector = '[data-region="title"],.modal-title,.modal-header h1,.modal-header h2,' +
    '.modal-header h3,.modal-header h4,.modal-header h5,.moodle-dialogue-hd,[role="heading"]';
var promoAttr = 'data-belgu-hide-login-promo';
var closing = new WeakSet();

function isSignInPromo(text) {
    text = text.replace(/[\u200b-\u200f\ufeff]/g, '').replace(/\s+/g, ' ').trim();
    return text.length <= 640 && /(?:^|[^a-zа-яё])(?:[мm][аa][хx]|макс)(?=$|[^a-zа-яё])/i.test(text)
        && /(?:^|[^а-яё])вход(?:а|е|ом|у)?(?=$|[^а-яё])|войти|авторизац|привяз(?:ать|к)|sign[ -]?in|log[ -]?in|link your account/i.test(text);
}

function markPromo(element, hide) {
    if (hide) element.setAttribute(promoAttr, '');
    else element.removeAttribute(promoAttr);
}

function checkNotice(el) {
    if (el.closest('.activity-item,.course-section,.que,form#login,.alert-danger')) return;
    markPromo(el, isSignInPromo(el.textContent || ''));
}

function updateModal(el) {
    var title = el.querySelector(titleSelector);
    var role = el.querySelector('[role="dialog"],[role="alertdialog"]') || el;
    var labelledBy = role.getAttribute('aria-labelledby') || el.getAttribute('aria-labelledby');
    if (!title && labelledBy) title = document.getElementById(labelledBy.split(/\s+/)[0]);
    var label = title ? title.textContent : role.getAttribute('aria-label') || el.getAttribute('aria-label');
    var matches = isSignInPromo(label || '');
    if (!matches && !el.hasAttribute(promoAttr)) return;
    markPromo(el, matches);
    var open = !el.hidden && !el.classList.contains('hide') && el.getAttribute('aria-hidden') !== 'true'
        && (el.classList.contains('show') || el.classList.contains('in') || el.hasAttribute('open')
            || el.style.display === 'block' || el.matches('[role="dialog"],[role="alertdialog"]'));
    if (!matches || !open) {
        closing.delete(el);
        return;
    }
    if (closing.has(el)) return;
    var close = el.querySelector('[data-action="hide"],[data-dismiss="modal"],[data-bs-dismiss="modal"],' +
        '.modal-header button.close,.modal-header .btn-close,button[aria-label="Закрыть"],button[aria-label="Close"]');
    if (close) {
        closing.add(el);
        close.click();
    } else if (el.tagName === 'DIALOG' && el.open) {
        el.close();
    }
}

function inspect(node) {
    var el = node.nodeType === 1 ? node : node.parentElement;
    if (!el) return;
    var modal = el.closest(modalRoot) || el.closest(dialogs);
    if (modal) updateModal(modal);
    var notice = el.closest(notices);
    if (notice) checkNotice(notice);
    if (node.nodeType !== 1 || !el.firstElementChild) return;
    var list = el.querySelectorAll(notices + ',' + dialogs);
    for (var i = 0; i < list.length; i++) {
        var item = list[i];
        if (item.matches(notices)) checkNotice(item);
        else if (!item.parentElement.closest(modalRoot)) updateModal(item);
    }
}

inspect(document.documentElement);
new MutationObserver(function (changes) {
    changes.forEach(function (change) {
        if (change.type === 'attributes') {
            if (change.target.matches(dialogs)) {
                updateModal(change.target.closest(modalRoot) || change.target);
            }
        } else if (change.type === 'characterData' || !change.addedNodes.length) {
            var parent = change.target.nodeType === 1 ? change.target : change.target.parentElement;
            if (parent && parent.closest(notices + ',' + dialogs)) inspect(change.target);
        } else {
            for (var i = 0; i < change.addedNodes.length; i++) inspect(change.addedNodes[i]);
        }
    });
}).observe(document.documentElement, {
    subtree: true, childList: true, characterData: true,
    attributeFilter: ['class', 'role', 'open', 'aria-hidden', 'aria-label', 'aria-labelledby', 'hidden']
});

// Use Moodle's own close control so the menu restores focus and scroll itself.
document.addEventListener('belgu-pegas-back', function (event) {
    var panels = document.querySelectorAll('.drawer.show:not([hidden]):not([aria-hidden="true"])');
    for (var i = panels.length - 1; i >= 0; i--) {
        var close = panels[i].querySelector('.drawerheader button[data-action="closedrawer"]:not([disabled])');
        if (!close || !panels[i].getClientRects().length || getComputedStyle(panels[i]).visibility === 'hidden') continue;
        close.click();
        event.preventDefault();
        return;
    }
});
