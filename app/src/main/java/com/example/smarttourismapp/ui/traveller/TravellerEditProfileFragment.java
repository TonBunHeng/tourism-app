package com.example.smarttourismapp.ui.traveller;

import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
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
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.example.smarttourismapp.utils.ProfilePreferences;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class TravellerEditProfileFragment extends Fragment {

    public static final String RESULT_PROFILE_UPDATED = "result_profile_updated";

    private ProfilePreferences profilePrefs;

    private ImageView ivEditAvatar;
    private EditText etFullName;
    private EditText etUsername;
    private View badgeUsernameAvailable;
    private TextView tvDobValue;
    private TextView tvGenderValue;
    private EditText etEmail;
    private TextView tvCountryCode;
    private EditText etPhone;

    private String pendingPhotoUri = ProfilePreferences.PHOTO_DEFAULT;
    private ActivityResultLauncher<String> pickImageLauncher;

    public TravellerEditProfileFragment() {
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                this::handlePickedImage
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
        TextView btnSave = view.findViewById(R.id.btnSave);
        ivEditAvatar = view.findViewById(R.id.ivEditAvatar);
        View btnCameraBadge = view.findViewById(R.id.btnCameraBadge);
        View btnChangePhoto = view.findViewById(R.id.btnChangePhoto);
        View btnRemovePhoto = view.findViewById(R.id.btnRemovePhoto);

        etFullName = view.findViewById(R.id.etFullName);
        etUsername = view.findViewById(R.id.etUsername);
        badgeUsernameAvailable = view.findViewById(R.id.badgeUsernameAvailable);
        View boxDob = view.findViewById(R.id.boxDob);
        tvDobValue = view.findViewById(R.id.tvDobValue);
        View boxGender = view.findViewById(R.id.boxGender);
        tvGenderValue = view.findViewById(R.id.tvGenderValue);
        etEmail = view.findViewById(R.id.etEmail);
        tvCountryCode = view.findViewById(R.id.tvCountryCode);
        etPhone = view.findViewById(R.id.etPhone);

        NestedScrollView scrollEditProfile = view.findViewById(R.id.scrollEditProfile);
        KeyboardUtils.setupFormKeyboardAvoidance(scrollEditProfile);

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
            updateAvatarPreview();
            showToast("Photo removed");
        });

        etUsername.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String value = s == null ? "" : s.toString().trim();
                boolean valid = value.length() >= 3 && !value.contains(" ");
                badgeUsernameAvailable.setVisibility(valid ? View.VISIBLE : View.GONE);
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

    private void populateFields() {
        pendingPhotoUri = profilePrefs.getPhotoUri();
        updateAvatarPreview();

        etFullName.setText(profilePrefs.getFullName());
        etUsername.setText(profilePrefs.getUsername());
        tvDobValue.setText(profilePrefs.getDob());
        tvGenderValue.setText(profilePrefs.getGender());
        etEmail.setText(profilePrefs.getEmail());
        tvCountryCode.setText(profilePrefs.getCountryCode());
        etPhone.setText(profilePrefs.getPhone());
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
                com.example.smarttourismapp.utils.UserUiHelper.bindAvatar(requireContext(), ivEditAvatar);
            }
        } else {
            com.example.smarttourismapp.utils.UserUiHelper.bindAvatar(requireContext(), ivEditAvatar);
        }
    }

    private void showPhotoOptionsDialog() {
        final String[] options = new String[]{"Choose from Gallery", "Use Default Cat Avatar"};
        final String[] subtitles = new String[]{
                "Select a photo from your device",
                "Restore the default traveller avatar"
        };
        int selectedIndex = ProfilePreferences.PHOTO_DEFAULT.equals(pendingPhotoUri) ? 1 : 0;
        ModernDialog.showSingleChoiceSheet(
                requireContext(),
                getString(R.string.edit_profile_change_photo),
                "Update your public profile photo",
                options,
                subtitles,
                selectedIndex,
                index -> {
                    if (index == 0) {
                        pickImageLauncher.launch("image/*");
                    } else {
                        pendingPhotoUri = ProfilePreferences.PHOTO_DEFAULT;
                        updateAvatarPreview();
                    }
                }
        );
    }

    private void handlePickedImage(@Nullable Uri uri) {
        if (uri == null || getContext() == null) {
            return;
        }
        try {
            File outFile = new File(requireContext().getFilesDir(), "profile_avatar.jpg");
            try (InputStream in = requireContext().getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(outFile)) {
                if (in == null) {
                    return;
                }
                byte[] buffer = new byte[4096];
                int len;
                while ((len = in.read(buffer)) != -1) {
                    out.write(buffer, 0, len);
                }
            }
            pendingPhotoUri = outFile.getAbsolutePath();
            updateAvatarPreview();
        } catch (Exception e) {
            showToast("Could not load selected image");
        }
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
        String fullName = textOf(etFullName);
        String username = textOf(etUsername);
        String dob = tvDobValue.getText() == null ? "" : tvDobValue.getText().toString().trim();
        String gender = tvGenderValue.getText() == null ? "" : tvGenderValue.getText().toString().trim();
        String email = textOf(etEmail);
        String countryCode = tvCountryCode.getText() == null ? "+855" : tvCountryCode.getText().toString().trim();
        String phone = textOf(etPhone);

        if (TextUtils.isEmpty(fullName)) {
            etFullName.setError("Full name is required");
            etFullName.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(username) || username.contains(" ")) {
            etUsername.setError("Enter a valid username");
            etUsername.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(email) || !email.contains("@")) {
            etEmail.setError("Enter a valid email");
            etEmail.requestFocus();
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

        if (com.example.smarttourismapp.data.local.preferences.SessionManager.getInstance(requireContext()).isLoggedIn()) {
            String fullPhone = countryCode + " " + phone;
            new com.example.smarttourismapp.data.repository.AuthRepository(requireContext())
                    .updateProfile(fullName, email, fullPhone, null, null,
                            new com.example.smarttourismapp.data.repository.AuthRepository.AuthCallback<com.example.smarttourismapp.model.User>() {
                                @Override
                                public void onSuccess(com.example.smarttourismapp.model.User data) {
                                    if (!isAdded()) return;
                                    getParentFragmentManager().setFragmentResult(RESULT_PROFILE_UPDATED, new Bundle());
                                    showToast("Profile updated");
                                    navigateBack();
                                }

                                @Override
                                public void onError(String message) {
                                    if (!isAdded()) return;
                                    getParentFragmentManager().setFragmentResult(RESULT_PROFILE_UPDATED, new Bundle());
                                    showToast("Saved locally (" + message + ")");
                                    navigateBack();
                                }
                            });
        } else {
            getParentFragmentManager().setFragmentResult(RESULT_PROFILE_UPDATED, new Bundle());
            showToast("Profile saved");
            navigateBack();
        }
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
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }
}
