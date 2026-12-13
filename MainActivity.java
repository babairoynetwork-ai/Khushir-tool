package com.khushirghar.app;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import androidx.browser.customtabs.CustomTabsIntent;
import android.webkit.ConsoleMessage;
import android.webkit.DownloadListener;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private WebView webView;
    private ValueCallback<Uri[]> filePathCallback;
    private static final int FILE_REQ = 1001;

    // বড় ফাইল (MP4) টুকরো টুকরো করে সেভ করার জন্য
    private OutputStream chunkOut;
    private Uri chunkUri;
    private File chunkFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // স্ট্যাটাস বার/নেভিগেশন বারের নিচে যেন পেজ ঢাকা না পড়ে
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFFFFFFFF);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        webView = new WebView(this);
        root.addView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);
        if (Build.VERSION.SDK_INT >= 23) {
            root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        webView.addJavascriptInterface(new Bridge(), "AndroidBridge");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleUrl(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleUrl(Uri.parse(url));
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView wv, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (filePathCallback != null) filePathCallback.onReceiveValue(null);
                filePathCallback = cb;
                try {
                    startActivityForResult(params.createIntent(), FILE_REQ);
                } catch (Exception e) {
                    filePathCallback = null;
                    return false;
                }
                return true;
            }

            @Override
            public void onPermissionRequest(PermissionRequest request) {
                request.deny();
            }

            @Override
            public boolean onConsoleMessage(ConsoleMessage m) {
                return true;
            }
        });

        webView.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String ua, String cd, String mime, long len) {
                String name = URLUtil.guessFileName(url, cd, mime);
                if (url.startsWith("blob:")) {
                    saveBlob(url, name, mime);
                } else {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                    } catch (Exception e) {
                        toast("ডাউনলোড করা যায়নি");
                    }
                }
            }
        });

        webView.loadUrl("file:///android_asset/site/index.html");
    }

    /** শুধু Google সাইন-ইন লাগে এমন লিংক (Flow) বাইরের ব্রাউজারে; বাকি সব অ্যাপের ভেতরেই। */
    private boolean handleUrl(Uri uri) {
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase();
        if (host.equals("labs.google") || host.endsWith(".labs.google")
                || host.equals("accounts.google.com")) {
            openExternal(uri.toString());
            return true;
        }
        return false;
    }

    /** Chrome Custom Tab: অ্যাপের ভেতরেই একটা ব্রাউজার-পেজ হিসেবে খোলে (Google সাইন-ইন চলে)। */
    private void openExternal(String url) {
        try {
            CustomTabsIntent tab = new CustomTabsIntent.Builder()
                    .setShowTitle(true)
                    .setToolbarColor(0xFF188038)
                    .build();
            tab.launchUrl(this, Uri.parse(url));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Exception e2) {
                toast("ব্রাউজার খোলা যায়নি");
            }
        }
    }

    private void toast(String msg) {
        runOnUiThread(() -> Toast.makeText(this, msg, Toast.LENGTH_LONG).show());
    }

    /** blob: ফাইল JS দিয়ে পড়ে টুকরো টুকরো করে Android-এ পাঠায়। */
    private void saveBlob(String blobUrl, String name, String mime) {
        String safeName = name.replace("'", "").replace("\\", "");
        String js = "(async()=>{try{"
                + "const r=await fetch('" + blobUrl + "');const b=await r.blob();"
                + "AndroidBridge.beginFile('" + safeName + "','" + (mime == null ? "" : mime) + "');"
                + "const C=1024*512;"
                + "for(let o=0;o<b.size;o+=C){"
                + "const d=await new Promise(res=>{const f=new FileReader();f.onload=()=>res(f.result.split(',')[1]);f.readAsDataURL(b.slice(o,o+C));});"
                + "AndroidBridge.appendChunk(d);}"
                + "AndroidBridge.endFile();"
                + "}catch(e){AndroidBridge.failFile(String(e));}})();";
        webView.evaluateJavascript(js, null);
    }

    private class Bridge {
        @JavascriptInterface
        public void openExternal(String url) {
            runOnUiThread(() -> MainActivity.this.openExternal(url));
        }

        @JavascriptInterface
        public void beginFile(String name, String mime) {
            try {
                if (name == null || name.isEmpty()) name = "file";
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues v = new ContentValues();
                    v.put(MediaStore.Downloads.DISPLAY_NAME, name);
                    if (mime != null && !mime.isEmpty()) v.put(MediaStore.Downloads.MIME_TYPE, mime);
                    v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                    ContentResolver r = getContentResolver();
                    chunkUri = r.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                    chunkOut = r.openOutputStream(chunkUri);
                } else {
                    File dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                    chunkFile = new File(dir, name);
                    chunkOut = new FileOutputStream(chunkFile);
                }
            } catch (Exception e) {
                chunkOut = null;
                toast("সেভ করা যায়নি");
            }
        }

        @JavascriptInterface
        public void appendChunk(String b64) {
            try {
                if (chunkOut != null) chunkOut.write(Base64.decode(b64, Base64.DEFAULT));
            } catch (Exception e) {
                toast("সেভ করা যায়নি");
            }
        }

        @JavascriptInterface
        public void endFile() {
            try {
                if (chunkOut != null) chunkOut.close();
                chunkOut = null;
                toast(Build.VERSION.SDK_INT >= 29
                        ? "Downloads ফোল্ডারে সেভ হয়েছে ✅"
                        : "সেভ হয়েছে: " + chunkFile.getAbsolutePath());
            } catch (Exception e) {
                toast("সেভ করা যায়নি");
            }
        }

        @JavascriptInterface
        public void failFile(String err) {
            toast("ডাউনলোড ব্যর্থ");
        }

        @JavascriptInterface
        public String saveFile(String name, String text) {
            beginFile(name, "text/plain");
            if (chunkOut == null) return "সেভ করা যায়নি — 'কপি করুন' বাটন ব্যবহার করুন।";
            try {
                chunkOut.write(text.getBytes(StandardCharsets.UTF_8));
                chunkOut.close();
                chunkOut = null;
                return Build.VERSION.SDK_INT >= 29
                        ? "Downloads ফোল্ডারে সেভ হয়েছে: " + name
                        : "সেভ হয়েছে: " + chunkFile.getAbsolutePath();
            } catch (Exception e) {
                return "সেভ করা যায়নি — 'কপি করুন' বাটন ব্যবহার করুন।";
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == FILE_REQ && filePathCallback != null) {
            Uri[] res = null;
            if (resultCode == RESULT_OK && data != null) {
                res = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
            }
            filePathCallback.onReceiveValue(res);
            filePathCallback = null;
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
