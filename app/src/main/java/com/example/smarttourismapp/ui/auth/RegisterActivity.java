package com.example.smarttourismapp.ui.auth;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import com.example.smarttourismapp.ui.common.datetimepicker.DatePicker;
import com.example.smarttourismapp.R;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class RegisterActivity extends AppCompatActivity {
    private TextInputLayout tilDateOfBirth;
    private TextInputEditText etDatePicker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

//        MaterialToolbar topAppBar = findViewById(R.id.topAppBar);
//
//        // កំណត់ MaterialToolbar ជា Action Bar គោល
//        setSupportActionBar(topAppBar);
//
//        // ចាប់យកការចុចលើ Navigation Icon (ឧ. ប៊ូតុង Menu ខាងឆ្វេង)
//        topAppBar.setNavigationOnClickListener(v -> {
//            startActivity(new Intent(RegisterActivity.this, SignInActivity.class));
//        });
//
//        // ចាប់យកការចុចលើ Menu Items (ឧ. ប៊ូតុង Search ឬ Setting ខាងស្តាំ)
//        topAppBar.setOnMenuItemClickListener(item -> {
//            int itemId = item.getItemId();
////            if (itemId == R.id.action_search) {
////                Toast.makeText(this, "ស្វែងរក...", Toast.LENGTH_SHORT).show();
////                return true;
////            } else if (itemId == R.id.action_settings) {
////                Toast.makeText(this, "ការកំណត់...", Toast.LENGTH_SHORT).show();
////                return true;
////            }
//            return false;
//        });

        tilDateOfBirth =  findViewById(R.id.tilDateOfBirth);
        etDatePicker = findViewById(R.id.etDatePicker);

        new DatePicker(this, tilDateOfBirth, etDatePicker);
    }
}