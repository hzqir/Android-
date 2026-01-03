package com.example.scanidcard;

import static androidx.constraintlayout.helper.widget.MotionEffect.TAG;
import android.os.StrictMode;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.TimeZone;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class SignUtil {

    private static String SecretID="";
    private static String SecretKey="";
    private static String Url="https://ocr.tencentcloudapi.com";
    // ************* 步骤 1：拼接规范请求串 *************
    private static String HTTPRequestMethod="POST";
    private static String CanonicalURI="/";
    private static String CanonicalQueryString="";
    private static String CanonicalHeaders="content-type:application/json; charset=utf-8\nhost:ocr.tencentcloudapi.com\n";
    private static String SignedHeaders="content-type;host";

    //签名字符串
    private static String Algorithm="TC3-HMAC-SHA256";
    private static String Service="ocr";
    public static String Stop="tc3_request";
    private static String Region = "ap-guangzhou";

    public static String getAuthTC3(String action,String paramJson,String version)
    {
        Log.d(TAG, "开始签名，Action: " + action + ", Version: " + version);
        try {
            String hashedRequestPayload=HashEncryption(paramJson);
            String CanonicalRequest=
                    HTTPRequestMethod + '\n' +
                            CanonicalURI + '\n' +
                            CanonicalQueryString + '\n' +
                            CanonicalHeaders + '\n' +
                            SignedHeaders + '\n' +
                            hashedRequestPayload;

            Date date=new Date();
            String timestamp=String.valueOf(date.getTime()/1000);

            SimpleDateFormat formatter=new SimpleDateFormat("yyyy-MM-dd");
            //formatter.setTimeZone(TimeZone.getTimeZone("GMT+0"));
            formatter.setTimeZone(TimeZone.getTimeZone("UTC"));
            String dateString=formatter.format(date.getTime());

            // ************* 步骤 2：拼接待签名字符串 *************
            String CredentialScope=dateString+"/"+Service+"/"+Stop;
            String hashedCanonicalRequest=HashEncryption(CanonicalRequest);
            String stringToSign=Algorithm + "\n" +
                    timestamp + "\n" +
                    CredentialScope + "\n" +
                    hashedCanonicalRequest;
            //步骤三
            byte[] secretDate = HashHmacSha256Encryption(("TC3" + SecretKey).getBytes("UTF-8"), dateString);
            byte[] secretService = HashHmacSha256Encryption(secretDate, Service);
            byte[] secretSigning = HashHmacSha256Encryption(secretService, Stop);

            byte[] signatureHmacSHA256Encryption=HashHmacSha256Encryption(secretSigning,stringToSign);

            StringBuilder builder=new StringBuilder();
            for(byte b:signatureHmacSHA256Encryption){
                String hex=Integer.toHexString(b&0xFF);
                if(hex.length()==1){
                    hex='0'+hex;
                }
                builder.append(hex);
            }
            String signature=builder.toString().toLowerCase();

            //步骤四
            String authorization= Algorithm + " " +
                    "Credential=" + SecretID + "/" + CredentialScope + ", " +
                    "SignedHeaders=" + SignedHeaders + ", " +
                    "Signature=" + signature;

            Map<String,String> headers=new HashMap<>();
            headers.put("Authorization", authorization);
            headers.put("Host","ocr.tencentcloudapi.com");
            headers.put("Content-Type", "application/json; charset=utf-8");
            headers.put("X-TC-Action", action);
            headers.put("X-TC-Timestamp", timestamp);
            headers.put("X-TC-Version", version);
            headers.put("X-TC-Region", Region);

            String response=requestPostData(Url,paramJson,headers);
            return response;
        }catch (Exception e){
            return "err:"+e.getMessage();
        }
    }

    public static String requestPostData(String strUrlPath, String data, Map<String,String> headers)
    {
        try{
            URL url=new URL(strUrlPath);
            HttpURLConnection httpURLConnection=(HttpURLConnection) url.openConnection();
            httpURLConnection.setConnectTimeout(3000);
            httpURLConnection.setDoInput(true);
            httpURLConnection.setDoOutput(true);
            httpURLConnection.setRequestMethod("POST");
            httpURLConnection.setUseCaches(false);
            //设置header
            if(headers.isEmpty()){
                httpURLConnection.setRequestProperty("Content-Type","application/json;charset=utf-8");
            }else{
                for(Map.Entry<String,String>entry:headers.entrySet()){
                    String key= entry.getKey();
                    String value=entry.getValue();
                    httpURLConnection.setRequestProperty(key,value);
                }
            }
            //设置请求体的长度
            byte[] body = data.getBytes("UTF-8");
            httpURLConnection.setRequestProperty("Content-Length",String.valueOf(data.length()));

            StrictMode.setThreadPolicy(new StrictMode.ThreadPolicy.Builder().detectDiskReads().detectDiskWrites().detectNetwork().penaltyLog().build());

            if(data != null){
                byte[] writebytes=data.getBytes();
                OutputStream outputStream=httpURLConnection.getOutputStream();
                outputStream.write(data.getBytes());
                outputStream.flush();
            }
            int response=httpURLConnection.getResponseCode();
            if(response==HttpURLConnection.HTTP_OK){
                InputStream inputStream=httpURLConnection.getInputStream();
                return dealResponseResult(inputStream);
            }
        }catch (IOException e){
            return "err:"+e.getMessage().toString();
        }
        return  "-1";
    }

    public static String dealResponseResult(InputStream inputStream)
    {
        String resultData=null;
        ByteArrayOutputStream byteArrayOutputStream=new ByteArrayOutputStream();
        byte[] data=new byte[1024];
        int len=0;
        try{
            while((len=inputStream.read(data))!=-1){
                byteArrayOutputStream.write(data,0,len);
            }
        }catch(IOException e){
            e.printStackTrace();
        }
        resultData=new String(byteArrayOutputStream.toByteArray());
        return  resultData;

    }
    private static String HashEncryption(String s)throws Exception{
        MessageDigest sha=MessageDigest.getInstance("SHA-256");
        sha.update(s.getBytes());

        StringBuilder builder=new StringBuilder();
        for(byte b:sha.digest()){
            String hex=Integer.toHexString(b&0xFF);
            if(hex.length()==1){
                hex='0'+hex;
            }
            builder.append(hex);
        }
        return  builder.toString().toLowerCase();
    }


    private static byte[] HashHmacSha256Encryption(byte[] key, String msg) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKeySpec = new SecretKeySpec(key, mac.getAlgorithm());
        mac.init(secretKeySpec);
        return mac.doFinal(msg.getBytes("UTF-8"));
    }

}
