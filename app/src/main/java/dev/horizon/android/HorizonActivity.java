package dev.horizon.android;

import android.app.NativeActivity;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;
import com.aistudio.novacraft.launcher.R;
import java.io.File;
import java.util.Locale;

/**
 * Pintu masuk mesin Rust (Horizon) di dalam NovaCraft. NativeActivity memuat libhorizon_android.so
 * (nama pustaka ada di AndroidManifest.xml, meta-data android.app.lib_name) dan seluruh layar, input, serta
 * berkasnya diurus kode Rust. Kelas ini hanya meneruskan hasil pemilih berkas Android (SAF) ke Rust.
 *
 * PAKET DAN NAMA KELAS TIDAK BOLEH DIUBAH: fungsi JNI di pustaka native terikat padanya.
 *
 * Berdasarkan HorizonActivity dari Horizon Android (https://github.com/Vasysik/horizon-android), MIT,
 * Copyright (c) 2026 Ludovic Marie and the Horizon contributors.
 * Perubahan di NovaCraft: getFilesDir() dan getCacheDir() diarahkan ke subfolder "horizon".
 */
public final class HorizonActivity extends NativeActivity {
    private static final boolean LIBRARY_LOADED;
    private static final String LIBRARY_ERROR;

    static {
        boolean loaded = false;
        String err = null;
        try {
            System.loadLibrary("horizon_android");
            loaded = true;
        } catch (Throwable t) {
            err = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
        }
        LIBRARY_LOADED = loaded;
        LIBRARY_ERROR = err;
    }

    private native void nativeDocumentResult(int request, int result, String uri);

    @Override protected void onCreate(Bundle savedInstanceState) {
        if (!LIBRARY_LOADED) {
            try {
                String msg = LIBRARY_ERROR != null
                    ? "libhorizon_android.so unavailable: " + LIBRARY_ERROR
                    : "libhorizon_android.so unavailable.";
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            } catch (Throwable ignored) {
            }
            super.onCreate(savedInstanceState);
            finish();
            return;
        }
        try {
            com.aistudio.novacraft.launcher.core.mods.HorizonSkinSync.applyProcessEnv(this);
            com.aistudio.novacraft.launcher.core.mods.HorizonRegistryCompat.applyProcessEnv(this);
        } catch (Throwable ignored) {
        }
        super.onCreate(savedInstanceState);
    }

    @Override protected void onNewIntent(Intent intent) {
        try {
            com.aistudio.novacraft.launcher.core.mods.HorizonSkinSync.applyProcessEnv(this);
            com.aistudio.novacraft.launcher.core.mods.HorizonRegistryCompat.applyProcessEnv(this);
        } catch (Throwable ignored) {
        }
        super.onNewIntent(intent);
    }

    @Override public void startActivity(Intent intent) {
        if (shouldBlockExternalLink(intent)) {
            showBlockedToast();
            return;
        }
        super.startActivity(intent);
    }

    @Override public void startActivity(Intent intent, Bundle options) {
        if (shouldBlockExternalLink(intent)) {
            showBlockedToast();
            return;
        }
        super.startActivity(intent, options);
    }

    @Override public void startActivityForResult(Intent intent, int requestCode, Bundle options) {
        if (shouldBlockExternalLink(intent)) {
            showBlockedToast();
            return;
        }
        super.startActivityForResult(intent, requestCode, options);
    }

    private void showBlockedToast() {
        runOnUiThread(() -> {
            try {
                Toast.makeText(
                    this,
                    R.string.horizon_external_github_disabled,
                    Toast.LENGTH_SHORT
                ).show();
            } catch (Throwable ignored) {
            }
        });
    }

    private static boolean shouldBlockExternalLink(Intent intent) {
        if (intent == null) return false;
        try {
            String action = intent.getAction();
            if (Intent.ACTION_CHOOSER.equals(action)) {
                Intent inner = intent.getParcelableExtra(Intent.EXTRA_INTENT);
                return shouldBlockExternalLink(inner);
            }
            boolean isExternalAction = Intent.ACTION_VIEW.equals(action)
                || Intent.ACTION_SEND.equals(action)
                || Intent.ACTION_SENDTO.equals(action)
                || Intent.ACTION_SEND_MULTIPLE.equals(action);
            if (!isExternalAction) return false;

            if (isBlockedUri(intent.getData())) return true;
            ClipData clip = intent.getClipData();
            if (clip != null) {
                for (int i = 0; i < clip.getItemCount(); i++) {
                    ClipData.Item item = clip.getItemAt(i);
                    if (item != null && isBlockedUri(item.getUri())) return true;
                }
            }
            String extraText = intent.getStringExtra(Intent.EXTRA_TEXT);
            if (extraText != null) {
                String lower = extraText.toLowerCase(Locale.US);
                if (lower.contains("github.com")
                    || lower.contains("githubusercontent.com")
                    || lower.contains("github.io")
                    || lower.contains("starling/releases")) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static boolean isBlockedUri(Uri uri) {
        if (uri == null) return false;
        String host = uri.getHost();
        if (host == null || host.isEmpty()) return false;
        String h = host.toLowerCase(Locale.US);
        return h.equals("github.com")
            || h.endsWith(".github.com")
            || h.equals("githubusercontent.com")
            || h.endsWith(".githubusercontent.com")
            || h.equals("github.io")
            || h.endsWith(".github.io")
            || h.equals("playhorizon.dev")
            || h.endsWith(".playhorizon.dev");
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != 4101) return;
        try {
            Uri uri = null;
            if (result == RESULT_OK && data != null) {
                uri = data.getData();
                if (uri == null) {
                    ClipData clip = data.getClipData();
                    if (clip != null && clip.getItemCount() > 0 && clip.getItemAt(0) != null) {
                        uri = clip.getItemAt(0).getUri();
                    }
                }
                if (uri != null) {
                    try {
                        getContentResolver().takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        );
                    } catch (Throwable ignored) {
                    }
                }
            }
            if (LIBRARY_LOADED) {
                nativeDocumentResult(request, result, uri != null ? uri.toString() : null);
            }
        } catch (Throwable ignored) {
        }
    }

    // NativeActivity membaca getFilesDir() dan getCacheDir() saat dibuat, lalu mesin memakainya sebagai
    // rumah datanya (dunia, profil, sumber daya, log). Subfolder memisahkannya dari data launcher.
    @Override public File getFilesDir() { return subfolder(super.getFilesDir()); }

    @Override public File getCacheDir() { return subfolder(super.getCacheDir()); }

    @Override public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        try {
            com.aistudio.novacraft.launcher.core.utils.RustMemoryManager.handleTrimMemory(this, level, "horizon");
        } catch (Throwable ignored) {
        }
    }

    private static File subfolder(File base) {
        if (base == null) return null;
        File dir = new File(base, "horizon");
        if (!dir.isDirectory()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
    }
}
