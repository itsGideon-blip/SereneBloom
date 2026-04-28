package com.example.serenebloom;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.WindowCompat;

public class VideoPlayerActivity extends AppCompatActivity {

    public static final String EXTRA_URL   = "video_url";
    public static final String EXTRA_TITLE = "video_title";

    private WebView videoWebView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_video_player);

        // Toolbar
        Toolbar toolbar = findViewById(R.id.videoToolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            String title = getIntent().getStringExtra(EXTRA_TITLE);
            getSupportActionBar().setTitle(title != null ? title : "Video");
        }

        // Back press
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finish();
            }
        });

        String url = getIntent().getStringExtra(EXTRA_URL);

        if (url != null) {
            // ✅ Try opening in YouTube app first
            tryOpenInYouTubeApp(url);
        }
    }

    private void tryOpenInYouTubeApp(String url) {
        try {
            String videoId = extractYouTubeId(url);

            // Open directly in YouTube app
            Intent appIntent = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("vnd.youtube:" + videoId));
            appIntent.putExtra("force_fullscreen", true);

            if (appIntent.resolveActivity(getPackageManager()) != null) {
                // YouTube app is installed — open it
                startActivity(appIntent);
                finish(); // close this activity, no need to stay
            } else {
                // YouTube app not installed — fallback to browser
                Intent browserIntent = new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.youtube.com/watch?v=" + videoId));
                startActivity(browserIntent);
                finish();
            }

        } catch (Exception e) {
            // Last resort — load in WebView
            loadInWebView(url);
        }
    }

    private void loadInWebView(String url) {
        videoWebView = findViewById(R.id.videoWebView);
        if (videoWebView == null) return;

        WebSettings settings = videoWebView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setUserAgentString(
                "Mozilla/5.0 (Linux; Android 10; Mobile) " +
                        "AppleWebKit/537.36 (KHTML, like Gecko) " +
                        "Chrome/112.0.0.0 Mobile Safari/537.36"
        );

        videoWebView.setWebChromeClient(new WebChromeClient());
        videoWebView.setWebViewClient(new WebViewClient());

        String videoId = extractYouTubeId(url);
        String embedHtml =
                "<!DOCTYPE html><html><head>" +
                        "<meta name='viewport' content='width=device-width, initial-scale=1'>" +
                        "<style>* {margin:0;padding:0;background:#000;}" +
                        "html,body{width:100%;height:100%;}" +
                        "iframe{width:100%;height:100%;border:none;}</style>" +
                        "</head><body>" +
                        "<iframe src='https://www.youtube-nocookie.com/embed/" + videoId +
                        "?autoplay=1&playsinline=1&rel=0' " +
                        "allowfullscreen allow='autoplay; encrypted-media'></iframe>" +
                        "</body></html>";

        videoWebView.loadDataWithBaseURL(
                "https://www.youtube.com",
                embedHtml,
                "text/html",
                "utf-8",
                null
        );
    }

    private String extractYouTubeId(String url) {
        if (url.contains("v=")) {
            return url.split("v=")[1].split("&")[0];
        } else if (url.contains("youtu.be/")) {
            return url.split("youtu.be/")[1].split("\\?")[0];
        }
        return url;
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    @Override
    protected void onDestroy() {
        if (videoWebView != null) videoWebView.destroy();
        super.onDestroy();
    }
}