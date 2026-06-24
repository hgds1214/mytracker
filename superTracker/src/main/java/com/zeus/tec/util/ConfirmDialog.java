package com.zeus.tec.util;
import android.app.Dialog;
import android.content.Context;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;

import com.zeus.tec.R;

public class ConfirmDialog {

    public interface Callback {
        void onConfirm();
        void onCancel();
    }

    public static void show(Context context,
                            String title,
                            String message,
                            String subMessage,
                            Callback callback) {

        final Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_confirm_collect);
        dialog.setCanceledOnTouchOutside(false);

        TextView tvTitle = dialog.findViewById(R.id.tvDialogTitle);
        TextView tvMessage = dialog.findViewById(R.id.tvDialogMessage);
        TextView tvSubMessage = dialog.findViewById(R.id.tvDialogSubMessage);
        TextView btnNo = dialog.findViewById(R.id.btnNo);
        TextView btnYes = dialog.findViewById(R.id.btnYes);

        tvTitle.setText(title);
        tvMessage.setText(message);
        tvSubMessage.setText(subMessage);

        btnNo.setOnClickListener(v -> {
            dialog.dismiss();
            if (callback != null) {
                callback.onCancel();
            }
        });

        btnYes.setOnClickListener(v -> {
            dialog.dismiss();
            if (callback != null) {
                callback.onConfirm();
            }
        });

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);

            WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
            lp.copyFrom(window.getAttributes());
            lp.width = (int) (context.getResources().getDisplayMetrics().widthPixels * 0.86);
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
            lp.gravity = Gravity.CENTER;
            lp.dimAmount = 0.55f;
            window.setAttributes(lp);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }

        dialog.show();
    }
}
