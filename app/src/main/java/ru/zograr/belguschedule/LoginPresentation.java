package ru.zograr.belguschedule;

import android.net.Uri;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;

import java.io.ByteArrayInputStream;

final class LoginPresentation {
    private LoginPresentation() {}

    // Both Moodle sites load this separate script solely to insert an extra
    // sign-in link. Leave all page navigation, forms and session requests alone.
    static WebResourceResponse optionalButton(WebResourceRequest request) {
        if (request.isForMainFrame() || !"GET".equals(request.getMethod())) return null;
        Uri url = request.getUrl();
        if (!"/auth/max/loginbutton.js".equals(url.getEncodedPath()) || !"https".equals(url.getScheme())) return null;
        String host = url.getEncodedAuthority();
        if (!"pegas.bsuedu.ru".equals(host) && !"dekanat.bsuedu.ru".equals(host)) return null;
        return new WebResourceResponse("application/javascript", "UTF-8", new ByteArrayInputStream(new byte[0]));
    }
}
