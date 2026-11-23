package com.zeus.tec.model.utils;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.NonNull;

import com.blankj.utilcode.util.ToastUtils;
import com.xuexiang.xupdate.XUpdate;
import com.xuexiang.xupdate._XUpdate;
import com.xuexiang.xupdate.proxy.IUpdateHttpService;
import com.xuexiang.xupdate.utils.UpdateUtils;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import okhttp3.Call;
import okhttp3.FormBody;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class OKHttpUpdateHttpService implements IUpdateHttpService {

    private static final OkHttpClient CLIENT = new OkHttpClient();
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final long PROGRESS_INTERVAL_MS = 200L;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Map<String, Call> downloads = new HashMap<>();
    private final boolean postJson;

    public OKHttpUpdateHttpService() {
        this(false);
    }

    public OKHttpUpdateHttpService(boolean isPostJson) {
        postJson = isPostJson;
    }

    @Override
    public void asyncGet(@NonNull String url, @NonNull Map<String, Object> params,
                         @NonNull Callback callback) {
        HttpUrl parsed = HttpUrl.parse(url);
        if (parsed == null) {
            mainHandler.post(() -> callback.onError(new IOException("版本检查 URL 无效")));
            return;
        }

        HttpUrl.Builder query = parsed.newBuilder();
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            if (entry.getValue() != null) {
                query.addQueryParameter(entry.getKey(), String.valueOf(entry.getValue()));
            }
        }

        Request request = new Request.Builder().url(query.build()).get().build();
        enqueueText(request, new Callback() {
            @Override
            public void onSuccess(String response) {
                String[] lines = response.split("\\r\\n|\\n|\\r");
                String lastRecord = "";
                for (int i = lines.length - 1; i >= 0; i--) {
                    lastRecord = lines[i].trim();
                    if (!lastRecord.isEmpty()) {
                        break;
                    }
                }

                final int remoteVersion;
                try {
                    remoteVersion = readVersionCode(lastRecord.split(",", -1));
                } catch (IllegalArgumentException e) {
                    callback.onError(e);
                    return;
                }

                if (remoteVersion > currentVersionCode()) {
                    callback.onSuccess(lastRecord);
                } else {
                    // 沿用旧版提示流程，释放 XUpdate 对该地址的检查状态。
                    _XUpdate.setCheckUrlStatus(url, false);
                    ToastUtils.showLong("已经是最新版本！");
                }
            }

            @Override
            public void onError(Throwable error) {
                callback.onError(error);
            }
        });
    }

    public boolean hasNewVersion(String[] lastVersion) {
        try {
            if (readVersionCode(lastVersion) > currentVersionCode()) {
                return true;
            }
        } catch (IllegalArgumentException e) {
            return false;
        }
        mainHandler.post(() -> ToastUtils.showLong("已经是最新版本！"));
        return false;
    }

    private static int currentVersionCode() {
        return UpdateUtils.getVersionCode(XUpdate.getContext());
    }

    private static int readVersionCode(String[] fields) {
        if (fields == null || fields.length < 2 || fields[1] == null) {
            throw new IllegalArgumentException("版本清单缺少第二列 versionCode");
        }
        try {
            return Integer.parseInt(fields[1].trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("版本清单第二列 versionCode 无效", e);
        }
    }

    @Override
    public void asyncPost(@NonNull String url, @NonNull Map<String, Object> params,
                          @NonNull Callback callback) {
        final Request request;
        try {
            RequestBody body;
            if (postJson) {
                body = RequestBody.create(JSON, new JSONObject(params).toString());
            } else {
                FormBody.Builder form = new FormBody.Builder();
                for (Map.Entry<String, Object> entry : params.entrySet()) {
                    if (entry.getValue() != null) {
                        form.add(entry.getKey(), String.valueOf(entry.getValue()));
                    }
                }
                body = form.build();
            }
            request = new Request.Builder().url(url).post(body).build();
        } catch (IllegalArgumentException e) {
            mainHandler.post(() -> callback.onError(e));
            return;
        }
        enqueueText(request, callback);
    }

    private void enqueueText(Request request, Callback callback) {
        CLIENT.newCall(request).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException error) {
                mainHandler.post(() -> callback.onError(error));
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                final String text;
                try (Response closedResponse = response) {
                    text = requireBody(closedResponse).string();
                } catch (IOException e) {
                    onFailure(call, e);
                    return;
                }
                mainHandler.post(() -> callback.onSuccess(text));
            }
        });
    }

    @Override
    public void download(@NonNull String url, @NonNull String path,
                         @NonNull String fileName, @NonNull DownloadCallback callback) {
        final Call call;
        try {
            call = CLIENT.newCall(new Request.Builder().url(url).get().build());
        } catch (IllegalArgumentException e) {
            mainHandler.post(() -> callback.onError(e));
            return;
        }

        synchronized (downloads) {
            // 同一个下载地址已有任务时，避免重复下载。
            if (downloads.containsKey(url)) {
                return;
            }
            downloads.put(url, call);
            mainHandler.post(() -> {
                if (!call.isCanceled()) {
                    callback.onStart();
                }
            });
        }

        call.enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(@NonNull Call failedCall, @NonNull IOException error) {
                synchronized (downloads) {
                    if (downloads.get(url) == failedCall) {
                        downloads.remove(url);
                        mainHandler.post(() -> callback.onError(error));
                    }
                }
            }

            @Override
            public void onResponse(@NonNull Call activeCall, @NonNull Response response) {
                File temporaryFile = null;
                try {
                    long total;
                    File directory = new File(path);
                    File target = new File(directory, fileName);
                    try (Response closedResponse = response) {
                        ResponseBody body = requireBody(closedResponse);
                        if (closedResponse.code() == 206) {
                            throw new IOException("服务器返回了部分 APK 内容");
                        }
                        if (!directory.isDirectory() && !directory.mkdirs()
                                && !directory.isDirectory()) {
                            throw new IOException("无法创建 APK 下载目录：" + path);
                        }

                        temporaryFile = File.createTempFile("apk-", ".part", directory);
                        total = body.contentLength();
                        copyApk(activeCall, body, temporaryFile, total, callback);
                    }

                    synchronized (downloads) {
                        if (downloads.get(url) != activeCall) {
                            return;
                        }
                        if (!temporaryFile.renameTo(target)) {
                            throw new IOException("无法保存 APK：" + target.getName());
                        }
                        downloads.remove(url);
                        mainHandler.post(() -> {
                            if (total > 0) {
                                callback.onProgress(1f, total);
                            }
                            callback.onSuccess(target);
                        });
                    }
                } catch (IOException | SecurityException e) {
                    IOException error = e instanceof IOException
                            ? (IOException) e : new IOException("无法写入 APK", e);
                    onFailure(activeCall, error);
                } finally {
                    if (temporaryFile != null && temporaryFile.exists()) {
                        temporaryFile.delete();
                    }
                }
            }
        });
    }

    private void copyApk(Call call, ResponseBody body, File temporaryFile, long total,
                         DownloadCallback callback) throws IOException {
        long bytesRead = 0;
        long lastProgressAt = -PROGRESS_INTERVAL_MS;
        try (InputStream input = body.byteStream();
             FileOutputStream output = new FileOutputStream(temporaryFile)) {
            byte[] buffer = new byte[16 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
                bytesRead += count;
                long now = SystemClock.elapsedRealtime();
                if (total > 0 && bytesRead < total && now - lastProgressAt >= PROGRESS_INTERVAL_MS) {
                    lastProgressAt = now;
                    float progress = (float) (bytesRead / (double) total);
                    mainHandler.post(() -> {
                        if (!call.isCanceled()) {
                            callback.onProgress(progress, total);
                        }
                    });
                }
            }
        }
        if (bytesRead == 0 || (total >= 0 && bytesRead != total)) {
            throw new IOException("APK 内容为空或下载长度不完整");
        }
    }

    private static ResponseBody requireBody(Response response) throws IOException {
        if (!response.isSuccessful()) {
            throw new IOException("HTTP " + response.code() + " " + response.message());
        }
        ResponseBody body = response.body();
        if (body == null) {
            throw new IOException("服务器返回空响应体");
        }
        return body;
    }

    @Override
    public void cancelDownload(@NonNull String url) {
        synchronized (downloads) {
            Call call = downloads.remove(url);
            if (call != null) {
                call.cancel();
            }
        }
    }
}
