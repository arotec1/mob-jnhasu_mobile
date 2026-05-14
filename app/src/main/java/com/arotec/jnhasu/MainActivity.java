package com.arotec.jnhasu;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebBackForwardList;
import android.webkit.WebChromeClient;
import android.webkit.JsResult;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;
import android.widget.Toast;

import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

public class MainActivity extends AppCompatActivity {

    private WebView mWebView;
    private TextView errorView;
    private GmsBarcodeScanner scanner;

    // 사용 URL
//    private final String HOME_URL = "http://121.154.77.80/mujuMob/"; //무주
//    private final String HOME_URL = "http://14.46.72.189/mujuMob/"; //의성
    private final String HOME_URL = "http://112.185.134.95/mujuMob/"; //가조
//    private final String HOME_URL = "http://58.150.148.250/mujuMob/"; //정동진

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        errorView = findViewById(R.id.net_error_view);
        mWebView = findViewById(R.id.activity_main_webview);

        // QR 초기화
        GmsBarcodeScannerOptions options = new GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build();
        scanner = GmsBarcodeScanning.getClient(this, options);

        WebSettings webSettings = mWebView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setAllowFileAccess(true);
        webSettings.setAllowContentAccess(true);

        mWebView.setWebViewClient(new WebViewClient() {

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return false;
            }

            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                super.onReceivedError(view, errorCode, description, failingUrl);
                mWebView.setVisibility(View.GONE);
                errorView.setVisibility(View.VISIBLE);
            }
        });

        mWebView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onJsAlert(WebView view, String url, String message, JsResult result) {
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
                result.confirm();
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView view, String url, String message, JsResult result) {
                new AlertDialog.Builder(MainActivity.this)
                        .setMessage(message)
                        .setPositiveButton("확인", (dialog, which) -> result.confirm())
                        .setNegativeButton("취소", (dialog, which) -> result.cancel())
                        .setCancelable(false)
                        .show();
                return true;
            }
        });

        // JS Interface
        mWebView.addJavascriptInterface(new WebAppInterface(this), "Android");

        // URL 로드
        mWebView.loadUrl(HOME_URL);

        // 뒤로가기
        getOnBackPressedDispatcher().addCallback(this,
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        String currentUrl = mWebView.getUrl();

                        if (isHomeUrl(currentUrl)) {
                            showExitDialog();
                            return;
                        }

                        if (mWebView.canGoBack()) {
                            WebBackForwardList history = mWebView.copyBackForwardList();
                            int currentIndex = history.getCurrentIndex();

                            if (currentIndex > 0) {
                                String backUrl = history.getItemAtIndex(currentIndex - 1).getUrl();
                                if (isHomeUrl(backUrl)) {
                                    showExitDialog();
                                    return;
                                }
                            }
                            mWebView.goBack();
                        } else {
                            showExitDialog();
                        }
                    }
                });
    }

    // HOME_URL 비교 헬퍼
    private boolean isHomeUrl(String url) {
        if (url == null) return false;
        String trimmed = url.trim();
        return trimmed.equals(HOME_URL.trim()) ||
                trimmed.equals(HOME_URL.trim() + "#") ||
                trimmed.equals(HOME_URL.trim() + "/#");
    }

    // 종료 다이얼로그
    private void showExitDialog() {
        new AlertDialog.Builder(MainActivity.this)
                .setMessage("앱을 종료하시겠습니까?")
                .setPositiveButton("예", (dialog, which) -> finish())
                .setNegativeButton("아니오", null)
                .show();
    }

    public class WebAppInterface {
        private Context mContext;

        WebAppInterface(Context context) {
            mContext = context;
        }

        @JavascriptInterface
        public void qron() {
            runOnUiThread(() ->
                    scanner.startScan()
                            .addOnSuccessListener(barcode -> {
                                String value = barcode.getRawValue();
                                if (value != null) {
                                    sendQrDataToWebView(value);
                                }
                            })
                            .addOnCanceledListener(() -> {
                                // 취소
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(MainActivity.this, "QR 스캔 실패", Toast.LENGTH_SHORT).show()
                            )
            );
        }

        @JavascriptInterface
        public void call(String phoneNumber) {
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:" + phoneNumber));
            mContext.startActivity(intent);
        }
    }

    // QR 결과 웹뷰 전달
    public void sendQrDataToWebView(String qrData) {
        String script = "location.href='" + HOME_URL + "fmsPage2?MNG_NO=" + Uri.encode(qrData) + "';";
        runOnUiThread(() ->
                mWebView.evaluateJavascript(script, null)
        );
    }
}