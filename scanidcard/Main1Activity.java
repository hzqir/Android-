package com.example.scanidcard;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.StrictMode;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.myapplication.R;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;

public class Main1Activity extends AppCompatActivity {
    private static final String TAG = "IDCardOCR";
    private static final int REQ_CAMERA = 1001;
    private Button btn_scan;
    private TextView textView;
    private ImageView imgPreview;
    private Bitmap bitmap;
    private Uri imageUri;
    private File outputImage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= 9) {
            StrictMode.ThreadPolicy policy = new StrictMode.ThreadPolicy.Builder()
                    .permitAll()
                    .build();
            StrictMode.setThreadPolicy(policy);
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main1);

        btn_scan = findViewById(R.id.button);
        textView = findViewById(R.id.textView);
        imgPreview = findViewById(R.id.imageView);


        btn_scan.setOnClickListener(v -> {
            //先检查相机权限
            if (checkSelfPermission(Manifest.permission.CAMERA)
                    != PackageManager.PERMISSION_GRANTED) {

                requestPermissions(
                        new String[]{Manifest.permission.CAMERA},
                        REQ_CAMERA
                );
            } else {
                openCamera();
            }
        });

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main),
                (v, insets) -> {
                    v.setPadding(
                            insets.getInsets(WindowInsetsCompat.Type.systemBars()).left,
                            insets.getInsets(WindowInsetsCompat.Type.systemBars()).top,
                            insets.getInsets(WindowInsetsCompat.Type.systemBars()).right,
                            insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
                    );
                    return insets;
                });
    }

    // 打开相机
    private void openCamera() {
        outputImage = new File(getExternalCacheDir(), "output_image.jpg");
        try {
            if (outputImage.exists()) {
                outputImage.delete();
            }
            outputImage.createNewFile();
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "创建图片文件失败", Toast.LENGTH_SHORT).show();
            return;
        }

        if (Build.VERSION.SDK_INT >= 24) {
            imageUri = FileProvider.getUriForFile(
                    this,
                    "com.example.scanidcard.fileprovider",
                    outputImage
            );
        } else {
            imageUri = Uri.fromFile(outputImage);
        }

        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        intent.putExtra(MediaStore.EXTRA_OUTPUT, imageUri);
        launcher.launch(intent);
    }

    // 拍照返回
    private final ActivityResultLauncher<Intent> launcher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    new ActivityResultCallback<ActivityResult>() {
                        @Override
                        public void onActivityResult(ActivityResult result) {
                            if (result.getResultCode() == RESULT_OK) {
                                bitmap = BitmapFactory.decodeFile(
                                        outputImage.getAbsolutePath()
                                );
                                if (bitmap != null) {
                                    imgPreview.setImageBitmap(bitmap);
                                    startOcr();
                                } else {
                                    Toast.makeText(
                                            Main1Activity.this,
                                            "图片获取失败",
                                            Toast.LENGTH_SHORT
                                    ).show();
                                }
                            }
                        }
                    });

    // OCR 请求
    private void startOcr() {
        Log.d(TAG, "开始OCR识别");
        textView.setText("正在识别中...");

        TencentHttpUtil.getIdCardDetails(
                outputImage.getAbsolutePath(),
                new TencentHttpUtil.SimpleCallBack() {
                    @Override
                    public void Succ(String result) {
                        Log.d("OCR_JSON", result);
                        Message msg = Message.obtain();
                        Bundle bundle = new Bundle();
                        bundle.putString("request", result);
                        msg.setData(bundle);
                        handler.sendMessage(msg);
                    }

                    @Override
                    public void error() {
                        Log.e(TAG, "OCR识别失败");
                        handler.post(() -> {
                            Toast.makeText(
                                    Main1Activity.this,
                                    "识别失败",
                                    Toast.LENGTH_SHORT
                            ).show();
                            textView.setText("识别失败，请重试");
                        });
                    }
                }
        );
    }

    // Handler（UI线程）
    private final Handler handler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(@NonNull Message msg) {
            String str = msg.getData().getString("request");

            try {
                JSONObject json = new JSONObject(str);
                JSONObject response = json.getJSONObject("Response");

                if (response.has("Error")) {
                    JSONObject error = response.getJSONObject("Error");
                    textView.setText(
                            "识别失败：\n" +
                                    error.optString("Code") + "\n" +
                                    error.optString("Message")
                    );
                    return;
                }
                textView.setText(parseIdCardResult(response));

            } catch (JSONException e) {
                e.printStackTrace();
                textView.setText("JSON解析异常：" + e.getMessage());
            }
        }
    };

    // 解析身份证信息
    private String parseIdCardResult(JSONObject response) {
        StringBuilder sb = new StringBuilder();
        sb.append("===== 身份证识别结果 =====\n\n");
        sb.append("姓名：").append(response.optString("Name")).append("\n");
        sb.append("性别：").append(response.optString("Sex")).append("\n");
        sb.append("民族：").append(response.optString("Nation")).append("\n");
        sb.append("出生日期：").append(response.optString("Birth")).append("\n");
        sb.append("地址：").append(response.optString("Address")).append("\n");
        sb.append("身份证号：").append(response.optString("IdNum")).append("\n");

        String authority = response.optString("Authority");
        String validDate = response.optString("ValidDate");

        if (!authority.isEmpty()) {
            sb.append("签发机关：").append(authority).append("\n");
        }
        if (!validDate.isEmpty()) {
            sb.append("有效期限：").append(validDate).append("\n");
        }
        return sb.toString();
    }

    // 权限回调
    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_CAMERA) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(
                        this,
                        "需要相机权限才能拍照",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }
    }
}
