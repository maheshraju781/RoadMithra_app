package com.SIMATS.roadapp.network;

import android.content.Context;
import android.net.Uri;
import android.util.Log;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;

public class MediaUploadHelper {
    public interface UploadCallback {
        void onSuccess(List<String> urls);
        void onFailure(String error);
    }

    public static void uploadMedia(Context context, List<Uri> uris, UploadCallback callback) {
        new Thread(() -> {
            HttpURLConnection conn = null;
            DataOutputStream dos = null;
            String lineEnd = "\r\n";
            String twoHyphens = "--";
            String boundary = "*****";

            try {
                URL url = new URL(AppConfig.MEDIA_UPLOAD);
                conn = (HttpURLConnection) url.openConnection();
                conn.setDoInput(true);
                conn.setDoOutput(true);
                conn.setUseCaches(false);
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Connection", "Keep-Alive");
                conn.setRequestProperty("ENCTYPE", "multipart/form-data");
                conn.setRequestProperty("Content-Type", "multipart/form-data;boundary=" + boundary);

                dos = new DataOutputStream(conn.getOutputStream());

                for (Uri uri : uris) {
                    InputStream is = context.getContentResolver().openInputStream(uri);
                    if (is == null) continue;

                    dos.writeBytes(twoHyphens + boundary + lineEnd);
                    dos.writeBytes("Content-Disposition: form-data; name=\"media[]\"; filename=\"" + getFileName(uri) + "\"" + lineEnd);
                    dos.writeBytes(lineEnd);

                    byte[] buffer = new byte[4096];
                    int bytesRead;
                    while ((bytesRead = is.read(buffer)) != -1) {
                        dos.write(buffer, 0, bytesRead);
                    }
                    is.close();
                    dos.writeBytes(lineEnd);
                }

                dos.writeBytes(twoHyphens + boundary + twoHyphens + lineEnd);
                dos.flush();
                dos.close();

                int serverResponseCode = conn.getResponseCode();
                if (serverResponseCode == 200) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    br.close();

                    JSONObject json = new JSONObject(sb.toString());
                    if (json.getBoolean("success")) {
                        List<String> urls = new ArrayList<>();
                        org.json.JSONArray array = json.getJSONObject("data").getJSONArray("urls");
                        for (int i = 0; i < array.length(); i++) urls.add(array.getString(i));
                        new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> callback.onSuccess(urls));
                    } else {
                        new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> callback.onFailure(json.optString("message", "Upload failed")));
                    }
                } else {
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> callback.onFailure("Server error: " + serverResponseCode));
                }

            } catch (Exception e) {
                Log.e("Upload", "Error", e);
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> callback.onFailure(e.getMessage()));
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private static String getFileName(Uri uri) {
        String path = uri.getPath();
        int cut = path.lastIndexOf('/');
        if (cut != -1) path = path.substring(cut + 1);
        return path;
    }
}
