package com.amhyou.cameraml;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.amhyou.cameraml.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnCameraTextRec.setOnClickListener(v -> startActivity(new Intent(this, TextActivity.class)));
        binding.btnImageLabeling.setOnClickListener(v -> startActivity(new Intent(this, ImageLabelActivity.class)));
        binding.btnCameraObjDetec.setOnClickListener(v -> startActivity(new Intent(this, ObjectActivity.class)));
        binding.btnCameraObjCustom.setOnClickListener(v -> startActivity(new Intent(this, CustomObjActivity.class)));
    }
}