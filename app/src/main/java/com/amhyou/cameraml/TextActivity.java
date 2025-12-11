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
import com.amhyou.cameraml.databinding.ActivityTextBinding;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TextActivity extends AppCompatActivity {
    private ActivityTextBinding binding;
    private CameraSelector lensFacingPosition = CameraSelector.DEFAULT_BACK_CAMERA;
    private LifecycleCameraController cameraController;
    private ExecutorService cameraExecutor = Executors.newSingleThreadExecutor();

    private final ActivityResultLauncher<String> activityResultLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), result -> {
                if (result) {
                    initCameraProvider();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTextBinding.inflate(getLayoutInflater());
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

        TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

        Consumer<MlKitAnalyzer.Result> mlResult = result -> {
            binding.cameraPreview.getOverlay().clear();
            Text visionText = result.getValue(recognizer);
            if (visionText == null) return;

            for (Text.TextBlock block : visionText.getTextBlocks()) {
                for (Text.Line line : block.getLines()) {
                    for (Text.Element element : line.getElements()) {
                        String elementText = element.getText();
                        Rect boundingBox = element.getBoundingBox();
                        int rectColor = Color.YELLOW;
                        int textColor = Color.BLUE;

                        if (boundingBox != null) {
                            BoundingBoxDrawing bb = new BoundingBoxDrawing(boundingBox, rectColor, elementText, textColor);
                            binding.cameraPreview.getOverlay().add(bb);
                        }
                    }
                }
            }
        };

        MlKitAnalyzer mlKitAnalyzer = new MlKitAnalyzer(
                List.of(recognizer),
                ImageAnalysis.COORDINATE_SYSTEM_VIEW_REFERENCED,
                cameraExecutor,
                mlResult
        );

        cameraController.setImageAnalysisAnalyzer(cameraExecutor, mlKitAnalyzer);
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