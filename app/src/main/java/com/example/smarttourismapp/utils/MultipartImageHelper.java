package com.example.smarttourismapp.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

public final class MultipartImageHelper {

    private static final int MAX_IMAGE_DIMENSION = 1280;
    private static final int JPEG_QUALITY = 85;
    private static final MediaType MEDIA_TYPE_JPEG = MediaType.parse("image/jpeg");
    private static final MediaType MEDIA_TYPE_TEXT = MediaType.parse("text/plain");

    private MultipartImageHelper() {
    }

    @NonNull
    public static Uri createCameraImageUri(@NonNull Context context, @NonNull String prefix) throws IOException {
        File dir = new File(context.getCacheDir(), "images");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Unable to create camera cache directory");
        }
        File tempFile = File.createTempFile(prefix + "_", ".jpg", dir);
        return FileProvider.getUriForFile(
                context,
                context.getPackageName() + ".fileprovider",
                tempFile
        );
    }

    @Nullable
    public static File prepareCompressedImageFile(
            @NonNull Context context,
            @NonNull Uri sourceUri,
            @NonNull String targetFileName,
            boolean storeInFilesDir
    ) {
        try {
            BitmapFactory.Options boundsOptions = new BitmapFactory.Options();
            boundsOptions.inJustDecodeBounds = true;
            try (InputStream boundsStream = context.getContentResolver().openInputStream(sourceUri)) {
                if (boundsStream == null) {
                    return null;
                }
                BitmapFactory.decodeStream(boundsStream, null, boundsOptions);
            }

            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                return null;
            }

            int sampleSize = 1;
            while ((boundsOptions.outWidth / sampleSize) > MAX_IMAGE_DIMENSION
                    || (boundsOptions.outHeight / sampleSize) > MAX_IMAGE_DIMENSION) {
                sampleSize *= 2;
            }

            BitmapFactory.Options decodeOptions = new BitmapFactory.Options();
            decodeOptions.inSampleSize = sampleSize;

            Bitmap bitmap;
            try (InputStream decodeStream = context.getContentResolver().openInputStream(sourceUri)) {
                if (decodeStream == null) {
                    return null;
                }
                bitmap = BitmapFactory.decodeStream(decodeStream, null, decodeOptions);
            }
            if (bitmap == null) {
                return null;
            }

            bitmap = applyExifOrientation(context, sourceUri, bitmap);
            bitmap = scaleDownIfNeeded(bitmap);

            File parentDir = storeInFilesDir
                    ? context.getFilesDir()
                    : new File(context.getCacheDir(), "images");
            if (!parentDir.exists()) {
                parentDir.mkdirs();
            }

            File outFile = new File(parentDir, targetFileName);
            try (FileOutputStream out = new FileOutputStream(outFile)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out);
                out.flush();
            } finally {
                bitmap.recycle();
            }

            return outFile;
        } catch (Exception e) {
            return null;
        }
    }

    @NonNull
    public static MultipartBody.Part createImagePart(@NonNull String partName, @NonNull File file) {
        RequestBody requestBody = RequestBody.create(file, MEDIA_TYPE_JPEG);
        return MultipartBody.Part.createFormData(partName, file.getName(), requestBody);
    }

    @NonNull
    public static RequestBody createTextPart(@Nullable String value) {
        return RequestBody.create(value == null ? "" : value, MEDIA_TYPE_TEXT);
    }

    @NonNull
    private static Bitmap applyExifOrientation(
            @NonNull Context context,
            @NonNull Uri sourceUri,
            @NonNull Bitmap source
    ) {
        try (InputStream exifStream = context.getContentResolver().openInputStream(sourceUri)) {
            if (exifStream == null) {
                return source;
            }
            ExifInterface exif = new ExifInterface(exifStream);
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
            );
            Matrix matrix = new Matrix();
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    matrix.postRotate(90);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    matrix.postRotate(180);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    matrix.postRotate(270);
                    break;
                case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                    matrix.preScale(-1f, 1f);
                    break;
                case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                    matrix.preScale(1f, -1f);
                    break;
                default:
                    return source;
            }
            Bitmap rotated = Bitmap.createBitmap(
                    source,
                    0,
                    0,
                    source.getWidth(),
                    source.getHeight(),
                    matrix,
                    true
            );
            if (rotated != source) {
                source.recycle();
            }
            return rotated;
        } catch (Exception e) {
            return source;
        }
    }

    @NonNull
    private static Bitmap scaleDownIfNeeded(@NonNull Bitmap source) {
        int width = source.getWidth();
        int height = source.getHeight();
        if (width <= MAX_IMAGE_DIMENSION && height <= MAX_IMAGE_DIMENSION) {
            return source;
        }
        float ratio = Math.min(
                (float) MAX_IMAGE_DIMENSION / width,
                (float) MAX_IMAGE_DIMENSION / height
        );
        int targetWidth = Math.max(1, Math.round(width * ratio));
        int targetHeight = Math.max(1, Math.round(height * ratio));
        Bitmap scaled = Bitmap.createScaledBitmap(source, targetWidth, targetHeight, true);
        if (scaled != source) {
            source.recycle();
        }
        return scaled;
    }
}
