/*
 * SpotOn small dialogs.
 *
 * 1. window.alert(message) now shows a small toast in the corner.
 * 2. uiConfirm(message, options) shows a small confirm box and returns a Promise.
 * 3. uiConfirmForm(form, message) is for <form onsubmit="return uiConfirmForm(this, '...')">.
 */
(function () {
    if (window.spotOnToast) {
        return;
    }

    var style = document.createElement('style');
    style.textContent = [
        '.so-toast-host{position:fixed;right:18px;bottom:18px;z-index:2147483000;display:flex;flex-direction:column;gap:10px;align-items:flex-end;pointer-events:none;}',
        '.so-toast{pointer-events:auto;display:flex;gap:10px;align-items:flex-start;min-width:230px;max-width:360px;background:#fff;color:#1f2937;border-radius:10px;box-shadow:0 10px 30px rgba(15,23,42,.18);padding:11px 12px;font:14px/1.45 system-ui,-apple-system,"Segoe UI",Roboto,Arial,sans-serif;border-left:4px solid #3b82f6;opacity:0;transform:translateX(16px);transition:opacity .18s ease,transform .18s ease;}',
        '.so-toast.show{opacity:1;transform:none;}',
        '.so-toast.hide{opacity:0;transform:translateX(16px);}',
        '.so-toast-icon{flex:0 0 auto;width:22px;height:22px;border-radius:50%;display:flex;align-items:center;justify-content:center;font-size:12px;font-weight:700;color:#fff;background:#3b82f6;margin-top:1px;}',
        '.so-toast-msg{flex:1;white-space:pre-line;word-break:break-word;}',
        '.so-toast-close{border:0;background:transparent;color:#9ca3af;font-size:16px;line-height:1;cursor:pointer;padding:0 2px;}',
        '.so-toast-close:hover{color:#4b5563;}',
        '.so-toast.success{border-left-color:#16a34a;}',
        '.so-toast.success .so-toast-icon{background:#16a34a;}',
        '.so-toast.error{border-left-color:#dc2626;}',
        '.so-toast.error .so-toast-icon{background:#dc2626;}',
        '.so-toast.warning{border-left-color:#f59e0b;}',
        '.so-toast.warning .so-toast-icon{background:#f59e0b;}',
        '.so-overlay{position:fixed;inset:0;background:rgba(15,23,42,.45);z-index:2147483001;display:flex;align-items:center;justify-content:center;padding:16px;}',
        '.so-dialog{width:100%;max-width:360px;background:#fff;border-radius:12px;box-shadow:0 20px 50px rgba(15,23,42,.25);padding:18px;font:14px/1.5 system-ui,-apple-system,"Segoe UI",Roboto,Arial,sans-serif;color:#111827;}',
        '.so-dialog h6{margin:0 0 6px;font-size:15px;font-weight:700;}',
        '.so-dialog p{margin:0;color:#4b5563;white-space:pre-line;}',
        '.so-dialog-actions{display:flex;justify-content:flex-end;gap:8px;margin-top:16px;}',
        '.so-btn{border:0;border-radius:8px;padding:8px 14px;font-size:13px;font-weight:600;cursor:pointer;}',
        '.so-btn.cancel{background:#f1f5f9;color:#334155;}',
        '.so-btn.ok{background:#2563eb;color:#fff;}',
        '.so-btn.ok.danger{background:#dc2626;}',
        '@media(max-width:480px){.so-toast-host{left:12px;right:12px;bottom:12px;align-items:stretch;}.so-toast{max-width:none;}}'
    ].join('');
    document.head.appendChild(style);

    var host = null;

    function getHost() {
        if (!host) {
            host = document.createElement('div');
            host.className = 'so-toast-host';
            host.setAttribute('aria-live', 'polite');
            document.body.appendChild(host);
        }
        return host;
    }

    function kindOf(text) {
        var m = String(text || '').toLowerCase();
        if (/(error|fail|invalid|cannot|can not|unable|could not|not found|denied|expired|wrong)/.test(m)) {
            return 'error';
        }
        if (/(success|successful|saved|updated|added|deleted|removed|sent|awarded|applied|confirmed|completed|marked|refund)/.test(m)) {
            return 'success';
        }
        if (/(are you sure|please|select|enter|must)/.test(m)) {
            return 'warning';
        }
        return 'info';
    }

    function iconOf(kind) {
        if (kind === 'success') return '\u2713';
        if (kind === 'error') return '\u2715';
        if (kind === 'warning') return '!';
        return 'i';
    }

    window.spotOnToast = function (message, type) {
        var text = message == null ? '' : String(message);
        var kind = type || kindOf(text);

        var box = document.createElement('div');
        box.className = 'so-toast ' + kind;

        var icon = document.createElement('span');
        icon.className = 'so-toast-icon';
        icon.textContent = iconOf(kind);

        var body = document.createElement('div');
        body.className = 'so-toast-msg';
        body.textContent = text;

        var close = document.createElement('button');
        close.type = 'button';
        close.className = 'so-toast-close';
        close.setAttribute('aria-label', 'Close');
        close.textContent = '\u00d7';
        close.onclick = remove;

        box.appendChild(icon);
        box.appendChild(body);
        box.appendChild(close);

        var boxHost = getHost();
        boxHost.appendChild(box);
        while (boxHost.children.length > 4) {
            boxHost.removeChild(boxHost.firstChild);
        }

        requestAnimationFrame(function () {
            box.classList.add('show');
        });

        var timer = setTimeout(remove, kind === 'error' ? 6000 : 4000);

        function remove() {
            clearTimeout(timer);
            box.classList.remove('show');
            box.classList.add('hide');
            setTimeout(function () {
                if (box.parentNode) {
                    box.parentNode.removeChild(box);
                }
            }, 200);
        }

        return box;
    };

    // Replace the browser pop-up with the small toast.
    window.alert = function (message) {
        window.spotOnToast(message);
    };
    window.uiAlert = window.spotOnToast;

    window.uiConfirm = function (message, options) {
        options = options || {};
        return new Promise(function (resolve) {
            var overlay = document.createElement('div');
            overlay.className = 'so-overlay';

            var dialog = document.createElement('div');
            dialog.className = 'so-dialog';
            dialog.setAttribute('role', 'dialog');
            dialog.setAttribute('aria-modal', 'true');

            var title = document.createElement('h6');
            title.textContent = options.title || 'Please confirm';

            var text = document.createElement('p');
            text.textContent = message == null ? '' : String(message);

            var actions = document.createElement('div');
            actions.className = 'so-dialog-actions';

            var cancel = document.createElement('button');
            cancel.type = 'button';
            cancel.className = 'so-btn cancel';
            cancel.textContent = options.cancelText || 'Cancel';

            var ok = document.createElement('button');
            ok.type = 'button';
            ok.className = 'so-btn ok' + (options.danger ? ' danger' : '');
            ok.textContent = options.okText || 'Yes';

            actions.appendChild(cancel);
            actions.appendChild(ok);
            dialog.appendChild(title);
            dialog.appendChild(text);
            dialog.appendChild(actions);
            overlay.appendChild(dialog);
            document.body.appendChild(overlay);
            ok.focus();

            function finish(result) {
                document.removeEventListener('keydown', onKey);
                if (overlay.parentNode) {
                    overlay.parentNode.removeChild(overlay);
                }
                resolve(result);
            }

            function onKey(event) {
                if (event.key === 'Escape') finish(false);
                if (event.key === 'Enter') finish(true);
            }

            ok.onclick = function () { finish(true); };
            cancel.onclick = function () { finish(false); };
            overlay.onclick = function (event) {
                if (event.target === overlay) finish(false);
            };
            document.addEventListener('keydown', onKey);
        });
    };

    window.uiConfirmForm = function (form, message, options) {
        window.uiConfirm(message, options).then(function (ok) {
            if (ok && form) {
                form.submit();
            }
        });
        return false;
    };
})();
