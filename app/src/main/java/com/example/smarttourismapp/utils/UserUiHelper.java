package com.example.smarttourismapp.utils;

import android.content.Context;
import android.net.Uri;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.model.User;

import java.io.File;

public final class UserUiHelper {

    private UserUiHelper() {
    }

    public static void bindAvatar(Context context, ImageView imageView) {
        if (context == null || imageView == null) {
            return;
        }
        User user = SessionManager.getInstance(context).getUser();
        ProfilePreferences prefs = new ProfilePreferences(context);
        String localPhoto = prefs.getPhotoUri();

        if (ProfilePreferences.PHOTO_REMOVED.equals(localPhoto)) {
            imageView.setImageResource(R.drawable.ic_user_avatar);
            return;
        }
        if (!localPhoto.isEmpty()) {
            File file = new File(localPhoto);
            if (file.exists()) {
                imageView.setImageURI(null);
                imageView.setImageURI(Uri.fromFile(file));
                return;
            }
        }
        String resolvedAvatar = user != null ? ApiClient.resolveMediaUrl(user.getAvatar()) : null;
        if (resolvedAvatar != null) {
            Glide.with(context)
                    .load(resolvedAvatar)
                    .placeholder(R.drawable.img_avatar_cat)
                    .error(R.drawable.img_avatar_cat)
                    .centerCrop()
                    .into(imageView);
            return;
        }
        imageView.setImageResource(R.drawable.img_avatar_cat);
    }

    public static void bindBusinessAvatar(Context context, ImageView imageView) {
        if (context == null || imageView == null) {
            return;
        }
        User user = SessionManager.getInstance(context).getUser();
        String resolvedAvatar = user != null ? ApiClient.resolveMediaUrl(user.getAvatar()) : null;
        if (resolvedAvatar != null) {
            Glide.with(context)
                    .load(resolvedAvatar)
                    .placeholder(R.drawable.img_avatar_alex)
                    .error(R.drawable.img_avatar_alex)
                    .centerCrop()
                    .into(imageView);
            return;
        }
        ProfilePreferences prefs = new ProfilePreferences(context);
        String localPhoto = prefs.getPhotoUri();
        if (!localPhoto.isEmpty() && !ProfilePreferences.PHOTO_REMOVED.equals(localPhoto)) {
            File file = new File(localPhoto);
            if (file.exists()) {
                imageView.setImageURI(null);
                imageView.setImageURI(Uri.fromFile(file));
                return;
            }
        }
        imageView.setImageResource(R.drawable.img_avatar_alex);
    }

    public static String getDisplayName(Context context) {
        if (context == null) {
            return "Traveller";
        }
        User user = SessionManager.getInstance(context).getUser();
        if (user != null && user.getName() != null && !user.getName().trim().isEmpty()) {
            return user.getName().trim();
        }
        String localName = new ProfilePreferences(context).getFullName();
        if (localName != null && !localName.trim().isEmpty()) {
            return localName.trim();
        }
        return "Traveller";
    }

    public static String getFirstName(Context context) {
        String full = getDisplayName(context);
        int space = full.indexOf(' ');
        return space > 0 ? full.substring(0, space) : full;
    }
}
