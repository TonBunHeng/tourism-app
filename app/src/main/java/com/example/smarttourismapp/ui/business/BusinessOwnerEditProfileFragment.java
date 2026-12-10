package com.example.smarttourismapp.ui.business;

import android.Manifest;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.repository.AuthRepository;
import com.example.smarttourismapp.data.repository.BusinessRepository;
import com.example.smarttourismapp.model.User;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.example.smarttourismapp.utils.MultipartImageHelper;
import com.example.smarttourismapp.utils.ProfilePreferences;
import com.example.smarttourismapp.utils.UserUiHelper;

import java.io.File;
import java.io.IOException;

public class BusinessOwnerEditProfileFragment extends Fragment {

    public static final String RESULT_OWNER_PROFILE_UPDATED = "result_owner_profile_updated";

    private ProfilePreferences profilePrefs;

    private TextView btnSave;
    private ImageView ivEditAvatar;
    private View boxFullName;
    private EditText etFullName;
    private View boxLocation;
    private EditText etLocation;
    private View boxBio;
    private EditText etBio;
    private View boxEmail;
    private EditText etEmail;
    private TextView tvCountryCode;
    private View boxPhone;
    private EditText etPhone;
    private NestedScrollView scrollEditProfile;

    private String pendingPhotoUri = ProfilePreferences.PHOTO_DEFAULT;
    private Uri pendingCameraUri;
    private boolean hasPendingPhotoUpload = false;
    private boolean isSaving = false;

    private ActivityResultLauncher<String> pickImageLauncher;
    private ActivityResultLauncher<Uri> takePictureLauncher;
    private ActivityResultLauncher<String> cameraPermissionLauncher;

    public BusinessOwnerEditProfileFragment() {
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                this::handlePickedImage
        );
        takePictureLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (success && pendingCameraUri != null) {
                        handlePickedImage(pendingCameraUri);
                    }
                }
        );
        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        launchCameraCapture();
                    } else {
                        showToast(getString(R.string.biz_photo_camera_permission));
                    }
                }
        );
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_business_owner_edit_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        profilePrefs = new ProfilePreferences(requireContext());

        ImageButton btnBack = view.findViewById(R.id.btnBack);
        btnSave = view.findViewById(R.id.btnSave);
        ivEditAvatar = view.findViewById(R.id.ivEditAvatar);
        View btnCameraBadge = view.findViewById(R.id.btnCameraBadge);
        View btnChangePhoto = view.findViewById(R.id.btnChangePhoto);
        View btnRemovePhoto = view.findViewById(R.id.btnRemovePhoto);

        boxFullName = view.findViewById(R.id.boxFullName);
        etFullName = view.findViewById(R.id.etFullName);
        boxLocation = view.findViewById(R.id.boxLocation);
        etLocation = view.findViewById(R.id.etLocation);
        boxBio = view.findViewById(R.id.boxBio);
        etBio = view.findViewById(R.id.etBio);
        boxEmail = view.findViewById(R.id.boxEmail);
        etEmail = view.findViewById(R.id.etEmail);
        tvCountryCode = view.findViewById(R.id.tvCountryCode);
        boxPhone = view.findViewById(R.id.boxPhone);
        etPhone = view.findViewById(R.id.etPhone);

        scrollEditProfile = view.findViewById(R.id.scrollEditProfile);
        KeyboardUtils.setupFormKeyboardAvoidance(scrollEditProfile);

        KeyboardUtils.attachFocusHighlight(etFullName, boxFullName);
        KeyboardUtils.attachFocusHighlight(etLocation, boxLocation);
        KeyboardUtils.attachFocusHighlight(etBio, boxBio);
        KeyboardUtils.attachFocusHighlight(etEmail, boxEmail);
        KeyboardUtils.attachFocusHighlight(etPhone, boxPhone);

        populateFields();

        btnBack.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(v);
            navigateBack();
        });
        btnSave.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(v);
            saveOwnerProfile();
        });

        View.OnClickListener changePhotoClick = v -> {
            KeyboardUtils.hideKeyboard(v);
            showPhotoOptionsDialog();
        };
        btnCameraBadge.setOnClickListener(changePhotoClick);
        btnChangePhoto.setOnClickListener(changePhotoClick);

        btnRemovePhoto.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(v);
            pendingPhotoUri = ProfilePreferences.PHOTO_REMOVED;
            hasPendingPhotoUpload = false;
            updateAvatarPreview();
            ActionMessage.showInfo(this, getString(R.string.biz_owner_photo_removed));
        });

        attachClearActivatedWatcher(etFullName, boxFullName);
        attachClearActivatedWatcher(etLocation, boxLocation);
        attachClearActivatedWatcher(etBio, boxBio);
        attachClearActivatedWatcher(etEmail, boxEmail);
        attachClearActivatedWatcher(etPhone, boxPhone);

        etLocation.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_NEXT) {
                etBio.requestFocus();
                return true;
            }
            return false;
        });

        etEmail.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_NEXT) {
                etPhone.requestFocus();
                return true;
            }
            return false;
        });

        etPhone.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                etPhone.clearFocus();
                KeyboardUtils.hideKeyboard(etPhone);
                return true;
            }
            return false;
        });

        tvCountryCode.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(v);
            showCountryCodePicker();
        });
    }

    private void attachClearActivatedWatcher(EditText editText, View boxContainer) {
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                boxContainer.setActivated(false);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void populateFields() {
        User user = SessionManager.getInstance(requireContext()).getUser();
        BusinessRepository repo = BusinessRepository.getInstance();

        pendingPhotoUri = profilePrefs.getPhotoUri();
        hasPendingPhotoUpload = false;
        updateAvatarPreview();

        String name = (user != null && !TextUtils.isEmpty(user.getName()))
                ? user.getName()
                : (!TextUtils.isEmpty(profilePrefs.getFullName())
                ? profilePrefs.getFullName()
                : getString(R.string.biz_owner_name));
        etFullName.setText(name);

        String location = (user != null && !TextUtils.isEmpty(user.getLocation()))
                ? user.getLocation()
                : repo.getLocation(requireContext());
        etLocation.setText(location);

        String bio = (user != null && !TextUtils.isEmpty(user.getBio()))
                ? user.getBio()
                : getString(R.string.biz_owner_bio);
        etBio.setText(bio);

        String email = (user != null && !TextUtils.isEmpty(user.getEmail()))
                ? user.getEmail()
                : profilePrefs.getEmail();
        etEmail.setText(email);

        String countryCode = profilePrefs.getCountryCode();
        String localPhone = (user != null && !TextUtils.isEmpty(user.getPhone()))
                ? user.getPhone()
                : profilePrefs.getPhone();
        if (localPhone != null) {
            localPhone = localPhone.trim();
            String[] knownCodes = new String[]{"+855", "+66", "+84", "+65", "+1"};
            for (String code : knownCodes) {
                if (localPhone.startsWith(code)) {
                    countryCode = code;
                    localPhone = localPhone.substring(code.length()).trim();
                    break;
                }
            }
        }
        tvCountryCode.setText(countryCode);
        etPhone.setText(localPhone);
    }

    private void updateAvatarPreview() {
        if (ProfilePreferences.PHOTO_REMOVED.equals(pendingPhotoUri)) {
            ivEditAvatar.setImageResource(R.drawable.ic_user_avatar);
        } else if (!pendingPhotoUri.isEmpty()) {
            File file = new File(pendingPhotoUri);
            if (file.exists()) {
                ivEditAvatar.setImageURI(null);
                ivEditAvatar.setImageURI(Uri.fromFile(file));
            } else {
                UserUiHelper.bindBusinessAvatar(requireContext(), ivEditAvatar);
            }
        } else {
            UserUiHelper.bindBusinessAvatar(requireContext(), ivEditAvatar);
        }
    }

    private void showPhotoOptionsDialog() {
        final String[] options = new String[]{
                getString(R.string.biz_photo_take_camera),
                getString(R.string.biz_photo_choose_gallery),
                getString(R.string.biz_owner_default_avatar)
        };
        final String[] subtitles = new String[]{
                getString(R.string.biz_owner_photo_capture_sub),
                getString(R.string.biz_photo_gallery_sub),
                getString(R.string.biz_owner_default_avatar_sub)
        };
        int selectedIndex = ProfilePreferences.PHOTO_DEFAULT.equals(pendingPhotoUri) ? 2 : 1;
        BusinessModernDialog.showSingleChoiceSheet(
                requireContext(),
                getString(R.string.edit_profile_change_photo),
                getString(R.string.biz_owner_photo_sheet_sub),
                options,
                subtitles,
                selectedIndex,
                index -> {
                    if (index == 0) {
                        ensureCameraAndLaunch();
                    } else if (index == 1) {
                        pickImageLauncher.launch("image/*");
                    } else {
                        pendingPhotoUri = ProfilePreferences.PHOTO_DEFAULT;
                        hasPendingPhotoUpload = false;
                        updateAvatarPreview();
                        ActionMessage.showInfo(this, getString(R.string.biz_owner_default_avatar_restored));
                    }
                }
        );
    }

    private void ensureCameraAndLaunch() {
        if (getContext() == null) {
            return;
        }
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCameraCapture();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCameraCapture() {
        if (getContext() == null) {
            return;
        }
        try {
            pendingCameraUri = MultipartImageHelper.createCameraImageUri(requireContext(), "owner_cam");
            takePictureLauncher.launch(pendingCameraUri);
        } catch (IOException e) {
            showToast(getString(R.string.biz_photo_camera_unavailable));
        }
    }

    private void handlePickedImage(@Nullable Uri uri) {
        if (uri == null || getContext() == null) {
            return;
        }
        MultipartImageHelper.prepareCompressedImageFileAsync(
                requireContext(),
                uri,
                "owner_avatar.jpg",
                true,
                outFile -> {
                    if (!isAdded() || getView() == null) {
                        return;
                    }
                    if (outFile == null) {
                        showToast(getString(R.string.biz_photo_load_failed));
                        return;
                    }
                    pendingPhotoUri = outFile.getAbsolutePath();
                    hasPendingPhotoUpload = true;
                    updateAvatarPreview();
                }
        );
    }

    private void showCountryCodePicker() {
        final String[] codes = new String[]{"+855", "+66", "+84", "+65", "+1"};
        final String[] countries = getResources().getStringArray(R.array.biz_country_code_names);
        String current = tvCountryCode.getText() == null ? "+855" : tvCountryCode.getText().toString().trim();
        int checkedIndex = 0;
        for (int i = 0; i < codes.length; i++) {
            if (codes[i].equals(current)) {
                checkedIndex = i;
                break;
            }
        }

        BusinessModernDialog.showSingleChoiceSheet(
                requireContext(),
                getString(R.string.biz_country_code_title),
                getString(R.string.biz_country_code_sub),
                codes,
                countries,
                checkedIndex,
                index -> tvCountryCode.setText(codes[index])
        );
    }

    private void saveOwnerProfile() {
        if (isSaving) {
            return;
        }
        boxFullName.setActivated(false);
        boxLocation.setActivated(false);
        boxBio.setActivated(false);
        boxEmail.setActivated(false);
        boxPhone.setActivated(false);

        String fullName = textOf(etFullName);
        String location = textOf(etLocation);
        String bio = textOf(etBio);
        String email = textOf(etEmail);
        String countryCode = tvCountryCode.getText() == null ? "+855" : tvCountryCode.getText().toString().trim();
        String phone = textOf(etPhone);

        if (TextUtils.isEmpty(fullName)) {
            showBoxError(boxFullName, etFullName, getString(R.string.biz_owner_full_name_required));
            return;
        }
        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showBoxError(boxEmail, etEmail, getString(R.string.auth_error_email_invalid));
            return;
        }

        profilePrefs.saveProfile(
                fullName,
                profilePrefs.getUsername(),
                profilePrefs.getDob(),
                profilePrefs.getGender(),
                email,
                countryCode,
                phone,
                pendingPhotoUri
        );

        BusinessRepository repo = BusinessRepository.getInstance();
        repo.saveBusinessSettings(
                requireContext(),
                repo.getBusinessName(requireContext()),
                repo.getOperatingHours(requireContext()),
                TextUtils.isEmpty(location) ? repo.getLocation(requireContext()) : location,
                repo.getCurrency(requireContext())
        );

        User currentUser = SessionManager.getInstance(requireContext()).getUser();
        if (currentUser != null) {
            currentUser.setName(fullName);
            currentUser.setEmail(email);
            currentUser.setPhone(TextUtils.isEmpty(phone) ? "" : countryCode + " " + phone);
            currentUser.setLocation(location);
            currentUser.setBio(bio);
            SessionManager.getInstance(requireContext()).saveUser(currentUser);
        }

        if (SessionManager.getInstance(requireContext()).isLoggedIn()) {
            String fullPhone = TextUtils.isEmpty(phone) ? "" : countryCode + " " + phone;
            boolean shouldDeleteAvatar = ProfilePreferences.PHOTO_REMOVED.equals(pendingPhotoUri);
            File avatarFile = (hasPendingPhotoUpload
                    && !shouldDeleteAvatar
                    && !pendingPhotoUri.isEmpty())
                    ? new File(pendingPhotoUri)
                    : null;

            setSaving(true);
            AuthRepository authRepository = new AuthRepository(requireContext());
            authRepository.updateProfileWithAvatar(
                    fullName,
                    email,
                    fullPhone,
                    location,
                    bio,
                    avatarFile,
                    new AuthRepository.AuthCallback<>() {
                        @Override
                        public void onSuccess(User data) {
                            if (!isAdded()) return;
                            if (shouldDeleteAvatar && data != null && data.getAvatar() != null && !data.getAvatar().isEmpty()) {
                                authRepository.deleteProfileAvatar(new AuthRepository.AuthCallback<>() {
                                    @Override
                                    public void onSuccess(User clearedUser) {
                                        if (!isAdded()) return;
                                        finishRemoteSave(getString(R.string.biz_owner_profile_photo_updated));
                                    }

                                    @Override
                                    public void onError(String message) {
                                        if (!isAdded()) return;
                                        finishRemoteSave(getString(R.string.biz_owner_profile_updated));
                                    }
                                });
                            } else {
                                finishRemoteSave(getString(avatarFile != null
                                        ? R.string.biz_owner_profile_photo_uploaded
                                        : R.string.biz_owner_profile_updated));
                            }
                        }

                        @Override
                        public void onError(String message) {
                            if (!isAdded()) return;
                            setSaving(false);
                            getParentFragmentManager().setFragmentResult(RESULT_OWNER_PROFILE_UPDATED, new Bundle());
                            showToast(getString(R.string.biz_saved_locally_reason, message));
                            navigateBack();
                        }
                    }
            );
        } else {
            getParentFragmentManager().setFragmentResult(RESULT_OWNER_PROFILE_UPDATED, new Bundle());
            ActionMessage.showSuccess(this, getString(R.string.biz_owner_profile_saved));
            navigateBack();
        }
    }

    private void finishRemoteSave(String toastMessage) {
        setSaving(false);
        getParentFragmentManager().setFragmentResult(RESULT_OWNER_PROFILE_UPDATED, new Bundle());
        showToast(toastMessage);
        navigateBack();
    }

    private void showBoxError(View boxContainer, EditText field, String message) {
        boxContainer.setActivated(true);
        field.requestFocus();
        scrollEditProfile.post(() -> KeyboardUtils.ensureViewVisible(scrollEditProfile, boxContainer));
        ActionMessage.showError(this, getString(R.string.auth_msg_validation_title), message);
    }

    private void setSaving(boolean saving) {
        isSaving = saving;
        btnSave.setEnabled(!saving);
        btnSave.setText(saving ? "Saving..." : getString(R.string.edit_profile_save));
    }

    private String textOf(EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private void navigateBack() {
        if (!isAdded()) {
            return;
        }
        requireActivity().getSupportFragmentManager().popBackStack();
    }

    private void showToast(String message) {
        if (getContext() != null) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
        }
    }
}
