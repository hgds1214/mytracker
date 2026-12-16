package com.zeus.tec.ui.dpld;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.zeus.tec.R;
import com.zeus.tec.model.leida.sampleTest.DataCache;
import com.zeus.tec.model.utils.FeedbackUtil;
import com.zeus.tec.ui.dpld.utils.DpldCache;

import java.util.Locale;

public class BoreholeResultActivity
        extends AppCompatActivity {

    private BoreholeModelView boreholeModel;

    private TextView tvDepthTop;

    @Override
    protected void onCreate(
            Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(
                R.layout.activity_borehole_result
        );

        boreholeModel =
                findViewById(
                        R.id.boreholeModel
                );
        tvDepthTop =
                findViewById(
                        R.id.tvDepthTop
                );

        /*
         * 实际项目里从Intent传进来
         */

        float standDepth =
                getIntent()
                        .getFloatExtra(
                                "standDepth",
                                DpldCache.newInstance().dpldProjectInfo.groundHeightStr
                        );

        float rodLength =
                getIntent()
                        .getFloatExtra(
                                "rodLength",
                                DpldCache.newInstance().dpldDetectInfo.calcuDrillDepth
                        );

        float coreLength =
                getIntent()
                        .getFloatExtra(
                                "coreLength",
                                DpldCache.newInstance().dpldProjectInfo.coringTubeLength
                        );


        float totalDepth =
                standDepth
                        + rodLength
                        + coreLength;


        boreholeModel.setData(
                standDepth,
                rodLength,
                coreLength
        );

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                FeedbackUtil.getInstance().doFeedback();
                finish();
            }
        });
        tvDepthTop.setText(
                String.format(
                        Locale.getDefault(),
                        "孔深 %.2f m",
                        totalDepth
                )
        );
        ((TextView)findViewById(R.id.tvRodResult)).setText(
                String.format(
                        Locale.getDefault(),
                        "钻杆长度 %.2f m",
                        rodLength
                )
        );
        ((TextView)findViewById(R.id.tvDepthResult)).setText(
                String.format(
                        Locale.getDefault(),
                        "钻孔深度 %.2f m",
                        totalDepth
                )
        );
    }
}
