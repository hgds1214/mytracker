package com.zeus.tec.ui.dpld;

import static com.zeus.tec.model.dpld.GXA4002DaqConfig.KEY_CONFIG;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.blankj.utilcode.util.ActivityUtils;
import com.blankj.utilcode.util.ConvertUtils;
import com.blankj.utilcode.util.EncryptUtils;
import com.blankj.utilcode.util.FileUtils;
import com.blankj.utilcode.util.ImageUtils;
import com.blankj.utilcode.util.LogUtils;
import com.blankj.utilcode.util.PathUtils;
import com.blankj.utilcode.util.ThreadUtils;
import com.blankj.utilcode.util.ToastUtils;
import com.google.gson.Gson;
import com.zeus.tec.R;
import com.zeus.tec.databinding.ActivityDpldProjectBinding;
import com.zeus.tec.db.TrackerDBManager;
import com.zeus.tec.model.dpld.DpldProjectInfo;
import com.zeus.tec.model.dpld.GXA4002DaqConfig;
import com.zeus.tec.model.tracker.DrillHoleInfo;
import com.zeus.tec.model.utils.FeedbackUtil;
import com.zeus.tec.ui.HomeActivity;
import com.zeus.tec.ui.base.BaseActivity;
import com.zeus.tec.ui.dpld.utils.DpldCache;
import com.zeus.tec.ui.leida.util.IOtool;
import com.zeus.tec.ui.maoganDataUpload.MaoganMainActivity;
import com.zeus.tec.ui.tracker.DataCollectActivity;
import com.zeus.tec.ui.tracker.DrillInfoEditActivity;
import com.zeus.tec.ui.tracker.ProjectInfoEditActivity;
import com.zeus.tec.ui.tracker.VirtualCollectActivity;
import com.zeus.tec.ui.tracker.util.TextHelper;
import com.zeus.tec.util.SPUtil;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;

public class DpldProjectActivity extends BaseActivity {

    ActivityDpldProjectBinding binding;
    private ActivityResultLauncher<Intent> resultLauncher;
    Context context ;
    File picfile = new File(PathUtils.getExternalAppFilesPath()+ File.separator+ "picData" + File.separator + "tmp.png");
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDpldProjectBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        context = this;
        getPermission();
        SPUtil.init(this,"DPLD");
        InitUi();
        binding.tvCapture.setOnClickListener( v-> {
            FeedbackUtil.getInstance().doFeedback();
            try {
                 resultLauncher.launch(takePhoto(picfile.getAbsolutePath()));
                 resultLauncher.launch(new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT,Uri.fromFile(picfile)));
            }
            catch (Exception ex){
                Log.e("TGA",ex.getLocalizedMessage());
            }
        });
        resultLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() != RESULT_OK) return;
             onGetPicture(loadBmpChangeSize(picfile,4));
        });
        binding.tvNext.setOnClickListener(view -> {
            String project = binding.edtProject.getText().toString();
//            if (TextHelper.isInvalidTextAndShowWarn(project, "项目名称")) {
//                return;
//            }
            if (project=="") {
                ToastUtils.showLong("项目名称不能为空");
                return;
            }
            String drillHoleId = binding.edtDrillHoleId.getText().toString();
//            if (TextHelper.isInvalidTextAndShowWarn(drillHoleId, "钻孔编号")) {
//                return;
//            }
            String lotNumber = binding.edtLotNumber.getText().toString();
//            if (TextHelper.isInvalidTextAndShowWarn(lotNumber, "标段编号")) {
//                return;
//            }
            String detector = binding.edtDetector.getText().toString();
            if (TextHelper.isInvalidTextAndShowWarn(detector, "检测人员")) {
                return;
            }
            String groundHeightStr = binding.edtGroundHeight.getText().toString();
            if (TextUtils.isEmpty(groundHeightStr)) {
                ToastUtils.showLong("立杆深度不能为空");
                return;
            }
            float groundHeight = Float.parseFloat(groundHeightStr);
            if (groundHeight < -100 || groundHeight > 0xffff) {
                ToastUtils.showLong("立杆深度只能是-100到"+0xffff+"之间");
                return;
            }
            String strCoringTubeLength = binding.edtCoringTubeLength.getText().toString();
            if (TextUtils.isEmpty(strCoringTubeLength)) {
                ToastUtils.showLong("取芯管长度不能为空");
                return;
            }
            float coringTubeLength = Float.parseFloat(strCoringTubeLength);
            if (coringTubeLength < 0 || coringTubeLength > 0xffff) {
                ToastUtils.showLong("取芯管长度只能是0到"+0xffff+"之间");
                return;
            }

            String drillDesignDepthStr = binding.edtDrillDesignDepth.getText().toString();
            if (TextUtils.isEmpty(drillDesignDepthStr)) {
                ToastUtils.showLong("钻杆长度(CM)不能为空");
                return;
            }
            float drillDesignDepth = Float.parseFloat(drillDesignDepthStr);
            if (drillDesignDepth < 0 || drillDesignDepth > 0xffff) {
                ToastUtils.showLong("钻杆设计长度只能是0到"+0xffff+"之间");
                return;
            }
            if (uri == null) {
                ToastUtils.showLong("现场照片不能为空");
                return;
            }
            if (isShowLoading()) return;
            showLoading();
            ThreadUtils.executeByCached(new ThreadUtils.SimpleTask<DpldProjectInfo>() {
                @Override
                public DpldProjectInfo doInBackground() throws Throwable {
                    try {
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd-HHmmss");
                        String rootPath = PathUtils.getExternalAppFilesPath()+ File.separator + "dpld";
                        if (!FileUtils.createOrExistsDir(rootPath)) {
                            LogUtils.e("创建文件失败：" + rootPath);
                            ToastUtils.showLong("创建文件失败，请检查磁盘空间后重试!");
                            return null;
                        }
                        String projectName = binding.edtProject.getText().toString()+binding.edtLotNumber.getText();
                       // String projectRoot = rootPath + File.separator + sdf.format(new Date(System.currentTimeMillis()));
                        String projectRoot = rootPath + File.separator + projectName;
                        if (!FileUtils.createOrExistsDir(projectRoot)) {
                            LogUtils.e("创建文件失败：" + projectRoot);
                            ToastUtils.showLong("创建文件失败，请检查磁盘空间后重试!");
                            return null;
                        }
                        dpldCache.dpldDrillFilePath = projectRoot +File.separator +binding.edtDrillHoleId.getText();
                        String filePath = dpldCache.dpldDrillFilePath + File.separator + "scene.png";
                        if (!ImageUtils.save(shotPicture, filePath, Bitmap.CompressFormat.PNG)) {
                            LogUtils.e("保存图片失败：" + filePath);
                        }
                        DpldProjectInfo dpldProjectInfo = new DpldProjectInfo();
                        dpldProjectInfo.projectName = project;
                        dpldProjectInfo.lotNumber = lotNumber;
                        dpldProjectInfo.drillHoleId = drillHoleId;
                        dpldProjectInfo.detector = detector;
                        dpldProjectInfo.groundHeightStr = groundHeight;
                        dpldProjectInfo.drillDesignDepth = drillDesignDepth;
                        dpldProjectInfo.coringTubeLength = coringTubeLength;
                        dpldProjectInfo.detectTime = time;
                        dpldProjectInfo.livePicture = filePath;
                        return dpldProjectInfo;
                    }catch (Exception e) {
                        e.printStackTrace();
                        ToastUtils.showLong("保存信息失败，请重试!");
                    }
                    return null;
                }
                @Override
                public void onSuccess(DpldProjectInfo result) {
                   // hideLoading();
                    if (result != null) {
                        //进入虚拟采集
                        saveLastInfo(result );
                        dpldCache.dpldProjectInfo = result;
                        String jsonDpldProjectInfo = gson.toJson(result);
                        IOtool.saveText( dpldCache.dpldDrillFilePath+File.separator + "projectInfo.json",jsonDpldProjectInfo);
                        Intent intent  = new Intent(context,DpldDataCollectActivity.class);
                        finish();
                        startActivity(intent);
                    }
                }
            });

        });
        if(!FileUtils.createOrExistsDir(PathUtils.getExternalAppFilesPath()+ File.separator+ "picData")){
            ToastUtils.showLong("图片文件夹创建失败!");
        }
    }

    DpldCache dpldCache = DpldCache.newInstance();
    private void InitUi (){
        var projectInfo = loadConfig();
        if (projectInfo!=null){
            binding.edtProject.setText(projectInfo.projectName);
            binding.edtLotNumber.setText(projectInfo.lotNumber);
            binding.edtDrillHoleId.setText(projectInfo.drillHoleId);
            binding.edtDetector.setText(projectInfo.detector);
            binding.edtGroundHeight.setText(String.valueOf(projectInfo.groundHeightStr) );
            binding.edtDrillDesignDepth.setText(String.valueOf(projectInfo.drillDesignDepth));
            binding.edtCoringTubeLength.setText(String.valueOf(projectInfo.coringTubeLength));
        }
    }
    private void getPermission() {
        PackageManager pm = getPackageManager();
        boolean permission = (PackageManager.PERMISSION_GRANTED == pm.checkPermission("android.permission.CAMERA", "com.zhengyuan.learningtakephoto"));
        if (!permission) {
            //没有权限
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                requestPermissions(new String[]{Manifest.permission.CAMERA}, 15);
            }
        }
        permission = (PackageManager.PERMISSION_GRANTED == pm.checkPermission("android.permission.READ_EXTERNAL_STORAGE", "com.zhengyuan.learningtakephoto"));
        if (!permission) {
            //没有权限
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, 15);
            }
        }
        permission = (PackageManager.PERMISSION_GRANTED == pm.checkPermission("android.permission.WRITE_EXTERNAL_STORAGE", "com.zhengyuan.learningtakephoto"));
        if (!permission) {
            //没有权限
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 15);
            }
        }
    }
    private DpldProjectInfo loadConfig() {
        String json = SPUtil.getString("PROJECTINFO");
        //String json = sp.getString(KEY_CONFIG, null);
        DpldProjectInfo dpldProjectInfoTemp = new DpldProjectInfo();
        if (json == null || json.trim().isEmpty()) {
            return dpldProjectInfoTemp;
        }

        try {
            DpldProjectInfo config = gson.fromJson(json, DpldProjectInfo.class);

            return config;
        } catch (Exception e) {
            ToastUtils.showLong(e.getMessage());
            return dpldProjectInfoTemp;
        }
    }
    Gson gson = new Gson();
    private void saveLastInfo(DpldProjectInfo projectInfo1) {
        String json = gson.toJson(projectInfo1);
        SPUtil.putString("PROJECTINFO",json);
    }
    /**
     *
     * @param file 图片储存文件
     * @param size 压缩倍数=size*size
     */
    private Bitmap  loadBmpChangeSize (File file ,int size){
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        Bitmap bitmap = BitmapFactory.decodeFile(picfile.getAbsolutePath(), options);
        options.inJustDecodeBounds = false;
        options.inSampleSize= 4;
        return BitmapFactory.decodeFile(picfile.getAbsolutePath(), options);
    }
    private Intent takePhoto(String cameraPhotoPath) {
        File cameraPhoto = new File(cameraPhotoPath);
        Intent takePhotoIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        Uri photoUri = FileProvider.getUriForFile(
                this,
                getPackageName() + ".fileprovider",
                cameraPhoto);
        takePhotoIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
        takePhotoIntent.putExtra(MediaStore.EXTRA_VIDEO_QUALITY,1);
        return takePhotoIntent;
        //  startActivityForResult(takePhotoIntent, REQUEST_TAKE_PHOTO);
    }

    private Bitmap shotPicture;
    private long time;
    private String uri;
    private SimpleDateFormat sdf = new SimpleDateFormat("yyyy年MM月dd日 HH时mm分");

    private void onGetPicture(Bitmap pic) {
        showPhotoView();
         time = System.currentTimeMillis();
         StringBuilder sb = new StringBuilder();
         sb.append("项目编号:").append(binding.edtProject.getText().toString());
         pic = ImageUtils.addTextWatermark(pic, sb.toString(), 40, Color.WHITE, 0, 30, true);
         sb = new StringBuilder();
         sb.append("钻孔编号:").append(binding.edtDrillHoleId.getText().toString());
         pic = ImageUtils.addTextWatermark(pic, sb.toString(), 40, Color.WHITE, 0, 80, true);
         sb = new StringBuilder();
         sb.append("标段编号:").append(binding.edtLotNumber.getText().toString());
         pic = ImageUtils.addTextWatermark(pic, sb.toString(), 40, Color.WHITE, 0, 130, true);
         sb = new StringBuilder();
         sb.append("时间:").append(sdf.format(new Date(time)));
         pic = ImageUtils.addTextWatermark(pic, sb.toString(), 40, Color.WHITE, 0, 180, true);
         binding.ivSpot.setImageBitmap(pic);
         shotPicture = pic;
         ImageUtils.save(pic, picfile, Bitmap.CompressFormat.PNG);
         uri = Uri.fromFile(picfile).toString();
    }

    private void showPhotoView() {
        if (View.GONE == binding.ivSpot.getVisibility()) {
            binding.ivSpot.setVisibility(View.VISIBLE);
            TextView tv = findViewById(R.id.tv_capture);
            tv.setText("点击重新拍摄");
            tv.setTextColor(Color.WHITE);
            tv.setCompoundDrawablePadding(ConvertUtils.dp2px(0));
            tv.setCompoundDrawablesRelativeWithIntrinsicBounds(0, R.mipmap.leida_divice, 0, 0);
        }
    }
}