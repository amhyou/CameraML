package com.amhyou.cameraml;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.mlkit.vision.MlKitAnalyzer;
import androidx.camera.view.LifecycleCameraController;
import androidx.core.content.ContextCompat;
import androidx.core.util.Consumer;
import com.amhyou.cameraml.databinding.ActivityImageLabelBinding;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ImageLabelActivity extends AppCompatActivity {
    private ActivityImageLabelBinding binding;
    private CameraSelector lensFacingPosition = CameraSelector.DEFAULT_BACK_CAMERA;
    private LifecycleCameraController cameraController;
    private ExecutorService cameraExecutor = Executors.newSingleThreadExecutor();

    private final ActivityResultLauncher<String> activityResultLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), result -> {
                if (result) initCameraProvider();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityImageLabelBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            activityResultLauncher.launch(Manifest.permission.CAMERA);
        } else {
            initCameraProvider();
        }
        binding.btnSwitchCamera.setOnClickListener(this::changeCameraLens);
    }

    private void initCameraProvider() {
        cameraController = new LifecycleCameraController(binding.getRoot().getContext());
        cameraController.setCameraSelector(lensFacingPosition);

        ImageLabeler labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS);

        Consumer<MlKitAnalyzer.Result> mlResult = result -> {
            List<ImageLabel> labels = result.getValue(labeler);
            if (labels != null) {
                StringBuilder showingText = new StringBuilder();
                for (ImageLabel label : labels) {
                    String text = label.getText();
                    float confidence = label.getConfidence();
                    showingText.append("Elem: ").append(text)
                            .append(" | Conf: ")
                            .append(Math.round(confidence * 10000) / 100.f)
                            .append("% \n");
                }
                String finalShowingText = showingText.toString();
                runOnUiThread(() -> {
                    binding.textView.setText(finalShowingText);
                });
            }
        };

        cameraController.setImageAnalysisAnalyzer(cameraExecutor,
                new MlKitAnalyzer(List.of(labeler),
                        ImageAnalysis.COORDINATE_SYSTEM_VIEW_REFERENCED,
                        cameraExecutor,
                        mlResult));

        cameraController.setImageAnalysisBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST);
        cameraController.bindToLifecycle(this);
        binding.cameraPreview.setController(cameraController);
    }

    public void changeCameraLens(View view) {
        lensFacingPosition = (lensFacingPosition == CameraSelector.DEFAULT_BACK_CAMERA) ?
                CameraSelector.DEFAULT_FRONT_CAMERA : CameraSelector.DEFAULT_BACK_CAMERA;
        cameraController.setCameraSelector(lensFacingPosition);
    }
}