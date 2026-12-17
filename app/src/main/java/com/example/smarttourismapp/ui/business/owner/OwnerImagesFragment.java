package com.example.smarttourismapp.ui.business.owner;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.example.smarttourismapp.utils.MultipartImageHelper;
import com.google.gson.JsonObject;

import java.util.List;

/**
 * Business photos: {@code GET|POST /business/businesses/{id}/images} (multipart upload, compressed
 * on device first) and {@code DELETE .../images/{imageId}}.
 */
public class OwnerImagesFragment extends BaseDetailFragment {

    private ActivityResultLauncher<String> pickImage;
    private boolean nextIsCover;

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.owner_images);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pickImage = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                upload(uri);
            }
        });
    }

    @Override
    protected void load() {
        setHeaderSubtitle(OwnerUi.businessName(this));
        setPrimary(getString(R.string.owner_upload_photo), v -> OwnerUi.choose(requireContext(),
                getString(R.string.owner_upload_photo),
                new String[]{getString(R.string.owner_add_to_gallery), getString(R.string.owner_set_as_cover)}, i -> {
                    nextIsCover = i == 1;
                    pickImage.launch("image/*");
                }));
        showLoading(true);
        JsonCall.enqueue(this, OwnerUi.api().images(OwnerUi.businessId(this)), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                showLoading(false);
                render(Json.list(JsonCall.data(body), "images", "data"));
            }

            @Override
            public void onError(@NonNull String message) {
                showLoading(false);
                showMessage(message);
            }
        });
    }

    private void render(@NonNull List<JsonObject> images) {
        Context c = requireContext();
        content.removeAllViews();
        if (images.isEmpty()) {
            content.addView(OwnerUi.emptyNote(c, getString(R.string.owner_no_images)));
            return;
        }
        for (JsonObject img : images) {
            LinearLayout card = UiKit.card(c);
            card.addView(UiKit.heroImage(c, Json.str(img, "image_url"), 170));
            LinearLayout pills = UiKit.pillRow(c);
            if (Json.bool(img, "is_cover")) {
                UiKit.addPill(pills, getString(R.string.owner_cover), UiKit.Tone.SUCCESS);
            }
            String caption = Json.str(img, "caption");
            if (!caption.isEmpty()) {
                UiKit.addPill(pills, caption, UiKit.Tone.NEUTRAL);
            }
            card.addView(pills);
            android.view.View delete = UiKit.dangerButton(c, getString(R.string.owner_delete));
            delete.setOnClickListener(v -> confirmDelete(Json.id(img)));
            card.addView(delete);
            content.addView(card);
        }
    }

    private void upload(@NonNull Uri uri) {
        setBusy(true);
        showLoading(true);
        MultipartImageHelper.prepareCompressedImageFileAsync(requireContext(), uri,
                "business_upload_" + System.currentTimeMillis() + ".jpg", false, file -> {
                    if (!isAdded()) {
                        return;
                    }
                    if (file == null) {
                        setBusy(false);
                        showLoading(false);
                        ActionMessage.showError(this, getString(R.string.owner_image_unreadable));
                        return;
                    }
                    JsonCall.enqueue(this, OwnerUi.api().uploadImage(OwnerUi.businessId(this),
                            MultipartImageHelper.createImagePart("image", file),
                            MultipartImageHelper.createTextPart(nextIsCover ? "1" : "0"),
                            MultipartImageHelper.createTextPart("")), new JsonCall.Result() {
                        @Override
                        public void onSuccess(@NonNull JsonObject body) {
                            setBusy(false);
                            file.delete();
                            ActionMessage.showSuccess(OwnerImagesFragment.this, JsonCall.message(body, getString(R.string.owner_saved)));
                            load();
                        }

                        @Override
                        public void onError(@NonNull String message) {
                            setBusy(false);
                            showLoading(false);
                            file.delete();
                            ActionMessage.showError(OwnerImagesFragment.this, message);
                        }
                    });
                });
    }

    private void confirmDelete(long imageId) {
        Pickers.confirm(requireContext(), getString(R.string.owner_delete_photo), getString(R.string.owner_delete_photo_msg),
                getString(R.string.owner_delete), true, () ->
                        JsonCall.enqueue(this, OwnerUi.api().deleteImage(OwnerUi.businessId(this), imageId), new JsonCall.Result() {
                            @Override
                            public void onSuccess(@NonNull JsonObject body) {
                                ActionMessage.showSuccess(OwnerImagesFragment.this, getString(R.string.owner_deleted));
                                load();
                            }

                            @Override
                            public void onError(@NonNull String message) {
                                ActionMessage.showError(OwnerImagesFragment.this, message);
                            }
                        }));
    }
}
