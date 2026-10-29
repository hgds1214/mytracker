package com.zeus.tec.ui;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.ToggleButton;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.blankj.utilcode.util.BarUtils;
import com.blankj.utilcode.util.PermissionUtils;
import com.blankj.utilcode.util.ToastUtils;
import com.zeus.tec.R;
import com.zeus.tec.model.leida.main.MainCache;
import com.zeus.tec.ui.CMSW.CmswMainActivity;
import com.zeus.tec.ui.WaterQualityAnalyzer.WaterqualityAnalyzer_Activity;
import com.zeus.tec.ui.directionfinder.directionfinderActivity;
import com.zeus.tec.ui.dpld.DpldMainActivity;
import com.zeus.tec.ui.maoganDataUpload.MaoganMainActivity;
import com.zeus.tec.ui.test.zkds.EncoderWorkingActivity;
import com.zeus.tec.ui.tracker.TrackerMainActivity;
import com.zeus.tec.ui.leida.leidaMainActivity;
import com.zeus.tec.model.utils.FeedbackUtil;
import com.zeus.tec.model.utils.JumpToPermissionUtil;
import com.zeus.tec.ui.ycs.YcsDataCollectActivity;
import com.zeus.tec.ui.ycs.YcsMainActivity;

import java.io.File;
import java.util.ArrayList;
import java.util.List;


public class HomeActivity extends AppCompatActivity {

    //region  全局变量

    //endregion

    @SuppressLint({"ResourceType", "MissingInflatedId"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // BarUtils.transparentStatusBar(this);
        setContentView(R.layout.activity_home);
        Resources.Theme theme = this.getTheme();
        Log.d("ThemeCheck", "Theme = " + theme);
        BarUtils.setStatusBarVisibility(this, true);
        // BarUtils.addMarginTopEqualStatusBarHeight(findViewById(R.layout.activity_home));
        findViewById(R.id.rl_tracker).setOnClickListener(view -> clickTracker());
        findViewById(R.id.rl_tracker_leida).setOnClickListener(view -> clickTrackerLeiDa());
        findViewById(R.id.rl_Directionfinder).setOnClickListener(View -> clickDirectionfinder());
        findViewById(R.id.rl_EncoderWorking).setOnClickListener(View -> clickEncoderWorking());
        findViewById(R.id.rl_Ycs).setOnClickListener(v -> ycsClick());
        findViewById(R.id.rl_water_analysis).setOnClickListener(v->gotoWaterAnalysis());
        findViewById(R.id.rl_Dpld).setOnClickListener(view -> gotoActivity(DpldMainActivity.class));
        findViewById(R.id.rl_Cmsw).setOnClickListener(view -> gotoActivity(CmswMainActivity.class));
        initView();
        getPermission();


        findViewById(R.id.device_list_txb).setOnClickListener(v -> {
            clickNumb++;
            if (clickNumb > 4) {
                FeedbackUtil.getInstance().doFeedback();
                showCustomDialog();
                clickNumb = 0;
            }
        });
        findViewById(R.id.rl_Maogan).setOnClickListener(v -> {
            FeedbackUtil.getInstance().doFeedback();//设置音频资源
            if (PermissionUtils.isGranted(Manifest.permission.READ_MEDIA_AUDIO)) {

                startActivity(new Intent(HomeActivity.this, MaoganMainActivity.class));
                return;
            }
        });
    }

    private void getPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(new String[]{
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO,
                    Manifest.permission.READ_MEDIA_AUDIO,
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_ADVERTISE


            }, 1);
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                requestPermissions(new String[]{
                        Manifest.permission.READ_EXTERNAL_STORAGE,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                }, 1);
            }
        }

        String[] permissionStrs = new String[]{
                Manifest.permission.ACCESS_NETWORK_STATE};
        checkPermission(this, permissionStrs, 1);


    }


    //检查某个功能的多个权限，返回true表示已完全启用权限，返回false表示未完全启用权限
    //比如通讯录这个功能，需要获取它有的多个权限[读权限，写权限]
    //act：当前的Activity
    //permissions：某个功能的权限集合，如通讯录的[读，写]
    //requestCode：标识一下“某个功能”
    public static boolean checkPermission(Activity act, String[] permissions, int requestCode) {

        //判断android的版本
        //Build.VERSION.SDK_INT：当前android的版本
        //Build.VERSION_CODES.M：android6.0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {//安卓版本在6.0及以后才需要判断  M就是6.0

            //check的含义：权限是否开启
            //这里给了默认值PackageManager.PERMISSION_GRANTED，意思是开启权限
            int check = PackageManager.PERMISSION_GRANTED;//默认授权的值
            for (String permission : permissions) {
                //返回结果为是否授权
                check = ContextCompat.checkSelfPermission(act, permission);
                //如果没有授权，则退出
                if (check != PackageManager.PERMISSION_GRANTED) {
                    break;
                }
            }
            //未开启该权限，则请求系统弹窗，好让用户选择是否立即开启权限
            if (check != PackageManager.PERMISSION_GRANTED) {
                //弹窗，用户操作
                ActivityCompat.requestPermissions(act, permissions, requestCode);
                return false;
            }

        }

        return true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (checkGrant(grantResults)) {
            ToastUtils.showShort("权限获取成功");
        } else {
            // finish();
            ToastUtils.showShort("权限获取失败");
        }
    }

    //grantResults：是用户点“授权”完弹窗后的授权结果数组
    //检查权限结果数组，返回true表示都已经获得授权。返回false表示至少有一个未获得授权
    public static boolean checkGrant(int[] grantResults) {
        if (grantResults != null) {
            //遍历权限结果数组中的每条选择结果
            for (int grant : grantResults) {
                //未获得授权
                if (grant != PackageManager.PERMISSION_GRANTED) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }


    boolean wirelessIsShow;
    boolean dirctionfinderIsShow;
    boolean leidaIsShow;
    boolean trackerIsShow;
    boolean MaoganIsShow;
    boolean YcsIsShow;
    boolean WaterAnalysisIsShow;
    boolean DpldIsShow;
    boolean CmswIsShow;

    private void initView() {
        //获取SharedPreferences对象
        SharedPreferences sharedPreferences = getSharedPreferences("user", MODE_PRIVATE);
        wirelessIsShow = sharedPreferences.getBoolean("wireless_tog", false);
        dirctionfinderIsShow = sharedPreferences.getBoolean("dirctionfinder_tog", false);
        leidaIsShow = sharedPreferences.getBoolean("leida_tog", false);
        trackerIsShow = sharedPreferences.getBoolean("tracker_tog", false);
        MaoganIsShow = sharedPreferences.getBoolean("Maogan_tog", false);
        YcsIsShow = sharedPreferences.getBoolean("Ycs_tog", false);
        WaterAnalysisIsShow = sharedPreferences.getBoolean("WaterAnalysis_tog",false);
        DpldIsShow = sharedPreferences.getBoolean("Dpld_tog",false);
        CmswIsShow = sharedPreferences.getBoolean("Cmsw_tog",false);

        if (!wirelessIsShow) {
            findViewById(R.id.rl_EncoderWorking).setVisibility(View.GONE);
        } else {
            findViewById(R.id.rl_EncoderWorking).setVisibility(View.VISIBLE);
        }
        if (!dirctionfinderIsShow) {
            findViewById(R.id.rl_Directionfinder).setVisibility(View.GONE);
        } else {
            findViewById(R.id.rl_Directionfinder).setVisibility(View.VISIBLE);
        }
        if (!leidaIsShow) {
            findViewById(R.id.rl_tracker_leida).setVisibility(View.GONE);
        } else {
            findViewById(R.id.rl_tracker_leida).setVisibility(View.VISIBLE);
        }
        if (!trackerIsShow) {
            findViewById(R.id.rl_tracker).setVisibility(View.GONE);
        } else {
            findViewById(R.id.rl_tracker).setVisibility(View.VISIBLE);
        }
        if (!MaoganIsShow) {
            findViewById(R.id.rl_Maogan).setVisibility(View.GONE);
        } else {
            findViewById(R.id.rl_Maogan).setVisibility(View.VISIBLE);
        }
        if (!YcsIsShow) {
            findViewById(R.id.rl_Ycs).setVisibility(View.GONE);
        } else {
            findViewById(R.id.rl_Ycs).setVisibility(View.VISIBLE);
        }
        if (!DpldIsShow) {
            findViewById(R.id.rl_Dpld).setVisibility(View.GONE);
        } else {
            findViewById(R.id.rl_Dpld).setVisibility(View.VISIBLE);
        }
        if (!WaterAnalysisIsShow) {
            findViewById(R.id.rl_water_analysis).setVisibility(View.GONE);
        } else {
            findViewById(R.id.rl_water_analysis).setVisibility(View.VISIBLE);
        }
        if (!CmswIsShow) {
            findViewById(R.id.rl_Cmsw).setVisibility(View.GONE);
        } else {
            findViewById(R.id.rl_Cmsw).setVisibility(View.VISIBLE);
        }

    }

    private void showCustomDialog() {
        try {
            LayoutInflater inflater = getLayoutInflater();
            View dialogView = inflater.inflate(R.layout.device_manager_dialog, null);
            ToggleButton wireless_tog = dialogView.findViewById(R.id.wireless_tog);
            ToggleButton dirctionfinder_tog = dialogView.findViewById(R.id.dirctionfinder_tog);
            ToggleButton leida_tog = dialogView.findViewById(R.id.leida_tog);
            ToggleButton tracker_tog = dialogView.findViewById(R.id.tracker_tog);
            ToggleButton ycs_tog = dialogView.findViewById(R.id.Ycs_tog);
            ToggleButton Maogan_tog = dialogView.findViewById(R.id.Maogan_tog);
            ToggleButton WaterAnalysis_tog = dialogView.findViewById(R.id.WaterAnalysis_tog);
            ToggleButton Dpld_tog = dialogView.findViewById(R.id.Dpld_tog);
            ToggleButton Cmsw_tog = dialogView.findViewById(R.id.Cmsw_tog);
            Button exit_btn = dialogView.findViewById(R.id.exit_btn);
            AlertDialog customDialog = new AlertDialog.Builder(this)
                    .setView(dialogView)
                    .create();
            wireless_tog.setChecked(wirelessIsShow);
            dirctionfinder_tog.setChecked(dirctionfinderIsShow);
            leida_tog.setChecked(leidaIsShow);
            tracker_tog.setChecked(trackerIsShow);
            Maogan_tog.setChecked(MaoganIsShow);
            ycs_tog.setChecked(YcsIsShow);
            Dpld_tog.setChecked(DpldIsShow);
            WaterAnalysis_tog.setChecked(WaterAnalysisIsShow);
            Cmsw_tog.setChecked(CmswIsShow);
            exit_btn.setOnClickListener(v -> {
                FeedbackUtil.getInstance().doFeedback();
                SharedPreferences sharedPreferences = getSharedPreferences("user", MODE_PRIVATE);
                //获取Editor对象的引用
                SharedPreferences.Editor editor = sharedPreferences.edit();
                //将获取过来的值放入文件
                editor.putBoolean("wireless_tog", wireless_tog.isChecked());
                editor.putBoolean("dirctionfinder_tog", dirctionfinder_tog.isChecked());
                editor.putBoolean("leida_tog", leida_tog.isChecked());
                editor.putBoolean("tracker_tog", tracker_tog.isChecked());
                editor.putBoolean("Maogan_tog", Maogan_tog.isChecked());
                editor.putBoolean("Ycs_tog", ycs_tog.isChecked());
                editor.putBoolean("Dpld_tog", Dpld_tog.isChecked());
                editor.putBoolean("WaterAnalysis_tog", WaterAnalysis_tog.isChecked());
                editor.putBoolean("Cmsw_tog",Cmsw_tog.isChecked());
                // 提交数据
                editor.commit();
                initView();
                customDialog.dismiss();
            });
            customDialog.show();
        } catch (Exception ex) {
            ToastUtils.showShort(ex.getMessage());
        }
    }

    private int clickNumb = 0;

    private void  gotoWaterAnalysis (){
        FeedbackUtil.getInstance().doFeedback();//设置音频资源

        startActivity((new Intent(HomeActivity.this, WaterqualityAnalyzer_Activity.class)));
        return;
    }

    private void gotoActivity(Class targetActivity){
        FeedbackUtil.getInstance().doFeedback();//设置音频资源
        startActivity((new Intent(HomeActivity.this, targetActivity)));
    }
    // region leida
    private void clickTrackerLeiDa() {
        FeedbackUtil.getInstance().doFeedback();//设置音频资源

            gotoLeida();
            return;

    }

    private void ycsClick() {
        FeedbackUtil.getInstance().doFeedback();//设置音频资源
        startActivity((new Intent(HomeActivity.this, YcsMainActivity.class)));
        return;

    }

    private void gotoEncoderWorking() {
        startActivity(new Intent(HomeActivity.this, EncoderWorkingActivity.class));
    }

    private void clickEncoderWorking() {
        FeedbackUtil.getInstance().doFeedback();//设置音频资源

        if (PermissionUtils.isGranted(Manifest.permission.READ_MEDIA_AUDIO)) {
            gotoEncoderWorking();
            return;
        }
    }

    private void gotoLeida() {
        MainCache cache = MainCache.GetInstance();
        String privatePath = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS).toString();
        cache.FileSavePath = privatePath;
        cache.RefreshInitFile();
        startActivity((new Intent(HomeActivity.this, leidaMainActivity.class)));
    }
    // endregion

    // region Tracker
    private void clickTracker() {
        FeedbackUtil.getInstance().doFeedback();//设置音频资源

        if (PermissionUtils.isGranted(Manifest.permission.READ_MEDIA_AUDIO)) {
            gotoTracker();
            return;
        }
        PermissionUtils.permission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                .callback(new PermissionUtils.SimpleCallback() {
                    @Override
                    public void onGranted() {
                        gotoTracker();
                    }

                    @Override
                    public void onDenied() {
                        final Dialog dialog = new Dialog(HomeActivity.this, R.style.ZeusDialog);
                        dialog.setContentView(R.layout.dialog_storage_permission);
                        dialog.findViewById(R.id.tv_ok).setOnClickListener(view -> {
                            FeedbackUtil.getInstance().doFeedback();
                            dialog.cancel();
                        });
                        dialog.findViewById(R.id.tv_ok).setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View view) {
                                FeedbackUtil.getInstance().doFeedback();
                                new JumpToPermissionUtil(getPackageName()).goPermissionSet(HomeActivity.this);
                                dialog.cancel();
                            }
                        });
                        dialog.show();
                    }
                }).request();
    }

    private void gotoTracker() {
        startActivity(new Intent(HomeActivity.this, TrackerMainActivity.class));
    }
    // endregion

    //region Directionfinder
    private void clickDirectionfinder() {
        FeedbackUtil.getInstance().doFeedback();//设置音频资源
            gotoDirectionfinder();
            return;


    }

    private void gotoDirectionfinder() {

        startActivity(new Intent(HomeActivity.this, directionfinderActivity.class));

    }
    //endregion


}