package com.example.smarttourismapp.ui.traveller;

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
import com.example.smarttourismapp.model.User;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.example.smarttourismapp.utils.MultipartImageHelper;
import com.example.smarttourismapp.utils.ProfilePreferences;
import com.example.smarttourismapp.utils.UserUiHelper;

import java.io.File;
import java.io.IOException;

public class TravellerEditProfileFragment extends Fragment {

    public static final String RESULT_PROFILE_UPDATED = "result_profile_updated";

    private ProfilePreferences profilePrefs;

    private TextView btnSave;
    private ImageView ivEditAvatar;
    private View boxFullName;
    private EditText etFullName;
    private View boxUsername;
    private EditText etUsername;
    private View badgeUsernameAvailable;
    private TextView tvDobValue;
    private TextView tvGenderValue;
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

    public TravellerEditProfileFragment() {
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
                        showToast("Camera permission is required to take a photo");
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
        return inflater.inflate(R.layout.fragment_traveller_edit_profile, container, false);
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
        boxUsername = view.findViewById(R.id.boxUsername);
        etUsername = view.findViewById(R.id.etUsername);
        badgeUsernameAvailable = view.findViewById(R.id.badgeUsernameAvailable);
        View boxDob = view.findViewById(R.id.boxDob);
        tvDobValue = view.findViewById(R.id.tvDobValue);
        View boxGender = view.findViewById(R.id.boxGender);
        tvGenderValue = view.findViewById(R.id.tvGenderValue);
        boxEmail = view.findViewById(R.id.boxEmail);
        etEmail = view.findViewById(R.id.etEmail);
        tvCountryCode = view.findViewById(R.id.tvCountryCode);
        boxPhone = view.findViewById(R.id.boxPhone);
        etPhone = view.findViewById(R.id.etPhone);

        scrollEditProfile = view.findViewById(R.id.scrollEditProfile);
        KeyboardUtils.setupFormKeyboardAvoidance(scrollEditProfile);

        KeyboardUtils.attachFocusHighlight(etFullName, boxFullName);
        KeyboardUtils.attachFocusHighlight(etUsername, boxUsername);
        KeyboardUtils.attachFocusHighlight(etEmail, boxEmail);
        KeyboardUtils.attachFocusHighlight(etPhone, boxPhone);

        populateFields();

        btnBack.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(v);
            navigateBack();
        });
        btnSave.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(v);
            saveProfile();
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
            ActionMessage.showInfo(this, "Profile photo removed");
        });

        attachClearActivatedWatcher(etFullName, boxFullName);
        attachClearActivatedWatcher(etEmail, boxEmail);
        attachClearActivatedWatcher(etPhone, boxPhone);

        etUsername.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                boxUsername.setActivated(false);
                updateUsernameBadge(s == null ? "" : s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        etUsername.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_NEXT) {
                etEmail.requestFocus();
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

        boxDob.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(v);
            showDobPicker();
        });
        boxGender.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(v);
            showGenderPicker();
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

    private void updateUsernameBadge(String rawUsername) {
        String value = rawUsername == null ? "" : rawUsername.trim();
        boolean valid = value.length() >= 3 && !value.contains(" ");
        badgeUsernameAvailable.setVisibility(valid ? View.VISIBLE : View.GONE);
    }

    private void populateFields() {
        pendingPhotoUri = profilePrefs.getPhotoUri();
        hasPendingPhotoUpload = false;
        updateAvatarPreview();

        etFullName.setText(profilePrefs.getFullName());
        String username = profilePrefs.getUsername();
        etUsername.setText(username);
        updateUsernameBadge(username);

        tvDobValue.setText(profilePrefs.getDob());
        tvGenderValue.setText(profilePrefs.getGender());
        etEmail.setText(profilePrefs.getEmail());

        String countryCode = profilePrefs.getCountryCode();
        String localPhone = profilePrefs.getPhone();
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
                UserUiHelper.bindAvatar(requireContext(), ivEditAvatar);
            }
        } else {
            UserUiHelper.bindAvatar(requireContext(), ivEditAvatar);
        }
    }

    private void showPhotoOptionsDialog() {
        final String[] options = new String[]{
                "Take Photo with Camera",
                "Choose from Gallery",
                "Use Default Cat Avatar"
        };
        final String[] subtitles = new String[]{
                "Capture a new profile photo",
                "Select a photo from your device",
                "Restore the default traveller avatar"
        };
        int selectedIndex = ProfilePreferences.PHOTO_DEFAULT.equals(pendingPhotoUri) ? 2 : 1;
        ModernDialog.showSingleChoiceSheet(
                requireContext(),
                getString(R.string.edit_profile_change_photo),
                "Update your public profile photo",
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
                        ActionMessage.showInfo(this, "Default avatar restored");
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
            pendingCameraUri = MultipartImageHelper.createCameraImageUri(requireContext(), "profile_cam");
            takePictureLauncher.launch(pendingCameraUri);
        } catch (IOException e) {
            showToast("Unable to open camera");
        }
    }

    private void handlePickedImage(@Nullable Uri uri) {
        if (uri == null || getContext() == null) {
            return;
        }
        MultipartImageHelper.prepareCompressedImageFileAsync(
                requireContext(),
                uri,
                "profile_avatar.jpg",
                true,
                outFile -> {
                    if (!isAdded() || getView() == null) {
                        return;
                    }
                    if (outFile == null) {
                        showToast("Could not load selected image");
                        return;
                    }
                    pendingPhotoUri = outFile.getAbsolutePath();
                    hasPendingPhotoUpload = true;
                    updateAvatarPreview();
                }
        );
    }

    private void showDobPicker() {
        String current = tvDobValue.getText() == null ? "" : tvDobValue.getText().toString().trim();
        ModernDialog.showDatePicker(getParentFragmentManager(), current, formattedDate ->
                tvDobValue.setText(formattedDate)
        );
    }

    private void showGenderPicker() {
        final String[] genders = new String[]{"Female", "Male", "Other", "Prefer not to say"};
        String current = tvGenderValue.getText() == null ? "" : tvGenderValue.getText().toString().trim();
        int checkedIndex = 0;
        for (int i = 0; i < genders.length; i++) {
            if (genders[i].equalsIgnoreCase(current)) {
                checkedIndex = i;
                break;
            }
        }

        ModernDialog.showSingleChoiceSheet(
                requireContext(),
                getString(R.string.edit_profile_gender),
                "Select how you identify",
                genders,
                null,
                checkedIndex,
                index -> tvGenderValue.setText(genders[index])
        );
    }

    private void showCountryCodePicker() {
        final String[] codes = new String[]{"+855", "+66", "+84", "+65", "+1"};
        final String[] countries = new String[]{
                "Cambodia",
                "Thailand",
                "Vietnam",
                "Singapore",
                "United States / Canada"
        };
        String current = tvCountryCode.getText() == null ? "+855" : tvCountryCode.getText().toString().trim();
        int checkedIndex = 0;
        for (int i = 0; i < codes.length; i++) {
            if (codes[i].equals(current)) {
                checkedIndex = i;
                break;
            }
        }

        ModernDialog.showSingleChoiceSheet(
                requireContext(),
                "Country Code",
                "Select your mobile dialing prefix",
                codes,
                countries,
                checkedIndex,
                index -> tvCountryCode.setText(codes[index])
        );
    }

    private void saveProfile() {
        if (isSaving) {
            return;
        }
        boxFullName.setActivated(false);
        boxUsername.setActivated(false);
        boxEmail.setActivated(false);
        boxPhone.setActivated(false);

        String fullName = textOf(etFullName);
        String username = textOf(etUsername);
        String dob = tvDobValue.getText() == null ? "" : tvDobValue.getText().toString().trim();
        String gender = tvGenderValue.getText() == null ? "" : tvGenderValue.getText().toString().trim();
        String email = textOf(etEmail);
        String countryCode = tvCountryCode.getText() == null ? "+855" : tvCountryCode.getText().toString().trim();
        String phone = textOf(etPhone);

        if (TextUtils.isEmpty(fullName)) {
            showBoxError(boxFullName, etFullName, "Full name is required");
            return;
        }
        if (TextUtils.isEmpty(username) || username.length() < 3 || username.contains(" ")) {
            showBoxError(boxUsername, etUsername, "Enter a valid username (min 3 characters, no spaces)");
            return;
        }
        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showBoxError(boxEmail, etEmail, getString(R.string.auth_error_email_invalid));
            return;
        }

        profilePrefs.saveProfile(
                fullName,
                username,
                dob,
                gender,
                email,
                countryCode,
                phone,
                pendingPhotoUri
        );

        if (SessionManager.getInstance(requireContext()).isLoggedIn()) {
            String fullPhone = countryCode + " " + phone;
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
                    null,
                    null,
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
                                        finishRemoteSave("Profile & photo updated");
                                    }

                                    @Override
                                    public void onError(String message) {
                                        if (!isAdded()) return;
                                        finishRemoteSave("Profile updated");
                                    }
                                });
                            } else {
                                finishRemoteSave(avatarFile != null ? "Profile & photo uploaded" : "Profile updated");
                            }
                        }

                        @Override
                        public void onError(String message) {
                            if (!isAdded()) return;
                            setSaving(false);
                            getParentFragmentManager().setFragmentResult(RESULT_PROFILE_UPDATED, new Bundle());
                            showToast("Saved locally (" + message + ")");
                            navigateBack();
                        }
                    }
            );
        } else {
            getParentFragmentManager().setFragmentResult(RESULT_PROFILE_UPDATED, new Bundle());
            ActionMessage.showSuccess(this, "Profile saved");
            navigateBack();
        }
    }

    private void finishRemoteSave(String toastMessage) {
        setSaving(false);
        getParentFragmentManager().setFragmentResult(RESULT_PROFILE_UPDATED, new Bundle());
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
