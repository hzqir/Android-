package com.example.scanidcard;

import static androidx.constraintlayout.helper.widget.MotionEffect.TAG;

import android.util.Log;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import com.google.gson.Gson;

public class TencentHttpUtil {
    public interface SimpleCallBack{
        void Succ(String result);
        void error();
    }
    public static void getIdCardDetails(String imgPath,final SimpleCallBack callBack){
        Log.d(TAG, "开始识别，图片路径: " + imgPath);
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Map<String, Object> params = new HashMap<>();
                    params.put("ImageBase64", ImageToBase64(imgPath));
                    params.put("CardSide", "FRONT");
                    Gson gson = new Gson();
                    String param = gson.toJson(params);

                    String response = SignUtil.getAuthTC3("IDCardOCR", param, "2018-11-19");
                    Log.d("OCR_JSON", response);
                    if ("".equals(response)) {
                        Log.d("onError", "信息识别错误");
                        callBack.error();
                    } else {
                        Log.d("Success", "信息识别正确");
                        callBack.Succ(response);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "识别过程出错", e);
                    e.printStackTrace();
                    callBack.error();
                }
            }
        }).start();
    }
    public static String ImageToBase64(String imgFile){
        //将图片文件转成字符，对其进行base64编码
        Log.d(TAG, "开始Base64编码: " + imgFile);
        InputStream in=null;
        byte[] data=null;
        try{
            in=new FileInputStream(imgFile);
            data=new byte[in.available()];
            in.read(data);
            in.close();
            Log.d(TAG, "读取图片字节数: " + data.length);
        }catch (IOException e){
            Log.e(TAG, "读取图片失败", e);
            e.printStackTrace();
            e.printStackTrace();
        }
        if (data == null) {
            Log.e(TAG, "图片数据为空");
            return "";
        }
        Base64Util encoder=new Base64Util();
        Log.d(TAG, "Base64编码完成");

        return encoder.encode(data);
    }
}
