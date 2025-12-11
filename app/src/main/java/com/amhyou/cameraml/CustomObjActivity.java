package com.amhyou.cameraml;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Rect;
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
import com.amhyou.cameraml.databinding.ActivityCustomObjBinding;
import com.google.mlkit.common.model.LocalModel;
import com.google.mlkit.vision.objects.DetectedObject;
import com.google.mlkit.vision.objects.ObjectDetection;
import com.google.mlkit.vision.objects.ObjectDetector;
import com.google.mlkit.vision.objects.custom.CustomObjectDetectorOptions;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CustomObjActivity extends AppCompatActivity {
    private ActivityCustomObjBinding binding;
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
        binding = ActivityCustomObjBinding.inflate(getLayoutInflater());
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

        LocalModel localModel = new LocalModel.Builder()
                .setAssetFilePath("1.tflite")
                .build();

        CustomObjectDetectorOptions customObjectDetectorOptions = new CustomObjectDetectorOptions.Builder(localModel)
                .setDetectorMode(CustomObjectDetectorOptions.STREAM_MODE)
                .enableClassification()
                .setClassificationConfidenceThreshold(0.5f)
                .setMaxPerObjectLabelCount(3)
                .enableMultipleObjects()
                .build();

        ObjectDetector objectDetector = ObjectDetection.getClient(customObjectDetectorOptions);

        Consumer<MlKitAnalyzer.Result> mlResult = result -> {
            List<DetectedObject> detectedObjects = result.getValue(objectDetector);
            if (detectedObjects != null) {
                binding.cameraPreview.getOverlay().clear();
                for (DetectedObject detectedObject : detectedObjects) {
                    Rect boundingBox = detectedObject.getBoundingBox();
                    for (DetectedObject.Label label : detectedObject.getLabels()) {
                        String text = label.getText();
                        float confidence = label.getConfidence();
                        String showingText = text + ":" + (Math.round(confidence * 10000) / 100.f) + " ";

                        binding.cameraPreview.getOverlay().add(new BoundingBoxDrawing(
                                boundingBox, Color.GREEN, showingText, Color.BLACK));
                    }
                }
            }
        };

        cameraController.setImageAnalysisAnalyzer(cameraExecutor,
                new MlKitAnalyzer(List.of(objectDetector),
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